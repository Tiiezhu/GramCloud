package com.drdisagree.teledrive.core.telegram

/**
 * Pure naming and legacy-migration rules for storage channels.
 *
 * New drives use [CURRENT_PREFIX] ("GramCloud"); existing [LEGACY_PREFIX] ("TeleDrive") channels
 * are still recognized and renamed in place, while custom user titles are left untouched.
 */
object DriveTitles {

    const val CURRENT_PREFIX = "GramCloud"
    const val LEGACY_PREFIX = "TeleDrive"
    const val MAX_LABEL_LENGTH = 48

    val SEARCH_TITLES: List<String> = listOf(CURRENT_PREFIX, LEGACY_PREFIX)

    fun stripPrefix(title: String): String {
        val trimmed = title.trim()
        return when {
            trimmed == CURRENT_PREFIX -> ""
            trimmed.startsWith("$CURRENT_PREFIX ") -> trimmed.removePrefix(CURRENT_PREFIX).trim()
            trimmed == LEGACY_PREFIX -> ""
            trimmed.startsWith("$LEGACY_PREFIX ") -> trimmed.removePrefix(LEGACY_PREFIX).trim()
            else -> trimmed
        }
    }

    fun formatTitle(label: String): String {
        val trimmed = stripPrefix(label).take(MAX_LABEL_LENGTH).trim()
        return if (trimmed.isEmpty()) CURRENT_PREFIX else "$CURRENT_PREFIX $trimmed"
    }

    fun isPrimaryDriveTitle(title: String): Boolean =
        title == CURRENT_PREFIX || title == LEGACY_PREFIX

    fun isCurrentTitle(title: String): Boolean =
        title == CURRENT_PREFIX || title.startsWith("$CURRENT_PREFIX ")

    fun isLegacyTitle(title: String): Boolean =
        title == LEGACY_PREFIX || title.startsWith("$LEGACY_PREFIX ")

    fun isDriveTitle(title: String): Boolean =
        isCurrentTitle(title) || isLegacyTitle(title)

    /**
     * Returns the renamed title for a legacy TeleDrive channel, or null when the channel already
     * uses the current prefix or has a custom user title that must not be overwritten.
     */
    fun migratedTitle(title: String): String? {
        if (!isLegacyTitle(title)) return null
        val suffix = title.removePrefix(LEGACY_PREFIX).trim()
        return if (suffix.isEmpty()) CURRENT_PREFIX else "$CURRENT_PREFIX $suffix"
    }
}
