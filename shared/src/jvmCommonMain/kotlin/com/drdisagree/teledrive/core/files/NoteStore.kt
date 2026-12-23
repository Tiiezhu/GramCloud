package com.drdisagree.teledrive.core.files

import java.io.File

class NoteStore(
    private val storagePaths: AppStoragePaths
) {

    fun write(name: String, body: String, existingPath: String?): File {
        val directory = directory().apply { mkdirs() }
        val target = existingPath?.let(::File)?.takeIf { it.parentFile == directory }
            ?: File(directory, name)

        if (target.name != name) {
            val renamed = File(directory, name)
            target.renameTo(renamed)
            renamed.writeText(body)
            return renamed
        }

        target.writeText(body)
        return target
    }

    fun read(path: String): String? = File(path).takeIf { it.isFile }?.readText()

    fun holds(path: String): Boolean = File(path).parentFile == directory()

    fun fileName(title: String, extension: String = NoteExtensions.DEFAULT): String {
        val ext = NoteExtensions.normalize(extension)
        val safe = FileNameUtils.sanitize(title.trim().ifEmpty { UNTITLED })
        return if (safe.endsWith(ext, ignoreCase = true)) safe else "$safe$ext"
    }

    private fun directory() = File(storagePaths.filesDir, NOTE_DIR)

    private companion object {
        const val NOTE_DIR = "notes"
        const val UNTITLED = "Note"
    }
}
