package com.drdisagree.teledrive.presentation.cleanup

import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.common.UiText

data class TrashSummary(
    val itemCount: Int = 0,
    val totalBytes: Long = 0L
)

data class DuplicateGroup(
    val key: String,
    val files: List<DriveFile>,
    val matchedByHash: Boolean
) {
    val displayName: String get() = files.firstOrNull()?.name.orEmpty()
    val fileSizeBytes: Long get() = files.firstOrNull()?.sizeBytes ?: 0L
    val totalBytes: Long get() = files.sumOf { it.sizeBytes }
}

data class CleanupUiState(
    val loading: Boolean = true,
    val appCacheBytes: Long = 0L,
    val thumbnailBytes: Long = 0L,
    val reclaimableBytes: Long = 0L,
    val reclaimableCount: Int = 0,
    val trashBytes: Long = 0L,
    val trashItemCount: Int = 0,
    val trashAutoClearDays: Int = 30,
    val autoCleanCacheEnabled: Boolean = false,
    val lastAutoCleanAt: Long = 0L,
    val largeFiles: List<DriveFile> = emptyList(),
    val selectedLargeFileIds: Set<String> = emptySet(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val selectedDuplicateIds: Set<String> = emptySet(),
    val working: UiText? = null
) {
    /** Only truly safe/reclaimable storage. Large files and cloud duplicates are never included. */
    val totalCleanableBytes: Long
        get() = appCacheBytes + thumbnailBytes + reclaimableBytes + trashBytes

    val selectedLargeFilesBytes: Long
        get() = largeFiles.sumOf { if (it.id in selectedLargeFileIds) it.sizeBytes else 0L }

    val selectedDuplicatesBytes: Long
        get() = duplicateGroups
            .asSequence()
            .flatMap { it.files.asSequence() }
            .filter { it.id in selectedDuplicateIds }
            .distinctBy { it.id }
            .sumOf { it.sizeBytes }
}
