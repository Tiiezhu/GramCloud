package com.drdisagree.teledrive.domain.model

import com.drdisagree.teledrive.core.telegram.DriveTitles

data class DriveChannel(
    val chatId: Long,
    val title: String,
    val fileCount: Int,
    val remoteFileCount: Int,
    val storedBytes: Long,
    val backupFolders: Set<String>,
    val pausedBackupFolders: Set<String> = emptySet(),
    val replacingBackupFolders: Set<String> = emptySet(),
    val backupPaused: Boolean = false,
    val ownKey: Boolean = false,
    val keyReady: Boolean = false,
    val encryptUploads: Boolean = false,
    val photoPath: String?,
    val isActive: Boolean,
    val isIndexed: Boolean,
    val lastOpenedAt: Long,
    val lockedFiles: Int = 0
) {

    /** The part the user chose, empty for a drive that was never named. */
    val label: String
        get() = DriveTitles.stripPrefix(title)

    val activeBackupFolders: Set<String>
        get() = backupFolders - pausedBackupFolders

    val backingUpFolders: Set<String>
        get() = if (backupPaused) emptySet() else activeBackupFolders

    val displayName: String
        get() = displayNameOf(title)

    companion object {
        const val DRIVE_PREFIX = DriveTitles.CURRENT_PREFIX

        fun displayNameOf(title: String): String =
            DriveTitles.stripPrefix(title).ifEmpty { DRIVE_PREFIX }
    }
}
