package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.data.RepeatMode
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.formatDuration
import com.termicast.app.ui.components.EmptyState
import com.termicast.app.ui.components.MediaThumb
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.StatTile
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText

@Composable
fun QueueScreen(
    queue: List<TermiMedia>,
    repeatMode: RepeatMode,
    currentUri: String?,
    favorites: Set<String>,
    onPlay: (TermiMedia) -> Unit,
    onRemove: (TermiMedia) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    onToggleFavorite: (TermiMedia) -> Unit,
    onRepeatChange: (RepeatMode) -> Unit,
    onOpenFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clearConfirm by remember { mutableStateOf(false) }
    val totalDuration = queue.sumOf { it.durationMs }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            TermiScreenTitle(
                title = "Play Queue",
                subtitle = "Persistent DataStore // ${queue.size} items",
                icon = Icons.Rounded.QueueMusic,
                accent = TermiCyan,
                actions = {
                    TermiIconButton(
                        icon = Icons.Rounded.PlaylistPlay,
                        contentDescription = "Play all",
                        onClick = { queue.firstOrNull()?.let(onPlay) },
                        tint = TermiCyan,
                        size = 31.dp,
                        iconSize = 16.dp,
                        enabled = queue.isNotEmpty()
                    )
                    TermiIconButton(
                        icon = Icons.Rounded.ClearAll,
                        contentDescription = "Clear queue",
                        onClick = { clearConfirm = true },
                        tint = TermiRed,
                        size = 31.dp,
                        iconSize = 16.dp,
                        enabled = queue.isNotEmpty()
                    )
                }
            )
        }

        item {
            TermiGlassCard(accent = TermiCyan) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatTile(
                        label = "items",
                        value = queue.size.toString(),
                        accent = TermiCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "duration",
                        value = formatDuration(totalDuration),
                        accent = TermiGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "mode",
                        value = repeatMode.label,
                        accent = TermiAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RepeatMode.entries.forEach { mode ->
                        TermiChip(
                            text = mode.label.uppercase(),
                            selected = repeatMode == mode,
                            onClick = { onRepeatChange(mode) },
                            accent = if (mode == RepeatMode.SHUFFLE) TermiPink else TermiCyan
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TermiButton(
                        text = "Play all",
                        onClick = { queue.firstOrNull()?.let(onPlay) },
                        accent = TermiCyan,
                        icon = Icons.Rounded.PlayArrow,
                        filled = true,
                        enabled = queue.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Shuffle",
                        onClick = { queue.shuffled().firstOrNull()?.let(onPlay) },
                        accent = TermiPink,
                        icon = Icons.Rounded.Shuffle,
                        enabled = queue.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionLabel(
                index = "//",
                title = if (queue.isEmpty()) "queue empty" else "up next // real files",
                accent = TermiCyan
            )
        }

        if (queue.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.QueueMusic,
                    title = "Queue is empty",
                    message = "Files tab se real media add kijiye. Queue app restart ke baad bhi persist rehti hai.",
                    actionLabel = "Browse files",
                    onAction = onOpenFiles
                )
            }
        } else {
            itemsIndexed(queue, key = { _, item -> item.uri }) { index, item ->
                QueueRow(
                    index = index,
                    media = item,
                    current = item.uri == currentUri,
                    favorite = favorites.contains(item.uri),
                    canMoveUp = index > 0,
                    canMoveDown = index < queue.lastIndex,
                    onPlay = { onPlay(item) },
                    onMoveUp = { onMove(index, index - 1) },
                    onMoveDown = { onMove(index, index + 1) },
                    onRemove = { onRemove(item) },
                    onFavorite = { onToggleFavorite(item) }
                )
            }
        }
    }

    if (clearConfirm) {
        AlertDialog(
            onDismissRequest = { clearConfirm = false },
            containerColor = com.termicast.app.ui.theme.TermiBaseDeep,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "CLEAR QUEUE?",
                    color = TermiRed,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp)
                )
            },
            text = {
                Text(
                    text = "Queue ke ${queue.size} items remove honge. Library files delete nahi hongi.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp)
                )
            },
            confirmButton = {
                TermiButton(
                    text = "Clear",
                    onClick = {
                        clearConfirm = false
                        onClear()
                    },
                    accent = TermiRed,
                    filled = true
                )
            },
            dismissButton = {
                TermiButton(text = "Cancel", onClick = { clearConfirm = false })
            }
        )
    }
}

@Composable
private fun QueueRow(
    index: Int,
    media: TermiMedia,
    current: Boolean,
    favorite: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onFavorite: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (current) {
                    Brush.horizontalGradient(
                        listOf(TermiCyan.copy(alpha = 0.14f), TermiGlassSoft)
                    )
                } else {
                    Brush.horizontalGradient(listOf(TermiGlassSoft, TermiBase.copy(alpha = 0.7f)))
                }
            )
            .border(
                1.dp,
                if (current) TermiCyan.copy(alpha = 0.45f) else TermiMuted.copy(alpha = 0.12f),
                shape
            )
            .clickable(onClick = onPlay)
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = (index + 1).toString().padStart(2, '0'),
            color = if (current) TermiCyan else TermiMuted.copy(alpha = 0.65f),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            modifier = Modifier.width(21.dp)
        )
        MediaThumb(
            media = media,
            modifier = Modifier.size(width = 62.dp, height = 46.dp),
            corner = 7.dp
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (current) {
                    TermiPill(text = "NOW", color = TermiCyan, filled = true)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = media.title,
                    color = if (current) TermiCyan else TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${media.displayDuration}  •  ${media.displaySize}",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
            )
        }
        Icon(
            imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Favorite",
            tint = if (favorite) TermiPink else TermiMuted.copy(alpha = 0.5f),
            modifier = Modifier
                .padding(horizontal = 3.dp)
                .size(14.dp)
                .clickable { onFavorite() }
        )
        Column {
            Row {
                TermiIconButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Move up",
                    onClick = onMoveUp,
                    size = 23.dp,
                    iconSize = 13.dp,
                    tint = TermiMuted,
                    enabled = canMoveUp
                )
                TermiIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Move down",
                    onClick = onMoveDown,
                    size = 23.dp,
                    iconSize = 13.dp,
                    tint = TermiMuted,
                    enabled = canMoveDown
                )
            }
            TermiIconButton(
                icon = Icons.Rounded.RemoveCircleOutline,
                contentDescription = "Remove",
                onClick = onRemove,
                size = 23.dp,
                iconSize = 13.dp,
                tint = TermiRed
            )
        }
    }
}
