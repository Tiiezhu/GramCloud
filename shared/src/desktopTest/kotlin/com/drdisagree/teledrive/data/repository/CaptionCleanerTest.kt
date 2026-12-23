package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.crypto.CryptoKeys
import com.drdisagree.teledrive.core.crypto.WrappedKeyRepository
import com.drdisagree.teledrive.core.publish.PublishOutboxDrainer
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.local.NameSortKey
import com.drdisagree.teledrive.data.local.entity.CaptionOverrideEntity
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderEntry
import com.drdisagree.teledrive.data.remote.telegram.RemoteFolderState
import java.security.SecureRandom
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionCleanerTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val files = database.fileDao()
    private val overrides = database.captionOverrideDao()
    private val telegram = harness.telegram

    @After
    fun tearDown() = harness.close()

    @Test
    fun `legacy td1 files get clean captions after sync and drain and survive fresh resync intact`() =
        runBlocking {
            val fav = manifest("f1", "photo.jpg", folderPath = "Trips", folderId = "trips")
                .copy(favorite = true)
            val trashed = manifest("f2", "old.jpg", folderPath = "Trips", folderId = "trips")
                .copy(trashedAt = 9_000L)

            telegram.publishFolderState(
                RemoteFolderState(
                    folders = listOf(
                        RemoteFolderEntry(id = "trips", name = "Trips", createdAt = 1, modifiedAt = 1)
                    )
                )
            )
            telegram.documents = listOf(
                document(21, harness.caption(trashed)),
                document(20, harness.caption(fav))
            )

            harness.newSync().fullResync()
            assertTrue(harness.captionCleaner.hasQueued())
            assertTrue(harness.scheduler.kicks > 0)

            assertTrue(drainer().drain(isStopped = { false }))

            assertFalse(harness.captionCleaner.hasQueued())
            assertEquals(0, overrides.pendingCount(TEST_CHAT))
            assertEquals("", telegram.documents.single { it.messageId == 20L }.caption)
            assertEquals("", telegram.documents.single { it.messageId == 21L }.caption)
            assertEquals("", telegram.editedCaptions.getValue(20L))
            assertEquals("", telegram.editedCaptions.getValue(21L))

            val published = telegram.uploadedFolderState().captionOverrides.associateBy { it.messageId }
            assertEquals("photo.jpg", harness.codec.decode(published.getValue(20L).caption, TEST_CHAT)!!.name)
            assertEquals("old.jpg", harness.codec.decode(published.getValue(21L).caption, TEST_CHAT)!!.name)

            SyncHarness().use { fresh ->
                fresh.telegram.documents = telegram.documents
                fresh.telegram.publishRawFolderStateBytes(telegram.folderStateBytes())

                fresh.newSync().fullResync()

                val restoredFav = fresh.database.fileDao().byId("f1")!!
                assertEquals("photo.jpg", restoredFav.name)
                assertEquals("trips", restoredFav.folderId)
                assertTrue(restoredFav.isFavorite)
                assertNull(restoredFav.trashedAt)

                val restoredTrash = fresh.database.fileDao().byId("f2")!!
                assertEquals("old.jpg", restoredTrash.name)
                assertNull(restoredTrash.folderId)
                assertEquals("trips", restoredTrash.preTrashFolderId)
                assertEquals(9_000L, restoredTrash.trashedAt)
                assertFalse(fresh.captionCleaner.hasQueued())
            }
        }

    @Test
    fun `folder state push failure never cleans channel caption and keeps file readable`() =
        runBlocking {
            val rawCaption = harness.caption(manifest("f1", "keep.jpg"))
            telegram.publishFolderState(RemoteFolderState())
            telegram.documents = listOf(document(20, rawCaption))

            harness.newSync().fullResync()
            telegram.failDownloads = true

            assertFalse(drainer().drain(isStopped = { false }))

            assertTrue(telegram.editedCaptions.isEmpty())
            assertEquals(rawCaption, telegram.documents.single().caption)
            assertTrue(overrides.byMessage(TEST_CHAT, 20)!!.pendingPublish)
            assertTrue(harness.captionCleaner.hasQueued())

            SyncHarness().use { fresh ->
                fresh.telegram.documents = telegram.documents
                fresh.newSync().fullResync()

                assertEquals("keep.jpg", fresh.database.fileDao().byId("f1")!!.name)
            }
        }

    @Test
    fun `encrypted tde1 file gets clean caption after drain and survives fresh resync`() =
        runBlocking {
            val keys = inMemoryKeys()
            SyncHarness(keys).use { encrypted ->
                encrypted.settings.update {
                    it.copy(encryptFiles = true, keyBackupCreated = true)
                }
                encrypted.driveKeys.markSharedKey(TEST_CHAT)
                keys.getOrCreate(CryptoKeys.CONTENT, 32)

                val secret = manifest("f1", "secret.pdf").copy(encrypted = true)
                val rawCaption = encrypted.codec.encode(secret, encrypt = true, chatId = TEST_CHAT)
                assertTrue(rawCaption.startsWith("tde1:"))
                encrypted.telegram.documents = listOf(document(20, rawCaption))

                encrypted.newSync().fullResync()
                assertTrue(drainer(encrypted).drain(isStopped = { false }))

                assertEquals("", encrypted.telegram.documents.single().caption)
                assertEquals("", encrypted.telegram.editedCaptions.getValue(20L))
                val saved = encrypted.database.captionOverrideDao().byMessage(TEST_CHAT, 20)!!
                assertTrue(saved.caption.startsWith("tde1:"))
                assertFalse(saved.caption.contains("secret.pdf"))
                assertFalse(saved.pendingPublish)

                SyncHarness(keys).use { fresh ->
                    fresh.settings.update {
                        it.copy(encryptFiles = true, keyBackupCreated = true)
                    }
                    fresh.driveKeys.markSharedKey(TEST_CHAT)
                    fresh.telegram.documents = encrypted.telegram.documents
                    fresh.telegram.publishRawFolderStateBytes(encrypted.telegram.folderStateBytes())

                    fresh.newSync().fullResync()

                    val row = fresh.database.fileDao().byId("f1")!!
                    assertEquals("secret.pdf", row.name)
                    assertTrue(row.isEncrypted)
                    assertFalse(fresh.captionCleaner.hasQueued())
                }
            }
        }

    @Test
    fun `split file cleans captions of all parts after drain and survives fresh resync intact`() =
        runBlocking {
            val whole = manifest(SPLIT_ID, "movie.mkv", SPLIT_SIZE)
            telegram.documents = listOf(
                document(12, harness.caption(partOf(whole, 2)), FileParts.PART_SIZE),
                document(11, harness.caption(partOf(whole, 1)), FileParts.PART_SIZE),
                document(10, harness.caption(FileParts.asFirstPart(whole, 3)), FileParts.PART_SIZE)
            )

            harness.newSync().fullResync()
            assertTrue(drainer().drain(isStopped = { false }))

            assertTrue(telegram.documents.all { it.caption.isEmpty() })
            assertEquals("", telegram.editedCaptions.getValue(10L))
            assertEquals("", telegram.editedCaptions.getValue(11L))
            assertEquals("", telegram.editedCaptions.getValue(12L))
            assertEquals(
                setOf(10L, 11L, 12L),
                telegram.uploadedFolderState().captionOverrides.map { it.messageId }.toSet()
            )

            SyncHarness().use { fresh ->
                fresh.telegram.documents = telegram.documents
                fresh.telegram.publishRawFolderStateBytes(telegram.folderStateBytes())

                fresh.newSync().fullResync()

                val row = fresh.database.fileDao().byId(SPLIT_ID)!!
                assertEquals("movie.mkv", row.name)
                assertEquals(3, row.partCount)
                val parts = fresh.database.filePartDao().partsOf(SPLIT_ID)
                assertEquals(listOf(0, 1, 2), parts.map { it.partIndex })
                assertEquals(listOf(10L, 11L, 12L), parts.map { it.messageId })
            }
        }

    @Test
    fun `rename after caption is cleaned updates override while channel caption stays empty`() =
        runBlocking {
            telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.jpg"))))
            harness.newSync().fullResync()
            assertTrue(drainer().drain(isStopped = { false }))
            assertEquals("", telegram.documents.single().caption)

            telegram.editedCaptions.clear()
            var edits = 0
            telegram.onEditCaption = { edits++ }

            files.rename("f1", "b.jpg", NameSortKey.of("b.jpg"), 5_000)
            files.markPendingPublish(listOf("f1"))

            assertTrue(drainer().drain(isStopped = { false }))

            assertEquals(0, edits)
            assertTrue(telegram.editedCaptions.isEmpty())
            assertEquals("", telegram.documents.single().caption)
            val saved = telegram.uploadedFolderState().captionOverrides.single { it.messageId == 20L }
            assertEquals("b.jpg", harness.codec.decode(saved.caption, TEST_CHAT)!!.name)

            SyncHarness().use { fresh ->
                fresh.telegram.documents = telegram.documents
                fresh.telegram.publishRawFolderStateBytes(telegram.folderStateBytes())

                fresh.newSync().fullResync()

                assertEquals("b.jpg", fresh.database.fileDao().byId("f1")!!.name)
            }
        }

    @Test
    fun `rate limit during cleaning asks drainer to retry and cleans on next run`() = runBlocking {
        telegram.documents = listOf(
            document(21, harness.caption(manifest("f2", "two.jpg"))),
            document(20, harness.caption(manifest("f1", "one.jpg")))
        )
        harness.newSync().fullResync()

        telegram.onEditCaption = {
            throw TelegramException(429, "Too Many Requests: retry after 5", retryAfterSeconds = 5)
        }

        assertFalse(drainer().drain(isStopped = { false }))
        assertTrue(harness.captionCleaner.hasQueued())
        assertEquals(0, overrides.pendingCount(TEST_CHAT))
        assertTrue(telegram.editedCaptions.isEmpty())

        telegram.onEditCaption = {}

        assertTrue(drainer().drain(isStopped = { false }))
        assertFalse(harness.captionCleaner.hasQueued())
        assertTrue(telegram.documents.all { it.caption.isEmpty() })
    }

    @Test
    fun `permanent edit error drops only that entry and cleans the rest`() = runBlocking {
        val raw20 = harness.caption(manifest("f1", "one.jpg"))
        telegram.documents = listOf(
            document(21, harness.caption(manifest("f2", "two.jpg"))),
            document(20, raw20)
        )
        harness.newSync().fullResync()

        telegram.onEditCaption = { id ->
            if (id == 20L) throw TelegramException(400, "MESSAGE_ID_INVALID")
        }

        assertTrue(drainer().drain(isStopped = { false }))

        assertFalse(harness.captionCleaner.hasQueued())
        assertEquals(raw20, telegram.documents.single { it.messageId == 20L }.caption)
        assertEquals("", telegram.documents.single { it.messageId == 21L }.caption)
    }

    @Test
    fun `published empty tombstone never clears channel caption`() = runBlocking {
        val rawCaption = harness.caption(manifest("f1", "a.jpg"))
        telegram.documents = listOf(document(20, rawCaption))
        overrides.insertIfAbsent(
            CaptionOverrideEntity(TEST_CHAT, 20, "", clock = 100, pendingPublish = false)
        )
        harness.captionCleaner.queue(TEST_CHAT, 20, rawCaption)

        assertTrue(drainer().drain(isStopped = { false }))

        assertTrue(telegram.editedCaptions.isEmpty())
        assertEquals(rawCaption, telegram.documents.single().caption)
        assertFalse(harness.captionCleaner.hasQueued())
    }

    @Test
    fun `queued entry for another inactive chat does not cause retry loop`() = runBlocking {
        val rawCaption = harness.caption(manifest("f1", "other.jpg"))
        harness.captionCleaner.queue(OTHER_CHAT, 99, rawCaption)

        assertTrue(drainer().drain(isStopped = { false }))

        assertTrue(telegram.editedCaptions.isEmpty())
        val pending = overrides.byMessage(OTHER_CHAT, 99)
        assertNotNull(pending)
        assertTrue(pending!!.pendingPublish)
    }

    @Test
    fun `manifest publisher never writes manifest to channel caption`() = runBlocking {
        telegram.documents = listOf(document(20, harness.caption(manifest("f1", "a.jpg"))))
        harness.newSync().fullResync()
        files.rename("f1", "b.jpg", NameSortKey.of("b.jpg"), 4_000)

        publisher().publish(files.byId("f1")!!)

        assertTrue(telegram.editedCaptions.isEmpty())
        val saved = overrides.byMessage(TEST_CHAT, 20)!!
        assertEquals("b.jpg", harness.codec.decode(saved.caption, TEST_CHAT)!!.name)
        assertTrue(saved.pendingPublish)
    }

    private fun inMemoryKeys(): WrappedKeyRepository {
        val store = mutableMapOf<String, ByteArray>()
        return object : WrappedKeyRepository {
            override fun getOrCreate(name: String, sizeBytes: Int) =
                store.getOrPut(name) { ByteArray(sizeBytes).also(SecureRandom()::nextBytes) }

            override fun wasRecreated(name: String) = false
            override fun get(name: String) = store[name]
            override fun exists(name: String) = name in store

            override fun store(name: String, key: ByteArray) {
                store[name] = key
            }
        }
    }

    private fun partOf(manifest: RemoteFileManifest, index: Int) = manifest.copy(
        version = RemoteFileManifest.PART_VERSION,
        partCount = 3,
        partIndex = index,
        partOffset = FileParts.offsetOf(index),
        partSize = FileParts.sizeOf(index, SPLIT_SIZE)
    )

    private fun publisher(on: SyncHarness = harness) = FileManifestPublisher(
        manifestCodec = on.codec,
        folderPathResolver = on.folderPaths,
        filePartDao = on.database.filePartDao(),
        captionOverrideDao = on.database.captionOverrideDao()
    )

    private fun drainer(on: SyncHarness = harness) = PublishOutboxDrainer(
        fileDao = on.database.fileDao(),
        folderDao = on.database.folderDao(),
        pendingDeleteDao = on.database.pendingDeleteDao(),
        telegramClient = on.telegram,
        manifestPublisher = publisher(on),
        folderStateSynchronizer = on.folderState,
        tombstoneDao = on.database.folderTombstoneDao(),
        database = on.database,
        captionCleaner = on.captionCleaner
    )

    private companion object {
        const val OTHER_CHAT = 999L
        const val SPLIT_ID = "split"
        val SPLIT_SIZE = FileParts.PART_SIZE * 2 + 1_000
    }
}
