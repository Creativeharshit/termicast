package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.AppGraph
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.formatBytes
import com.termicast.app.ui.components.EmptyState
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.MediaThumb
import com.termicast.app.ui.components.SearchField
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.StatTile
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiProgress
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MediaFilter(val label: String) {
    ALL("ALL"),
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    FAVORITES("FAVORITES")
}

@Composable
fun FilesScreen(
    media: List<TermiMedia>,
    loading: Boolean,
    permissionGranted: Boolean,
    favorites: Set<String>,
    bookmarks: Map<String, Long>,
    gridDefault: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (TermiMedia) -> Unit,
    onQueue: (TermiMedia) -> Unit,
    onToggleFavorite: (TermiMedia) -> Unit,
    onCast: (TermiMedia) -> Unit,
    onShare: (TermiMedia) -> Unit,
    onDelete: (TermiMedia) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MediaFilter.ALL) }
    var grid by remember(gridDefault) { mutableStateOf(gridDefault) }
    var deleteTarget by remember { mutableStateOf<TermiMedia?>(null) }
    var infoTarget by remember { mutableStateOf<TermiMedia?>(null) }

    val filtered = remember(media, query, filter, favorites) {
        media.filter { item ->
            val matchesFilter = when (filter) {
                MediaFilter.ALL -> true
                MediaFilter.VIDEO -> item.isVideo
                MediaFilter.AUDIO -> item.isAudio
                MediaFilter.FAVORITES -> favorites.contains(item.uri)
            }
            val needle = query.trim().lowercase(Locale.ROOT)
            val matchesQuery = needle.isEmpty() ||
                item.title.lowercase(Locale.ROOT).contains(needle) ||
                item.bucket.lowercase(Locale.ROOT).contains(needle)
            matchesFilter && matchesQuery
        }
    }
    val stats = remember(media.size) { AppGraph.media.storageStats() }
    val usedFraction = if (stats.totalBytes > 0L) {
        stats.usedBytes.toFloat() / stats.totalBytes.toFloat()
    } else {
        0f
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (grid) 2 else 1),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            TermiScreenTitle(
                title = "Media Vault",
                subtitle = "Real MediaStore // ${media.size} items",
                icon = Icons.Rounded.Folder,
                actions = {
                    TermiIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh library",
                        onClick = onRefresh,
                        tint = TermiCyan,
                        size = 31.dp,
                        iconSize = 16.dp
                    )
                    TermiIconButton(
                        icon = if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Toggle layout",
                        onClick = { grid = !grid },
                        tint = TermiMuted,
                        size = 31.dp,
                        iconSize = 16.dp
                    )
                }
            )
        }

        if (!permissionGranted) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TermiGlassCard(accent = TermiAmber) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = TermiAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "MEDIA ACCESS REQUIRED",
                                color = TermiAmber,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    letterSpacing = 1.sp
                                )
                            )
                            Text(
                                text = "Android 13+ needs READ_MEDIA_VIDEO and READ_MEDIA_AUDIO. TermiCast scans on-device only.",
                                color = TermiMuted,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    TermiButton(
                        text = "Grant media access",
                        onClick = onRequestPermission,
                        accent = TermiAmber,
                        filled = true
                    )
                }
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TermiGlassCard(accent = TermiCyan) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "DEVICE STORAGE",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp
                                )
                            )
                            Text(
                                text = "${formatBytes(stats.usedBytes)} used / ${formatBytes(stats.totalBytes)}",
                                color = TermiText,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp)
                            )
                        }
                        TermiChip(
                            text = "REAL SCAN",
                            selected = true,
                            onClick = onRefresh,
                            accent = TermiGreen
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    TermiProgress(value = usedFraction, accent = TermiGreen)
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        StatTile(
                            label = "videos",
                            value = media.count { it.isVideo }.toString(),
                            accent = TermiCyan,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "audio",
                            value = media.count { it.isAudio }.toString(),
                            accent = TermiPurple,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "free",
                            value = formatBytes(stats.freeBytes),
                            accent = TermiGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                accent = TermiCyan
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MediaFilter.entries.forEach { option ->
                    TermiChip(
                        text = option.label,
                        selected = filter == option,
                        onClick = { filter = option },
                        accent = if (option == MediaFilter.FAVORITES) TermiPink else TermiCyan
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionLabel(
                index = "//",
                title = if (query.isBlank()) "newest first // ${filtered.size} shown" else "search // ${filtered.size} results",
                accent = TermiCyan
            )
        }

        if (loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = TermiCyan,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "SCANNING MEDIASTORE...",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }
        } else if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = if (filter == MediaFilter.FAVORITES) Icons.Rounded.FavoriteBorder else Icons.Rounded.Movie,
                    title = if (media.isEmpty()) "No media found" else "No matching media",
                    message = if (!permissionGranted) {
                        "Grant media access to scan real files from MediaStore."
                    } else if (media.isEmpty()) {
                        "MediaStore me readable video/audio nahi mila. File add karke REFRESH dabaiye."
                    } else {
                        "Search ya filter badal kar dekhiye. Demo files kabhi nahi dikhaye jate."
                    },
                    actionLabel = if (media.isEmpty()) "Refresh library" else "Clear filters",
                    onAction = {
                        if (media.isEmpty()) {
                            onRefresh()
                        } else {
                            query = ""
                            filter = MediaFilter.ALL
                        }
                    }
                )
            }
        } else {
            items(filtered, key = { it.uri }) { item ->
                MediaCard(
                    media = item,
                    grid = grid,
                    favorite = favorites.contains(item.uri),
                    bookmarked = bookmarks.containsKey(item.uri),
                    onPlay = { onPlay(item) },
                    onQueue = { onQueue(item) },
                    onFavorite = { onToggleFavorite(item) },
                    onCast = { onCast(item) },
                    onShare = { onShare(item) },
                    onInfo = { infoTarget = item },
                    onDelete = { deleteTarget = item }
                )
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = com.termicast.app.ui.theme.TermiBaseDeep,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "DELETE FILE?",
                    color = TermiText,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp)
                )
            },
            text = {
                Text(
                    text = "Ye MediaStore se real file delete karega:\n\n${target.title}\n\nYe action undo nahi hota.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp)
                )
            },
            confirmButton = {
                TermiButton(
                    text = "Delete",
                    onClick = {
                        deleteTarget = null
                        onDelete(target)
                    },
                    accent = TermiRed,
                    filled = true
                )
            },
            dismissButton = {
                TermiButton(text = "Cancel", onClick = { deleteTarget = null })
            }
        )
    }

    infoTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = com.termicast.app.ui.theme.TermiBaseDeep,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "FILE INFO",
                    color = TermiCyan,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = target.title,
                        color = TermiText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)
                    )
                    InfoRow("type", if (target.isVideo) "VIDEO" else "AUDIO", accent = TermiCyan)
                    InfoRow("mime", target.mimeType, accent = TermiCyan)
                    InfoRow("duration", target.displayDuration, accent = TermiCyan)
                    InfoRow("size", target.displaySize, accent = TermiCyan)
                    if (target.isVideo) InfoRow("resolution", target.resolution, accent = TermiCyan)
                    InfoRow("folder", target.bucket.ifBlank { "—" }, accent = TermiCyan)
                    if (target.dateAdded > 0L) {
                        val date = remember(target.dateAdded) {
                            SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US)
                                .format(Date(target.dateAdded))
                        }
                        InfoRow("added", date, accent = TermiCyan)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = target.uri,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TermiButton(text = "Close", onClick = { infoTarget = null })
            }
        )
    }
}

