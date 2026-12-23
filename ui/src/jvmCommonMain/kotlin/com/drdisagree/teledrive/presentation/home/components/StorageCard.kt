package com.drdisagree.teledrive.presentation.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.drdisagree.teledrive.domain.model.StorageSlice
import com.drdisagree.teledrive.presentation.common.Formatters
import com.drdisagree.teledrive.presentation.components.chartColor
import com.drdisagree.teledrive.presentation.components.label
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.file_count
import com.drdisagree.teledrive.resources.home_storage_empty_title
import com.drdisagree.teledrive.resources.home_storage_total_label
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StorageCard(
    slices: List<StorageSlice>,
    onOpenAllFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSlices = remember(slices) {
        slices.filter { it.totalBytes > 0L }.sortedByDescending { it.totalBytes }
    }
    val totalBytes = remember(activeSlices) { activeSlices.sumOf { it.totalBytes } }
    val totalFiles = remember(activeSlices) { activeSlices.sumOf { it.fileCount } }
    val hasData = totalBytes > 0L && activeSlices.isNotEmpty()

    val totalLabel = Formatters.bytes(totalBytes)
    val fileCountLabel = pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAllFiles)
                    .semantics(mergeDescendants = true) {}
                    .padding(CARD_PADDING),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StorageRing(
                    slices = activeSlices,
                    totalBytes = totalBytes,
                    totalLabel = totalLabel,
                    fileCountLabel = fileCountLabel
                )

                Spacer(Modifier.width(CARD_PADDING))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (hasData) {
                        val largest = activeSlices.first()
                        Text(
                            text = largest.category.label(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = Formatters.bytes(largest.totalBytes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.home_storage_empty_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(Res.string.home_storage_total_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (hasData) {
                StorageBar(
                    slices = activeSlices,
                    totalBytes = totalBytes,
                    modifier = Modifier.padding(
                        start = CARD_PADDING,
                        end = CARD_PADDING,
                        bottom = CARD_PADDING
                    )
                )
            }
        }
    }
}

@Composable
private fun StorageRing(
    slices: List<StorageSlice>,
    totalBytes: Long,
    totalLabel: String,
    fileCountLabel: String
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val sliceColors = slices.map { it.category.chartColor() }

    Box(
        modifier = Modifier.size(RING_SIZE),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = RING_STROKE.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val segmentStroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = FULL_CIRCLE_DEGREES,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            if (slices.isNotEmpty() && totalBytes > 0L) {
                if (slices.size == 1) {
                    drawArc(
                        color = sliceColors[0],
                        startAngle = RING_START_DEGREES,
                        sweepAngle = FULL_CIRCLE_DEGREES,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = segmentStroke
                    )
                } else {
                    val available = (FULL_CIRCLE_DEGREES - RING_GAP_DEGREES * slices.size)
                        .coerceAtLeast(0f)
                    val weights = slices.map {
                        (it.totalBytes.toFloat() / totalBytes).coerceAtLeast(MIN_RING_SLICE)
                    }
                    val weightSum = weights.sum()
                    var startAngle = RING_START_DEGREES + RING_GAP_DEGREES / 2f

                    slices.indices.forEach { index ->
                        val sweep = available * (weights[index] / weightSum)
                        drawArc(
                            color = sliceColors[index],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = segmentStroke
                        )
                        startAngle += sweep + RING_GAP_DEGREES
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = RING_LABEL_PADDING)
        ) {
            Text(
                text = totalLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = fileCountLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val CARD_PADDING = 20.dp
private val RING_SIZE = 124.dp
private val RING_STROKE = 14.dp
private val RING_LABEL_PADDING = 18.dp

private const val FULL_CIRCLE_DEGREES = 360f
private const val RING_START_DEGREES = -90f
private const val RING_GAP_DEGREES = 18f
private const val MIN_RING_SLICE = 0.02f
