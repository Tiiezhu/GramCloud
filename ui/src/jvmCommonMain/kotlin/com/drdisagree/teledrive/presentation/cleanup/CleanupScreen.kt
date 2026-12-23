package com.drdisagree.teledrive.presentation.cleanup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.domain.model.DriveFile
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.common.resolve
import com.drdisagree.teledrive.presentation.components.BlockingProgressDialog
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.FileThumbnail
import com.drdisagree.teledrive.presentation.components.IconTooltip
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.presentation.platform.LocalDeleteConsentLauncher
import com.drdisagree.teledrive.presentation.theme.ChartPalette
import com.drdisagree.teledrive.presentation.theme.harmonizedWithPrimary
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.cleanup_action_free_up
import com.drdisagree.teledrive.resources.cleanup_app_cache_confirm_message
import com.drdisagree.teledrive.resources.cleanup_app_cache_confirm_title
import com.drdisagree.teledrive.resources.cleanup_app_cache_subtitle
import com.drdisagree.teledrive.resources.cleanup_app_cache_title
import com.drdisagree.teledrive.resources.cleanup_clear_selection
import com.drdisagree.teledrive.resources.cleanup_confirm_trash_message
import com.drdisagree.teledrive.resources.cleanup_confirm_trash_title
import com.drdisagree.teledrive.resources.cleanup_copy_cloud_only
import com.drdisagree.teledrive.resources.cleanup_copy_count
import com.drdisagree.teledrive.resources.cleanup_copy_device_and_cloud
import com.drdisagree.teledrive.resources.cleanup_copy_device_only
import com.drdisagree.teledrive.resources.cleanup_duplicates_all_selected_warning
import com.drdisagree.teledrive.resources.cleanup_duplicates_empty
import com.drdisagree.teledrive.resources.cleanup_duplicates_match_hash
import com.drdisagree.teledrive.resources.cleanup_duplicates_match_meta
import com.drdisagree.teledrive.resources.cleanup_duplicates_note
import com.drdisagree.teledrive.resources.cleanup_duplicates_title
import com.drdisagree.teledrive.resources.cleanup_group_count
import com.drdisagree.teledrive.resources.cleanup_large_files_empty
import com.drdisagree.teledrive.resources.cleanup_large_files_note
import com.drdisagree.teledrive.resources.cleanup_large_files_title
import com.drdisagree.teledrive.resources.cleanup_last_auto_clean
import com.drdisagree.teledrive.resources.cleanup_local_copies_subtitle
import com.drdisagree.teledrive.resources.cleanup_local_copies_title
import com.drdisagree.teledrive.resources.cleanup_move_to_trash
import com.drdisagree.teledrive.resources.cleanup_section_review
import com.drdisagree.teledrive.resources.cleanup_section_safe
import com.drdisagree.teledrive.resources.cleanup_section_schedule
import com.drdisagree.teledrive.resources.cleanup_selected_summary
import com.drdisagree.teledrive.resources.cleanup_show_all
import com.drdisagree.teledrive.resources.cleanup_show_less
import com.drdisagree.teledrive.resources.cleanup_summary_excludes_note
import com.drdisagree.teledrive.resources.cleanup_summary_subtitle
import com.drdisagree.teledrive.resources.cleanup_thumbnails_subtitle
import com.drdisagree.teledrive.resources.cleanup_thumbnails_title
import com.drdisagree.teledrive.resources.cleanup_title
import com.drdisagree.teledrive.resources.cleanup_trash_empty_short
import com.drdisagree.teledrive.resources.cleanup_trash_open
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_clear
import com.drdisagree.teledrive.resources.common_free_space
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.home_cleanup_clean_title
import com.drdisagree.teledrive.resources.item_count
import com.drdisagree.teledrive.resources.settings_auto_clean_cache
import com.drdisagree.teledrive.resources.settings_auto_clean_cache_summary
import com.drdisagree.teledrive.resources.settings_clear_thumbnails_title
import com.drdisagree.teledrive.resources.settings_free_up_space_title
import com.drdisagree.teledrive.resources.settings_gallery_previews_regenerated_browse
import com.drdisagree.teledrive.resources.settings_local_copies_files_already
import com.drdisagree.teledrive.resources.trash
import com.drdisagree.teledrive.resources.trash_auto_clear_after_days
import com.drdisagree.teledrive.resources.trash_empty_trash_action
import com.drdisagree.teledrive.resources.trash_empty_trash_title
import com.drdisagree.teledrive.resources.trash_items_permanently_deleted_device
import com.drdisagree.teledrive.resources.trash_kept_until_removed
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CleanupScreen(
    onBack: () -> Unit,
    onOpenTrash: () -> Unit,
    viewModel: CleanupViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteConsentLauncher = LocalDeleteConsentLauncher.current

    var confirmClearAppCache by remember { mutableStateOf(false) }
    var confirmClearThumbnails by remember { mutableStateOf(false) }
    var confirmFreeUpSpace by remember { mutableStateOf(false) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var confirmTrashLargeFiles by remember { mutableStateOf(false) }
    var confirmTrashDuplicates by remember { mutableStateOf(false) }

    var showAllLargeFiles by remember { mutableStateOf(false) }
    var showAllDuplicates by remember { mutableStateOf(false) }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    LaunchedEffect(Unit) {
        viewModel.deleteConsentRequests.collect { request ->
            deleteConsentLauncher.launch(request) { granted ->
                if (granted) viewModel.freeUpSpace()
            }
        }
    }

    state.working?.let { message ->
        BlockingProgressDialog(message = message.resolve())
    }

    if (confirmClearAppCache) {
        ConfirmDialog(
            title = stringResource(Res.string.cleanup_app_cache_confirm_title),
            message = stringResource(Res.string.cleanup_app_cache_confirm_message),
            confirmLabel = stringResource(Res.string.common_clear),
            onConfirm = {
                confirmClearAppCache = false
                viewModel.clearAppCache()
            },
            onDismiss = { confirmClearAppCache = false }
        )
    }

    if (confirmClearThumbnails) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_clear_thumbnails_title),
            message = stringResource(Res.string.settings_gallery_previews_regenerated_browse),
            confirmLabel = stringResource(Res.string.common_clear),
            onConfirm = {
                confirmClearThumbnails = false
                viewModel.clearThumbnails()
            },
            onDismiss = { confirmClearThumbnails = false }
        )
    }

    if (confirmFreeUpSpace) {
        ConfirmDialog(
            title = stringResource(
                Res.string.settings_free_up_space_title,
                Formatters.bytes(state.reclaimableBytes)
            ),
            message = stringResource(Res.string.settings_local_copies_files_already),
            confirmLabel = stringResource(Res.string.common_free_space),
            destructive = true,
            onConfirm = {
                confirmFreeUpSpace = false
                viewModel.freeUpSpace()
            },
            onDismiss = { confirmFreeUpSpace = false }
        )
    }

    if (confirmEmptyTrash) {
        ConfirmDialog(
            title = stringResource(Res.string.trash_empty_trash_title),
            message = stringResource(Res.string.trash_items_permanently_deleted_device),
            confirmLabel = stringResource(Res.string.trash_empty_trash_action),
            destructive = true,
            onConfirm = {
                confirmEmptyTrash = false
                viewModel.emptyTrash()
            },
            onDismiss = { confirmEmptyTrash = false }
        )
    }

    if (confirmTrashLargeFiles && state.selectedLargeFileIds.isNotEmpty()) {
        val countLabel = pluralStringResource(
            Res.plurals.file_count,
            state.selectedLargeFileIds.size,
            state.selectedLargeFileIds.size
        )
        ConfirmDialog(
            title = stringResource(
                Res.string.cleanup_confirm_trash_title,
                countLabel,
                Formatters.bytes(state.selectedLargeFilesBytes)
            ),
            message = stringResource(Res.string.cleanup_confirm_trash_message),
            confirmLabel = stringResource(Res.string.cleanup_move_to_trash),
            destructive = true,
            onConfirm = {
                confirmTrashLargeFiles = false
                viewModel.trashSelectedLargeFiles()
            },
            onDismiss = { confirmTrashLargeFiles = false }
        )
    }

    if (confirmTrashDuplicates && state.selectedDuplicateIds.isNotEmpty()) {
        val countLabel = pluralStringResource(
            Res.plurals.file_count,
            state.selectedDuplicateIds.size,
            state.selectedDuplicateIds.size
        )
        ConfirmDialog(
            title = stringResource(
                Res.string.cleanup_confirm_trash_title,
                countLabel,
                Formatters.bytes(state.selectedDuplicatesBytes)
            ),
            message = stringResource(Res.string.cleanup_confirm_trash_message),
            confirmLabel = stringResource(Res.string.cleanup_move_to_trash),
            destructive = true,
            onConfirm = {
                confirmTrashDuplicates = false
                viewModel.trashSelectedDuplicates()
            },
            onDismiss = { confirmTrashDuplicates = false }
        )
    }

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(
                            text = stringResource(Res.string.cleanup_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.common_back)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@GlassScaffold
        }

        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding.add(horizontal = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "summary") {
                    CleanupSummaryCard(totalCleanableBytes = state.totalCleanableBytes)
                }

                item(key = "safe-cleanup") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CleanupSectionHeader(stringResource(Res.string.cleanup_section_safe))
                        SafeCategoriesCard(
                            state = state,
                            onClearAppCache = { confirmClearAppCache = true },
                            onClearThumbnails = { confirmClearThumbnails = true },
                            onFreeUpSpace = { confirmFreeUpSpace = true },
                            onOpenTrash = onOpenTrash,
                            onEmptyTrash = { confirmEmptyTrash = true }
                        )
                    }
                }

                item(key = "auto-schedule") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CleanupSectionHeader(stringResource(Res.string.cleanup_section_schedule))
                        AutoCleanScheduleCard(
                            enabled = state.autoCleanCacheEnabled,
                            lastAutoCleanAt = state.lastAutoCleanAt,
                            onToggle = viewModel::setAutoCleanCache
                        )
                    }
                }

                item(key = "large-files") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CleanupSectionHeader(stringResource(Res.string.cleanup_section_review))
                        LargeFilesCard(
                            files = state.largeFiles,
                            selectedIds = state.selectedLargeFileIds,
                            selectedBytes = state.selectedLargeFilesBytes,
                            showAll = showAllLargeFiles,
                            onToggleShowAll = { showAllLargeFiles = !showAllLargeFiles },
                            onToggleSelect = viewModel::toggleLargeFileSelection,
                            onClearSelection = viewModel::clearLargeFileSelection,
                            onTrashSelected = { confirmTrashLargeFiles = true }
                        )
                    }
                }

                item(key = "duplicates") {
                    DuplicatesCard(
                        groups = state.duplicateGroups,
                        selectedIds = state.selectedDuplicateIds,
                        selectedBytes = state.selectedDuplicatesBytes,
                        showAll = showAllDuplicates,
                        onToggleShowAll = { showAllDuplicates = !showAllDuplicates },
                        onToggleSelect = viewModel::toggleDuplicateSelection,
                        onClearSelection = viewModel::clearDuplicateSelection,
                        onTrashSelected = { confirmTrashDuplicates = true }
                    )
                }
            }

            VerticalScrollbar(
                listState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}

