package com.drdisagree.teledrive.presentation.cleanup

import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.TrashItem
import com.drdisagree.teledrive.domain.repository.TrashRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal fun TrashRepository.observeTrashSummary(): Flow<TrashSummary> =
    observeTrash().map { items ->
        var bytes = 0L
        val folderQueue = ArrayDeque<String>()

        for (item in items) {
            when (item) {
                is TrashItem.File -> bytes += item.file.sizeBytes
                is TrashItem.Folder -> folderQueue.add(item.folder.id)
            }
        }

        var depth = 0
        while (folderQueue.isNotEmpty() && depth++ < MAX_TRASH_WALK_DEPTH) {
            val layer = folderQueue.toList()
            folderQueue.clear()

            for (folderId in layer) {
                for (child in trashedChildren(folderId)) {
                    when (child) {
                        is TrashItem.File -> bytes += child.file.sizeBytes
                        is TrashItem.Folder -> folderQueue.add(child.folder.id)
                    }
                }
            }
        }

        TrashSummary(itemCount = items.size, totalBytes = bytes)
    }

internal fun findDuplicateGroups(files: List<DriveFile>): List<DuplicateGroup> {
    val groups = mutableListOf<DuplicateGroup>()

    val withHash = files.filter { !it.contentHash.isNullOrBlank() }
    val withoutHash = files.filter { it.contentHash.isNullOrBlank() && it.sizeBytes > 0L }

    withHash
        .groupBy { it.contentHash!! }
        .forEach { (hash, matches) ->
            if (matches.size >= 2) {
                groups += DuplicateGroup(
                    key = "hash:$hash",
                    files = matches.sortedBy { it.addedAt },
                    matchedByHash = true
                )
            }
        }

    withoutHash
        .groupBy { it.name.lowercase() to it.sizeBytes }
        .forEach { (key, matches) ->
            if (matches.size >= 2) {
                groups += DuplicateGroup(
                    key = "meta:${key.first}:${key.second}",
                    files = matches.sortedBy { it.addedAt },
                    matchedByHash = false
                )
            }
        }

    return groups.sortedByDescending { group ->
        group.files.drop(1).sumOf { it.sizeBytes }
    }
}

private const val MAX_TRASH_WALK_DEPTH = 64
