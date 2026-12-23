package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.local.dao.CaptionOverrideDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.remote.telegram.ExtraFields
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest

/** Local rows are the fast path; the folder-state caption override is the durable copy. */
class FileManifestPublisher(
    private val manifestCodec: ManifestCodec,
    private val folderPathResolver: FolderPathResolver,
    private val filePartDao: FilePartDao,
    private val captionOverrideDao: CaptionOverrideDao
) {

    suspend fun publish(entity: FileEntity): AppResult<Unit> = publish(entity, manifestOf(entity))

    suspend fun publish(entity: FileEntity, manifest: RemoteFileManifest): AppResult<Unit> {
        val chatId = entity.chatId ?: return AppResult.Success(Unit)
        val messageId = entity.messageId ?: return AppResult.Success(Unit)
        saveOverride(chatId, messageId, manifestCodec.encode(manifest, entity.isEncrypted, chatId))
        return AppResult.Success(Unit)
    }

    suspend fun manifestOf(entity: FileEntity): RemoteFileManifest {
        val fileManifest = RemoteFileManifest(
            fileId = entity.id,
            name = entity.name,
            folderPath = folderPathResolver.pathOf(entity.folderId ?: entity.preTrashFolderId),
            folderId = entity.folderId ?: entity.preTrashFolderId,
            mimeType = entity.mimeType,
            sizeBytes = entity.sizeBytes,
            contentHash = entity.contentHash,
            hidden = entity.isHidden,
            archived = entity.isArchived,
            favorite = entity.isFavorite,
            trashedAt = entity.trashedAt,
            encrypted = entity.isEncrypted,
            createdAt = entity.createdAt,
            modifiedAt = entity.modifiedAt,
            width = entity.width,
            height = entity.height,
            durationMs = entity.durationMs,
            iconFileId = entity.iconFileId,
            extra = ExtraFields.fromText(entity.manifestExtra)
        )

        val partCount = maxOf(filePartDao.countOf(entity.id), entity.partCount)
        return if (partCount > 1) FileParts.asFirstPart(fileManifest, partCount) else fileManifest
    }

    private suspend fun saveOverride(chatId: Long, messageId: Long, caption: String) {
        while (true) {
            val existing = captionOverrideDao.byMessage(chatId, messageId)
            if (existing?.caption == caption) return

            val clock = maxOf(System.currentTimeMillis(), (existing?.clock ?: 0L) + 1)
            val saved = if (existing == null) {
                captionOverrideDao.insertIfAbsent(
                    CaptionOverrideEntity(chatId, messageId, caption, clock, pendingPublish = true)
                ) != -1L
            } else {
                captionOverrideDao.replaceIfUnchanged(
                    chatId, messageId, caption, clock, true, existing.clock, existing.caption
                ) > 0
            }

            if (saved) return
        }
    }
}