@Composable
private fun CleanupSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() }
    )
}

@Composable
private fun CleanupIconChip(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(ICON_TILE)
            .background(tint.copy(alpha = TILE_ALPHA), MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(ICON_SIZE)
        )
    }
}

@Composable
private fun CleanupSummaryCard(totalCleanableBytes: Long) {
    val clean = totalCleanableBytes <= 0L
    val chipColor = if (clean) {
        ChartPalette.Green.harmonizedWithPrimary()
    } else {
        ChartPalette.Teal.harmonizedWithPrimary()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CARD_PADDING),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CleanupIconChip(
                    icon = if (clean) Icons.Filled.CheckCircle else Icons.Filled.CleaningServices,
                    tint = chipColor
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (clean) {
                            stringResource(Res.string.home_cleanup_clean_title)
                        } else {
                            Formatters.bytes(totalCleanableBytes)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (clean) {
                            Formatters.bytes(0L)
                        } else {
                            stringResource(Res.string.cleanup_summary_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(Res.string.cleanup_summary_excludes_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SafeCategoriesCard(
    state: CleanupUiState,
    onClearAppCache: () -> Unit,
    onClearThumbnails: () -> Unit,
    onFreeUpSpace: () -> Unit,
    onOpenTrash: () -> Unit,
    onEmptyTrash: () -> Unit
) {
    val cacheColor = ChartPalette.Blue.harmonizedWithPrimary()
    val thumbColor = ChartPalette.Violet.harmonizedWithPrimary()
    val localColor = ChartPalette.Teal.harmonizedWithPrimary()
    val trashColor = ChartPalette.Rose.harmonizedWithPrimary()

    val localFileCountLabel = pluralStringResource(
        Res.plurals.file_count,
        state.reclaimableCount,
        state.reclaimableCount
    )
    val trashItemCountLabel = pluralStringResource(
        Res.plurals.item_count,
        state.trashItemCount,
        state.trashItemCount
    )
    val trashRuleLabel = if (state.trashAutoClearDays > 0) {
        stringResource(Res.string.trash_auto_clear_after_days, state.trashAutoClearDays)
    } else {
        stringResource(Res.string.trash_kept_until_removed)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            SafeCategoryRow(
                icon = Icons.Filled.ClearAll,
                chipColor = cacheColor,
                title = stringResource(Res.string.cleanup_app_cache_title),
                subtitle = stringResource(Res.string.cleanup_app_cache_subtitle),
                sizeText = Formatters.bytes(state.appCacheBytes),
                actions = {
                    OutlinedButton(
                        onClick = onClearAppCache,
                        enabled = state.appCacheBytes > 0L,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            text = stringResource(Res.string.common_clear),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            SafeCategoryRow(
                icon = Icons.Filled.HideImage,
                chipColor = thumbColor,
                title = stringResource(Res.string.cleanup_thumbnails_title),
                subtitle = stringResource(Res.string.cleanup_thumbnails_subtitle),
                sizeText = Formatters.bytes(state.thumbnailBytes),
                actions = {
                    OutlinedButton(
                        onClick = onClearThumbnails,
                        enabled = state.thumbnailBytes > 0L,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            text = stringResource(Res.string.common_clear),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            SafeCategoryRow(
                icon = Icons.Filled.PhoneAndroid,
                chipColor = localColor,
                title = stringResource(Res.string.cleanup_local_copies_title),
                subtitle = stringResource(
                    Res.string.cleanup_local_copies_subtitle,
                    localFileCountLabel
                ),
                sizeText = Formatters.bytes(state.reclaimableBytes),
                actions = {
                    OutlinedButton(
                        onClick = onFreeUpSpace,
                        enabled = state.reclaimableBytes > 0L || state.reclaimableCount > 0,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            text = stringResource(Res.string.cleanup_action_free_up),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            SafeCategoryRow(
                icon = Icons.Filled.Delete,
                chipColor = trashColor,
                title = stringResource(Res.string.trash),
                subtitle = "$trashItemCountLabel · $trashRuleLabel",
                sizeText = Formatters.bytes(state.trashBytes),
                actions = {
                    OutlinedButton(
                        onClick = onOpenTrash,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            text = stringResource(Res.string.cleanup_trash_open),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onEmptyTrash,
                        enabled = state.trashItemCount > 0,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            text = stringResource(Res.string.cleanup_trash_empty_short),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SafeCategoryRow(
    icon: ImageVector,
    chipColor: Color,
    title: String,
    subtitle: String,
    sizeText: String,
    actions: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MIN_TOUCH_TARGET),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CleanupIconChip(icon = icon, tint = chipColor)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = sizeText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ICON_TILE + 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions()
        }
    }
}

@Composable
private fun AutoCleanScheduleCard(
    enabled: Boolean,
    lastAutoCleanAt: Long,
    onToggle: (Boolean) -> Unit
) {
    val scheduleColor = ChartPalette.Green.harmonizedWithPrimary()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_MIN_HEIGHT)
                .toggleable(
                    value = enabled,
                    role = Role.Switch,
                    onValueChange = onToggle
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CleanupIconChip(icon = Icons.Filled.Schedule, tint = scheduleColor)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(Res.string.settings_auto_clean_cache),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(Res.string.settings_auto_clean_cache_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lastAutoCleanAt > 0L) {
                    Text(
                        text = stringResource(
                            Res.string.cleanup_last_auto_clean,
                            Formatters.date(lastAutoCleanAt)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LargeFilesCard(
    files: List<DriveFile>,
    selectedIds: Set<String>,
    selectedBytes: Long,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onTrashSelected: () -> Unit
) {
    val largeColor = ChartPalette.Amber.harmonizedWithPrimary()
    val totalBytes = remember(files) { files.sumOf { it.sizeBytes } }
    val countLabel = pluralStringResource(Res.plurals.file_count, files.size, files.size)
    val visibleFiles = if (showAll) files else files.take(PREVIEW_LIMIT)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanupIconChip(icon = Icons.Filled.SdStorage, tint = largeColor)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.cleanup_large_files_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$countLabel · ${Formatters.bytes(totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (files.isEmpty()) {
                Text(
                    text = stringResource(Res.string.cleanup_large_files_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = stringResource(Res.string.cleanup_large_files_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visibleFiles.forEach { file ->
                        SelectableFileRow(
                            file = file,
                            checked = file.id in selectedIds,
                            detail = "${Formatters.bytes(file.sizeBytes)} · ${Formatters.date(file.modifiedAt)}",
                            onToggle = { onToggleSelect(file.id) }
                        )
                    }
                }

                if (files.size > PREVIEW_LIMIT) {
                    TextButton(
                        onClick = onToggleShowAll,
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            if (showAll) {
                                stringResource(Res.string.cleanup_show_less)
                            } else {
                                stringResource(Res.string.cleanup_show_all, files.size)
                            }
                        )
                    }
                }

                if (selectedIds.isNotEmpty()) {
                    SelectionTrashBar(
                        selectedCount = selectedIds.size,
                        selectedBytes = selectedBytes,
                        onClear = onClearSelection,
                        onMoveToTrash = onTrashSelected
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DuplicatesCard(
    groups: List<DuplicateGroup>,
    selectedIds: Set<String>,
    selectedBytes: Long,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onTrashSelected: () -> Unit
) {
    val duplicateColor = ChartPalette.Brown.harmonizedWithPrimary()
    val totalFiles = remember(groups) { groups.sumOf { it.files.size } }
    val groupCountLabel = pluralStringResource(Res.plurals.cleanup_group_count, groups.size, groups.size)
    val fileCountLabel = pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles)
    val visibleGroups = if (showAll) groups else groups.take(PREVIEW_LIMIT)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanupIconChip(icon = Icons.Filled.ContentCopy, tint = duplicateColor)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.cleanup_duplicates_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$groupCountLabel · $fileCountLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (groups.isEmpty()) {
                Text(
                    text = stringResource(Res.string.cleanup_duplicates_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = stringResource(Res.string.cleanup_duplicates_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                visibleGroups.forEachIndexed { index, group ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    DuplicateGroupBlock(
                        group = group,
                        selectedIds = selectedIds,
                        onToggleSelect = onToggleSelect
                    )
                }

                if (groups.size > PREVIEW_LIMIT) {
                    TextButton(
                        onClick = onToggleShowAll,
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
                    ) {
                        Text(
                            if (showAll) {
                                stringResource(Res.string.cleanup_show_less)
                            } else {
                                stringResource(Res.string.cleanup_show_all, groups.size)
                            }
                        )
                    }
                }

                if (selectedIds.isNotEmpty()) {
                    SelectionTrashBar(
                        selectedCount = selectedIds.size,
                        selectedBytes = selectedBytes,
                        onClear = onClearSelection,
                        onMoveToTrash = onTrashSelected
                    )
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupBlock(
    group: DuplicateGroup,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit
) {
    val copyCountLabel = pluralStringResource(
        Res.plurals.cleanup_copy_count,
        group.files.size,
        group.files.size
    )
    val matchReason = stringResource(
        if (group.matchedByHash) {
            Res.string.cleanup_duplicates_match_hash
        } else {
            Res.string.cleanup_duplicates_match_meta
        }
    )
    val allSelectedInGroup = group.files.isNotEmpty() && group.files.all { it.id in selectedIds }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = group.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$copyCountLabel · ${Formatters.bytes(group.fileSizeBytes)} · $matchReason",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        group.files.forEach { file ->
            val locationLabel = when {
                file.hasLocalCopy && file.hasRemoteCopy ->
                    stringResource(Res.string.cleanup_copy_device_and_cloud)

                file.hasRemoteCopy ->
                    stringResource(Res.string.cleanup_copy_cloud_only)

                else ->
                    stringResource(Res.string.cleanup_copy_device_only)
            }

            SelectableFileRow(
                file = file,
                checked = file.id in selectedIds,
                detail = "${Formatters.dateTime(file.addedAt)} · $locationLabel",
                onToggle = { onToggleSelect(file.id) }
            )
        }

        if (allSelectedInGroup) {
            Text(
                text = stringResource(Res.string.cleanup_duplicates_all_selected_warning),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SelectableFileRow(
    file: DriveFile,
    checked: Boolean,
    detail: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (checked) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                } else {
                    Color.Transparent
                }
            )
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(8.dp))
        FileThumbnail(
            file = file,
            contentDescription = null,
            modifier = Modifier
                .size(THUMB_SIZE)
                .clip(MaterialTheme.shapes.extraSmall)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectionTrashBar(
    selectedCount: Int,
    selectedBytes: Long,
    onClear: () -> Unit,
    onMoveToTrash: () -> Unit
) {
    val countLabel = pluralStringResource(Res.plurals.file_count, selectedCount, selectedCount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(
                Res.string.cleanup_selected_summary,
                countLabel,
                Formatters.bytes(selectedBytes)
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onMoveToTrash,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
            ) {
                Text(
                    text = stringResource(Res.string.cleanup_move_to_trash),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onClear,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)
            ) {
                Text(
                    text = stringResource(Res.string.cleanup_clear_selection),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val CARD_PADDING = 20.dp
private val MIN_TOUCH_TARGET = 48.dp
private val ROW_MIN_HEIGHT = 56.dp
private val ICON_TILE = 44.dp
private val ICON_SIZE = 22.dp
private val THUMB_SIZE = 40.dp

private const val TILE_ALPHA = 0.16f
private const val PREVIEW_LIMIT = 5
