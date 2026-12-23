package com.drdisagree.teledrive.core.files

import com.drdisagree.teledrive.data.repository.FakeStoragePaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteStoreAndMimeTypesTest {

    private val noteStore = NoteStore(FakeStoragePaths())

    @Test
    fun `note file name defaults to txt and honors chosen extension`() {
        assertEquals("Ideas.txt", noteStore.fileName("Ideas"))
        assertEquals("Note.txt", noteStore.fileName("   "))
        assertEquals("Readme.md", noteStore.fileName("Readme", ".md"))
        assertEquals("config.json", noteStore.fileName("config", ".json"))
        assertEquals("debug.log", noteStore.fileName("debug", ".log"))
        assertEquals("items.csv", noteStore.fileName("items", ".csv"))
        assertEquals("items.csv", noteStore.fileName("items", "csv"))
    }

    @Test
    fun `note file name does not double an existing matching extension`() {
        assertEquals("notes.txt", noteStore.fileName("notes.txt", ".txt"))
        assertEquals("NOTES.TXT", noteStore.fileName("NOTES.TXT", ".txt"))
        assertEquals("hshshshb.md", noteStore.fileName("hshshshb.md", ".md"))
        assertEquals("data.json", noteStore.fileName("data.json", ".json"))
        assertEquals("report.csv", noteStore.fileName("report.csv", ".csv"))
    }

    @Test
    fun `note extension extraction preserves existing extensions and ignores extensionless names`() {
        assertEquals(".md", NoteExtensions.fromFileName("todo.md"))
        assertEquals(".csv", NoteExtensions.fromFileName("TABLE.CSV"))
        assertNull(NoteExtensions.fromFileName("README"))
        assertNull(NoteExtensions.fromFileName(".env"))
    }

    @Test
    fun `text mime types map note extensions accurately and upload as text plain`() {
        assertEquals("text/plain", MimeTypes.fromFileName("a.txt"))
        assertEquals("text/plain", MimeTypes.fromFileName("a.log"))
        assertEquals("text/markdown", MimeTypes.fromFileName("a.md"))
        assertEquals("application/json", MimeTypes.fromFileName("a.json"))
        assertEquals("text/csv", MimeTypes.fromFileName("a.csv"))

        for (ext in NoteExtensions.SUPPORTED) {
            val name = "sample$ext"
            val mime = MimeTypes.fromFileName(name)
            assertTrue("Expected text name for $name", MimeTypes.isTextName(name))
            assertTrue("Expected text mime for $name ($mime)", MimeTypes.isText(mime))
            assertEquals("text/plain", MimeTypes.uploadMimeType(mime, name))
        }

        assertEquals("application/pdf", MimeTypes.uploadMimeType("application/pdf", "doc.pdf"))
        assertEquals("image/jpeg", MimeTypes.uploadMimeType("image/jpeg", "photo.jpg"))
    }
}