@Composable
private fun MediaCard(
    media: TermiMedia,
    grid: Boolean,
    favorite: Boolean,
    bookmarked: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onFavorite: () -> Unit,
    onCast: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val base = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(TermiGlassSoft, com.termicast.app.ui.theme.TermiBase.copy(alpha = 0.72f))
            )
        )
        .border(1.dp, TermiCyan.copy(alpha = 0.13f), shape)
        .combinedClickable(
            onClick = onPlay,
            onLongClick = { menu = true }
        )

    if (grid) {
        Column(modifier = base) {
            Box {
                MediaThumb(
                    media = media,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    corner = 0.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                ) {
                    TermiIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Actions",
                        onClick = { menu = true },
                        size = 24.dp,
                        iconSize = 14.dp,
                        tint = TermiText
                    )
                    MediaActionsMenu(
                        expanded = menu,
                        onDismiss = { menu = false },
                        favorite = favorite,
                        onPlay = onPlay,
                        onQueue = onQueue,
                        onFavorite = onFavorite,
                        onCast = onCast,
                        onShare = onShare,
                        onInfo = onInfo,
                        onDelete = onDelete
                    )
                }
            }
            Column(Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(
                    text = media.title,
                    color = TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (media.isVideo) media.resolution else media.bucket,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (bookmarked) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = "Bookmarked",
                            tint = TermiAmber,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Icon(
                        imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (favorite) TermiPink else TermiMuted.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(13.dp)
                            .clickable { onFavorite() }
                    )
                }
            }
        }
    } else {
        Row(
            modifier = base.padding(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaThumb(
                media = media,
                modifier = Modifier.size(width = 72.dp, height = 52.dp),
                corner = 8.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (media.isVideo) Icons.Rounded.Movie else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (media.isVideo) TermiCyan else TermiPurple,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${media.displayDuration}  •  ${media.displaySize}  •  ${media.bucket}",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (bookmarked) {
                Icon(
                    Icons.Rounded.Bookmark,
                    contentDescription = "Bookmarked",
                    tint = TermiAmber,
                    modifier = Modifier.size(13.dp)
                )
            }
            Icon(
                imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (favorite) TermiPink else TermiMuted.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(15.dp)
                    .clickable { onFavorite() }
            )
            Box {
                TermiIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Actions",
                    onClick = { menu = true },
                    size = 26.dp,
                    iconSize = 14.dp,
                    tint = TermiMuted
                )
                MediaActionsMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    favorite = favorite,
                    onPlay = onPlay,
                    onQueue = onQueue,
                    onFavorite = onFavorite,
                    onCast = onCast,
                    onShare = onShare,
                    onInfo = onInfo,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun MediaActionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    favorite: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onFavorite: () -> Unit,
    onCast: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = com.termicast.app.ui.theme.TermiGlass,
        shape = RoundedCornerShape(12.dp)
    ) {
        DropdownMenuItem(
            text = { MenuText("PLAY") },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = TermiCyan) },
            onClick = {
                onDismiss()
                onPlay()
            }
        )
        DropdownMenuItem(
            text = { MenuText("ADD TO QUEUE") },
            leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null, tint = TermiCyan) },
            onClick = {
                onDismiss()
                onQueue()
            }
        )
        DropdownMenuItem(
            text = { MenuText(if (favorite) "UNFAVORITE" else "FAVORITE") },
            leadingIcon = {
                Icon(
                    if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    null,
                    tint = TermiPink
                )
            },
            onClick = {
                onDismiss()
                onFavorite()
            }
        )
        DropdownMenuItem(
            text = { MenuText("CAST OPTIONS") },
            leadingIcon = { Icon(Icons.Rounded.Cast, null, tint = TermiGreen) },
            onClick = {
                onDismiss()
                onCast()
            }
        )
        DropdownMenuItem(
            text = { MenuText("SHARE") },
            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = TermiMuted) },
            onClick = {
                onDismiss()
                onShare()
            }
        )
        DropdownMenuItem(
            text = { MenuText("INFO") },
            leadingIcon = { Icon(Icons.Rounded.Info, null, tint = TermiMuted) },
            onClick = {
                onDismiss()
                onInfo()
            }
        )
        DropdownMenuItem(
            text = { MenuText("DELETE", TermiRed) },
            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = TermiRed) },
            onClick = {
                onDismiss()
                onDelete()
            }
        )
    }
}

@Composable
private fun MenuText(text: String, color: Color = TermiText) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            letterSpacing = 0.6.sp
        )
    )
}
