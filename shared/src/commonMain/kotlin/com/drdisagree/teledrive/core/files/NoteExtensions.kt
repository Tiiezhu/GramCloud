package com.drdisagree.teledrive.core.files

object NoteExtensions {

    const val DEFAULT = ".txt"

    val SUPPORTED: List<String> = listOf(".txt", ".md", ".json", ".log", ".csv")

    fun normalize(extension: String): String {
        val trimmed = extension.trim().lowercase()
        if (trimmed.isEmpty() || trimmed == ".") return DEFAULT
        return if (trimmed.startsWith('.')) trimmed else ".$trimmed"
    }

    fun fromFileName(fileName: String): String? {
        val dot = fileName.lastIndexOf('.')
        if (dot <= 0 || dot == fileName.lastIndex) return null
        return ".${fileName.substring(dot + 1).lowercase()}"
    }
}
