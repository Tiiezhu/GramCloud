package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_category_photos
import com.drdisagree.teledrive.resources.files_add_files
import com.drdisagree.teledrive.resources.home_quick_folder
import com.drdisagree.teledrive.resources.trash
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickActions(
    onUpload: () -> Unit,
    onFolders: () -> Unit,
    onPhotos: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoColor = FileCategory.IMAGE.chartColor()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP)
    ) {
        QuickActionTile(
            icon = Icons.Filled.Upload,
            label = stringResource(Res.string.files_add_files),
            chipColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onUpload,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Filled.Folder,
            label = stringResource(Res.string.home_quick_folder),
            chipColor = MaterialTheme.colorScheme.primary.copy(alpha = CHIP_ALPHA),
            iconTint = MaterialTheme.colorScheme.primary,
            onClick = onFolders,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Filled.PhotoLibrary,
            label = stringResource(Res.string.common_category_photos),
            chipColor = photoColor.copy(alpha = CHIP_ALPHA),
            iconTint = photoColor,
            onClick = onPhotos,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            icon = Icons.Filled.Delete,
            label = stringResource(Res.string.trash),
            chipColor = MaterialTheme.colorScheme.errorContainer,
            iconTint = MaterialTheme.colorScheme.onErrorContainer,
            onClick = onTrash,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    chipColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(TILE_HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(CHIP_SIZE)
                .background(chipColor, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(ICON_SIZE)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val TILE_HEIGHT = 76.dp
private val TILE_GAP = 8.dp
private val CHIP_SIZE = 36.dp
private val ICON_SIZE = 22.dp

private const val CHIP_ALPHA = 0.16f
