package com.drdisagree.teledrive.presentation.cleanup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.DeleteConsentRequest
import com.drdisagree.teledrive.core.files.SpaceCleanupScheduler
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.repository.ActiveChannel
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.domain.model.FileQuerySpec
import com.drdisagree.teledrive.domain.model.FileSortField
import com.drdisagree.teledrive.domain.model.SortDirection
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.domain.repository.CacheRepository
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.presentation.common.toUiText
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.cleanup_moving_to_trash
import com.drdisagree.teledrive.resources.files_removed_local_copies
import com.drdisagree.teledrive.resources.message_cache_cleared
import com.drdisagree.teledrive.resources.message_moved_to_trash_count
import com.drdisagree.teledrive.resources.message_thumbnails_cleared
import com.drdisagree.teledrive.resources.message_trash_emptied
import com.drdisagree.teledrive.resources.settings_free_up_space_started
import com.drdisagree.teledrive.resources.settings_nothing_to_remove
import com.drdisagree.teledrive.resources.trash_emptying
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class CleanupViewModel(
    private val cacheRepository: CacheRepository,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val settingsRepository: SettingsRepository,
    private val fileDao: FileDao,
    private val activeChannel: ActiveChannel,
    private val spaceCleanupScheduler: SpaceCleanupScheduler
) : ViewModel() {

    private val selectedLargeFileIds = MutableStateFlow<Set<String>>(emptySet())
    private val selectedDuplicateIds = MutableStateFlow<Set<String>>(emptySet())
    private val working = MutableStateFlow<UiText?>(null)

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _deleteConsentRequests =
        MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()

    private val reclaimable: Flow<Pair<Long, Int>> = activeChannel.observe()
        .flatMapLatest { chatId ->
            fileDao.observeReclaimableBytes(chatId).map { bytes ->
                val count = if (bytes > 0L) fileDao.reclaimableFileIds(chatId).size else 0
                bytes to count
            }
        }

    private val driveFiles: Flow<List<DriveFile>> = settingsRepository.preferences
        .map { it.showHiddenFiles to it.showArchivedFiles }
        .distinctUntilChanged()
        .flatMapLatest { (showHidden, showArchived) ->
            fileRepository.observeFiles(
                FileQuerySpec(
                    showHidden = showHidden,
                    showArchived = showArchived,
                    sortField = FileSortField.SIZE,
                    sortDirection = SortDirection.DESCENDING
                )
            )
        }

    private val interactionState: Flow<InteractionState> = combine(
        settingsRepository.preferences,
        selectedLargeFileIds,
        selectedDuplicateIds,
        working,
        ::InteractionState
    )

    val uiState: StateFlow<CleanupUiState> = combine(
        cacheRepository.observeStats(),
        reclaimable,
        trashRepository.observeTrashSummary(),
        driveFiles,
        interactionState
    ) { cacheStats, reclaimableInfo, trashSummary, files, interaction ->
        val (reclaimableBytes, reclaimableCount) = reclaimableInfo
        val largeFiles = files.filter { it.sizeBytes > LARGE_FILE_THRESHOLD_BYTES }
        val duplicateGroups = findDuplicateGroups(files)

        val validLargeIds = largeFiles.mapTo(HashSet()) { it.id }
        val validDuplicateIds = duplicateGroups.flatMapTo(HashSet()) { group ->
            group.files.map { it.id }
        }

        CleanupUiState(
            loading = false,
            appCacheBytes = cacheStats.appCacheBytes,
            thumbnailBytes = cacheStats.thumbnailBytes,
            reclaimableBytes = reclaimableBytes,
            reclaimableCount = reclaimableCount,
            trashBytes = trashSummary.totalBytes,
            trashItemCount = trashSummary.itemCount,
            trashAutoClearDays = interaction.prefs.trashAutoClearDays,
            autoCleanCacheEnabled = interaction.prefs.autoCleanCacheEnabled,
            lastAutoCleanAt = interaction.prefs.lastAutoCleanAt,
            largeFiles = largeFiles,
            selectedLargeFileIds = interaction.selectedLarge intersect validLargeIds,
            duplicateGroups = duplicateGroups,
            selectedDuplicateIds = interaction.selectedDuplicates intersect validDuplicateIds,
            working = interaction.working
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CleanupUiState())

    init {
        viewModelScope.launch {
            cacheRepository.refreshStats()
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            cacheRepository.clearAppCache()
            _messages.tryEmit(UiText.Resource(Res.string.message_cache_cleared))
        }
    }

    fun clearThumbnails() {
        viewModelScope.launch {
            cacheRepository.clearThumbnails()
            _messages.tryEmit(UiText.Resource(Res.string.message_thumbnails_cleared))
        }
    }

    fun freeUpSpace() {
        if (!fileRepository.needsLocalCopyConsent()) {
            spaceCleanupScheduler.freeUpSpace()
            _messages.tryEmit(UiText.Resource(Res.string.settings_free_up_space_started))
            return
        }

        viewModelScope.launch {
            when (val result = fileRepository.freeUpSpace()) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest

                    if (consent != null) {
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        _messages.tryEmit(
                            if (result.value.deletedCount == 0) {
                                UiText.Resource(Res.string.settings_nothing_to_remove)
                            } else {
                                UiText.PluralResource(
                                    Res.plurals.files_removed_local_copies,
                                    result.value.deletedCount,
                                    result.value.deletedCount
                                )
                            }
                        )
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            working.value = UiText.Resource(Res.string.trash_emptying)
            val result = withContext(NonCancellable) { trashRepository.emptyTrash() }
            working.value = null

            when (result) {
                is AppResult.Success ->
                    _messages.tryEmit(UiText.Resource(Res.string.message_trash_emptied))

                is AppResult.Failure ->
                    _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    fun setAutoCleanCache(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(autoCleanCacheEnabled = enabled) }
        }
    }

    fun toggleLargeFileSelection(id: String) {
        selectedLargeFileIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearLargeFileSelection() {
        selectedLargeFileIds.value = emptySet()
    }

    fun toggleDuplicateSelection(id: String) {
        selectedDuplicateIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearDuplicateSelection() {
        selectedDuplicateIds.value = emptySet()
    }

    fun trashSelectedLargeFiles() {
        val ids = uiState.value.selectedLargeFileIds.toList()
        moveSelectionToTrash(ids) { selectedLargeFileIds.value = emptySet() }
    }

    fun trashSelectedDuplicates() {
        val ids = uiState.value.selectedDuplicateIds.toList()
        moveSelectionToTrash(ids) { selectedDuplicateIds.value = emptySet() }
    }

    private fun moveSelectionToTrash(ids: List<String>, clearSelection: () -> Unit) {
        if (ids.isEmpty()) return

        viewModelScope.launch {
            working.value = UiText.Resource(Res.string.cleanup_moving_to_trash)
            val result = withContext(NonCancellable) { trashRepository.moveFilesToTrash(ids) }
            working.value = null

            when (result) {
                is AppResult.Success -> {
                    clearSelection()
                    _messages.tryEmit(
                        UiText.Resource(Res.string.message_moved_to_trash_count, ids.size)
                    )
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private data class InteractionState(
        val prefs: UserPreferences,
        val selectedLarge: Set<String>,
        val selectedDuplicates: Set<String>,
        val working: UiText?
    )

    companion object {
        const val LARGE_FILE_THRESHOLD_BYTES: Long = 100L * 1024 * 1024
    }
}
