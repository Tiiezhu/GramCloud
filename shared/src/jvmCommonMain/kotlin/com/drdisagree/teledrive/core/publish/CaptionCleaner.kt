package com.drdisagree.teledrive.core.publish

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import java.util.concurrent.ConcurrentHashMap

/**
 * Clears raw manifest captions from channel messages only after their override is safely published
 * in the folder-state document.
 */
class CaptionCleaner(
    private val telegramClient: TelegramClient,
    private val captionOverrideDao: CaptionOverrideDao,
    private val manifestCodec: ManifestCodec
) {

    private data class MessageKey(val chatId: Long, val messageId: Long)

    data class CleanResult(
        val cleaned: Int = 0,
        val createdPendingOverrides: Boolean = false,
        val rateLimited: Boolean = false,
        val transientFailure: Boolean = false,
        val stopped: Boolean = false,
        val hasMore: Boolean = false
    )

    private val entries = ConcurrentHashMap<MessageKey, String>()

    fun queue(chatId: Long, messageId: Long, rawCaption: String): Boolean {
        if (!manifestCodec.isManifestCaption(rawCaption)) return false
        return entries.put(MessageKey(chatId, messageId), rawCaption) == null
    }

    fun hasQueued(): Boolean = entries.isNotEmpty()

    suspend fun cleanBatch(isStopped: () -> Boolean): CleanResult {
        val snapshot = entries.entries
            .map { it.key to it.value }
            .sortedWith(compareBy({ it.first.chatId }, { it.first.messageId }))
        if (snapshot.isEmpty()) return CleanResult()

        var cleaned = 0
        var createdPendingOverrides = false
        var racedInsert = false
        var processed = 0

        for ((key, _) in snapshot) {
            if (isStopped()) {
                return CleanResult(
                    cleaned = cleaned,
                    createdPendingOverrides = createdPendingOverrides,
                    stopped = true
                )
            }
            if (processed >= BATCH_SIZE) {
                return CleanResult(
                    cleaned = cleaned,
                    createdPendingOverrides = createdPendingOverrides,
                    hasMore = true
                )
            }

            val currentRaw = entries[key] ?: continue
            if (!manifestCodec.isManifestCaption(currentRaw)) {
                entries.remove(key, currentRaw)
                continue
            }

            val override = captionOverrideDao.byMessage(key.chatId, key.messageId)
            if (override == null) {
                val inserted = captionOverrideDao.insertIfAbsent(
                    CaptionOverrideEntity(
                        chatId = key.chatId,
                        messageId = key.messageId,
                        caption = currentRaw,
                        clock = System.currentTimeMillis(),
                        pendingPublish = true
                    )
                ) != -1L
                if (inserted) {
                    createdPendingOverrides = true
                } else {
                    racedInsert = true
                }
                processed++
                continue
            }

            if (override.pendingPublish) {
                continue
            }

            // Empty published override is a deletion tombstone; never clear a channel caption on it.
            if (override.caption.isEmpty()) {
                entries.remove(key, currentRaw)
                continue
            }

            try {
                val remote = telegramClient.getDocument(key.chatId, key.messageId)
                if (remote == null || !manifestCodec.isManifestCaption(remote.caption)) {
                    entries.remove(key, currentRaw)
                    processed++
                    continue
                }

                telegramClient.editCaption(key.chatId, key.messageId, "")
                entries.remove(key, currentRaw)
                cleaned++
                processed++
            } catch (e: TelegramException) {
                when {
                    e.isRateLimit -> return CleanResult(
                        cleaned = cleaned,
                        createdPendingOverrides = createdPendingOverrides,
                        rateLimited = true
                    )

                    e.code in PERMANENT_CODES -> {
                        SafeLog.w(
                            TAG,
                            "Skipping caption cleanup for ${key.messageId}: ${e.code} ${e.message}"
                        )
                        entries.remove(key, currentRaw)
                        processed++
                    }

                    else -> {
                        SafeLog.w(
                            TAG,
                            "Cleaning caption for ${key.messageId} failed: ${e.code} ${e.message}"
                        )
                        return CleanResult(
                            cleaned = cleaned,
                            createdPendingOverrides = createdPendingOverrides,
                            transientFailure = true
                        )
                    }
                }
            }
        }

        return CleanResult(
            cleaned = cleaned,
            createdPendingOverrides = createdPendingOverrides,
            hasMore = racedInsert
        )
    }

    private companion object {
        const val TAG = "CaptionCleaner"
        const val BATCH_SIZE = 30
        val PERMANENT_CODES = 400..499
    }
}
