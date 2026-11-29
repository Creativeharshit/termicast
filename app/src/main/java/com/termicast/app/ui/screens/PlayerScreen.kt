package com.termicast.app.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.termicast.app.AppGraph
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.formatDuration
import com.termicast.app.player.PlayerUiState
import com.termicast.app.player.ScreenshotUtil
import com.termicast.app.ui.components.EmptyState
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.MediaThumb
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.VideoSurface
import com.termicast.app.ui.findMainActivity
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    favorites: Set<String>,
    bookmarkMs: Long?,
    isImmersive: Boolean,
    onImmersiveChange: (Boolean) -> Unit,
    onOpenFiles: () -> Unit,
    onToggleFavorite: (TermiMedia) -> Unit,
    onBookmark: (TermiMedia, Long) -> Unit,
    onRemoveBookmark: (TermiMedia) -> Unit,
    onCast: (TermiMedia) -> Unit,
    onShare: (TermiMedia) -> Unit,
    onDelete: (TermiMedia) -> Unit,
    onNavigateCast: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findMainActivity() }
    val queue by AppGraph.queue.queue.collectAsState()
    val serverState by AppGraph.castServer.state.collectAsState()
    var showTools by remember { mutableStateOf(false) }
    var toolsTab by remember { mutableStateOf(PlayerToolTab.VIDEO) }
    var showEnhancer by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val media = state.current
    val surfaceResizeMode = when (state.aspectRatio) {
        "Fill" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        "Stretch" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            AppGraph.player.loadSubtitle(uri)
            onSnackbar("Subtitle track loaded")
        }
    }

    LaunchedEffect(state.isPlaying, controlsVisible, showTools) {
        if (controlsVisible && state.isPlaying && !showTools) {
            delay(3800)
            controlsVisible = false
        }
    }
    LaunchedEffect(isImmersive) {
        controlsVisible = true
    }
    LaunchedEffect(media?.uri) {
        if (media == null) {
            showEnhancer = false
            showTools = false
        }
    }
    BackHandler(enabled = showEnhancer) {
        showEnhancer = false
    }

    fun setFullscreen(value: Boolean) {
        controlsVisible = true
        onImmersiveChange(value)
        activity?.setLandscape(value)
    }

    fun takeScreenshot() {
        val surface = playerViewRef?.videoSurfaceView
        if (surface == null) {
            onSnackbar("Video surface not ready")
            return
        }
        ScreenshotUtil.capture(context, surface) { result ->
            result.onSuccess { uri ->
                onSnackbar("Screenshot saved: $uri")
            }.onFailure { error ->
                onSnackbar("Screenshot failed: ${error.message ?: "unknown error"}")
            }
        }
    }

    fun enterPip() {
        if (activity == null || !context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            onSnackbar("Picture-in-Picture is not available on this device")
            return
        }
        runCatching { activity.enterPip() }
            .onFailure { onSnackbar("Could not enter PiP: ${it.message}") }
    }

    fun openTools(tab: PlayerToolTab) {
        toolsTab = tab
        showTools = true
        controlsVisible = true
    }

    if (showEnhancer && media != null) {
        VisualEnhancerScreen(
            state = state,
            onBack = { showEnhancer = false },
            onSnackbar = onSnackbar,
            modifier = modifier
        )
    } else if (media == null) {
        EmptyState(
            icon = Icons.Rounded.PlayCircle,
            title = "No media loaded",
            message = "Files tab se real video ya audio select kijiye. Player demo content nahi dikhata.",
            actionLabel = "Open files",
            onAction = onOpenFiles,
            modifier = modifier.fillMaxSize()
        )
    } else if (isImmersive) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            VideoSurface(
                modifier = Modifier.fillMaxSize(),
                mirror = state.mirror,
                resizeMode = surfaceResizeMode,
                keepScreenOn = state.isPlaying,
                onReady = { playerViewRef = it }
            )
            PlayerOverlay(
                state = state,
                media = media,
                controlsVisible = controlsVisible,
                immersive = true,
                dragPosition = dragPosition,
                onToggleControls = { controlsVisible = !controlsVisible },
                onDragPosition = { dragPosition = it },
                onSeek = { AppGraph.player.seekTo(it) },
                onSeekBy = { AppGraph.player.seekBy(it) },
                onTogglePlay = { AppGraph.player.togglePlayPause() },
                onFullscreen = { setFullscreen(false) },
                onPip = { enterPip() },
                onTools = { openTools(PlayerToolTab.PLAYBACK) },
                onCast = { onCast(media) },
                onScreenshot = { takeScreenshot() }
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            item {
                TermiScreenTitle(
                    title = "Player",
                    subtitle = "Media3 ExoPlayer // ${if (state.isPlaying) "playing" else "paused"}",
                    icon = Icons.Rounded.PlayCircle,
                    accent = TermiCyan,
                    actions = {
                        TermiIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Picture in picture",
                            onClick = { enterPip() },
                            tint = TermiCyan,
                            size = 44.dp,
                            iconSize = 20.dp
                        )
                        TermiIconButton(
                            icon = Icons.Rounded.Cast,
                            contentDescription = "Cast",
                            onClick = { onCast(media) },
                            tint = TermiGreen,
                            size = 44.dp,
                            iconSize = 20.dp
                        )
                        TermiIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Tools",
                            onClick = { openTools(PlayerToolTab.VIDEO) },
                            tint = TermiMuted,
                            size = 44.dp,
                            iconSize = 20.dp
                        )
                    }
                )
            }

            item {
                val radius = RoundedCornerShape(15.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(radius)
                        .background(Color.Black)
                        .border(1.dp, TermiCyan.copy(alpha = 0.25f), radius)
                ) {
                    VideoSurface(
                        modifier = Modifier.fillMaxSize(),
                        mirror = state.mirror,
                        resizeMode = surfaceResizeMode,
                        keepScreenOn = state.isPlaying,
                        onReady = { playerViewRef = it }
                    )
                    PlayerOverlay(
                        state = state,
                        media = media,
                        controlsVisible = controlsVisible,
                        immersive = false,
                        dragPosition = dragPosition,
                        onToggleControls = { controlsVisible = !controlsVisible },
                        onDragPosition = { dragPosition = it },
                        onSeek = { AppGraph.player.seekTo(it) },
                        onSeekBy = { AppGraph.player.seekBy(it) },
                        onTogglePlay = { AppGraph.player.togglePlayPause() },
                        onFullscreen = { setFullscreen(true) },
                        onPip = { enterPip() },
                        onTools = { openTools(PlayerToolTab.PLAYBACK) },
                        onCast = { onCast(media) },
                        onScreenshot = { takeScreenshot() }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickTool(Icons.Rounded.Speed, "SPEED", "${state.speed}x", TermiCyan) {
                        openTools(PlayerToolTab.PLAYBACK)
                    }
                    QuickTool(Icons.Rounded.GraphicEq, "EQ", "${state.volumeBoost}%", TermiPurple) {
                        openTools(PlayerToolTab.AUDIO)
                    }
                    QuickTool(
                        Icons.Rounded.Subtitles,
                        "SUBS",
                        if (state.subtitlesEnabled) "ON" else "OFF",
                        TermiCyan
                    ) {
                        openTools(PlayerToolTab.AUDIO)
                    }
                    QuickTool(Icons.Rounded.AutoAwesome, "ENHANCE", "7", TermiPurple) {
                        showTools = false
                        showEnhancer = true
                    }
                    QuickTool(
                        Icons.Rounded.Cast,
                        "CAST",
                        if (serverState is CastServerState.On) "ON" else "OFF",
                        TermiGreen
                    ) {
                        onCast(media)
                    }
                    QuickTool(Icons.Rounded.Tune, "TOOLS", "ALL", TermiMuted) {
                        openTools(PlayerToolTab.VIDEO)
                    }
                }
            }

            item {
                TermiGlassCard(accent = TermiCyan) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MediaThumb(
                            media = media,
                            modifier = Modifier.size(width = 58.dp, height = 46.dp),
                            corner = 8.dp
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = media.title,
                                color = TermiText,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${media.bucket}  •  ${media.displayDuration}  •  ${media.displaySize}",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (favorites.contains(media.uri)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (favorites.contains(media.uri)) TermiPink else TermiMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onToggleFavorite(media) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoRow(
                            label = "video",
                            value = if (state.videoWidth > 0) "${state.videoWidth}x${state.videoHeight}" else media.resolution,
                            accent = TermiCyan,
                            modifier = Modifier.weight(1f)
                        )
                        InfoRow(
                            label = "codec",
                            value = media.mimeType.substringAfter('/').uppercase(),
                            accent = TermiCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoRow(
                            label = "speed",
                            value = "${state.speed}x",
                            accent = TermiCyan,
                            modifier = Modifier.weight(1f)
                        )
                        InfoRow(
                            label = "repeat",
                            value = state.repeatMode.label,
                            accent = TermiAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TermiButton(
                            text = "Bookmark",
                            onClick = {
                                onBookmark(media, state.positionMs)
                                onSnackbar("Bookmark saved at ${formatDuration(state.positionMs)}")
                            },
                            accent = TermiAmber,
                            icon = Icons.Rounded.Bookmark,
                            modifier = Modifier.weight(1f)
                        )
                        TermiButton(
                            text = "Share",
                            onClick = { onShare(media) },
                            accent = TermiCyan,
                            icon = Icons.Rounded.Share,
                            modifier = Modifier.weight(1f)
                        )
                        TermiButton(
                            text = "Delete",
                            onClick = { deleteConfirm = true },
                            accent = TermiRed,
                            icon = Icons.Rounded.Delete,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (bookmarkMs != null) {
                        Spacer(Modifier.height(7.dp))
                        TermiGlassCard(accent = TermiAmber, contentPadding = PaddingValues(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "BOOKMARK // ${formatDuration(bookmarkMs)}",
                                    color = TermiAmber,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                TermiButton(
                                    text = "Resume",
                                    onClick = {
                                        AppGraph.player.seekTo(bookmarkMs)
                                        onSnackbar("Resumed from bookmark")
                                    },
                                    accent = TermiAmber
                                )
                                Spacer(Modifier.width(5.dp))
                                TermiButton(
                                    text = "Remove",
                                    onClick = { onRemoveBookmark(media) },
                                    accent = TermiMuted
                                )
                            }
                        }
                    }
                }
            }

            if (state.abStartMs != null || state.abEndMs != null) {
                item {
                    TermiGlassCard(accent = TermiAmber) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A-B REPEAT",
                                color = TermiAmber,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    letterSpacing = 0.7.sp
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            TermiPill(text = "LOOP ACTIVE", color = TermiGreen, filled = true)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.abStartMs?.let(::formatDuration) ?: "--:--"}  →  ${state.abEndMs?.let(::formatDuration) ?: "--:--"}",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
                        )
                        Spacer(Modifier.height(7.dp))
                        TermiButton(
                            text = "Clear A-B",
                            onClick = { AppGraph.player.clearAbRepeat() },
                            accent = TermiMuted
                        )
                    }
                }
            }

            val errorText = state.error
            if (errorText != null) {
                item {
                    TermiGlassCard(accent = TermiRed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = TermiRed, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = errorText,
                                color = TermiRed,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                modifier = Modifier.weight(1f)
                            )
                            TermiButton(
                                text = "Retry",
                                onClick = {
                                    AppGraph.player.clearError()
                                    AppGraph.player.play(media)
                                },
                                accent = TermiCyan
                            )
                            Spacer(Modifier.width(5.dp))
                            TermiButton(
                                text = "Dismiss",
                                onClick = { AppGraph.player.clearError() },
                                accent = TermiMuted
                            )
                        }
                    }
                }
            }

            item {
                SectionLabel(index = "//", title = "up next // ${queue.size} in queue", accent = TermiCyan)
            }
            val upNext = queue.filter { it.uri != media.uri }.take(4)
            if (upNext.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TermiGlassSoft)
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlaylistPlay, null, tint = TermiMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "Queue empty. Files tab se media add kijiye.",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            modifier = Modifier.weight(1f)
                        )
                        TermiButton(text = "Files", onClick = onOpenFiles)
                    }
                }
            } else {
                items(upNext.size, key = { upNext[it].uri }) { index ->
                    val item = upNext[index]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TermiGlassSoft)
                            .clickable { AppGraph.player.play(item) }
                            .padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaThumb(
                            media = item,
                            modifier = Modifier.size(width = 54.dp, height = 40.dp),
                            corner = 7.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = TermiText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.displayDuration,
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, null, tint = TermiCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showTools && media != null) {
        PlayerToolsSheet(
            state = state,
            media = media,
            favorite = favorites.contains(media.uri),
            bookmarkMs = bookmarkMs,
            initialTab = toolsTab,
            onDismiss = { showTools = false },
            onPickSubtitle = {
                subtitlePicker.launch(
                    arrayOf(
                        "application/x-subrip",
                        "text/vtt",
                        "text/plain",
                        "application/octet-stream",
                        "*/*"
                    )
                )
            },
            onOpenEnhancer = {
                showTools = false
                showEnhancer = true
            },
            onCast = { onCast(media) },
            onShare = { onShare(media) },
            onDelete = { deleteConfirm = true },
            onBookmark = { onBookmark(media, state.positionMs) },
            onToggleFavorite = { onToggleFavorite(media) },
            onRemoveBookmark = { onRemoveBookmark(media) },
            onSnackbar = onSnackbar
        )
    }

    if (deleteConfirm && media != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            containerColor = com.termicast.app.ui.theme.TermiBaseDeep,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "DELETE PLAYING FILE?",
                    color = TermiRed,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp)
                )
            },
            text = {
                Text(
                    text = "Playback stop hoga aur MediaStore se file delete hogi:\n\n${media.title}\n\nYe action undo nahi hota.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp)
                )
            },
            confirmButton = {
                TermiButton(
                    text = "Delete",
                    onClick = {
                        deleteConfirm = false
                        onDelete(media)
                    },
                    accent = TermiRed,
                    filled = true
                )
            },
            dismissButton = {
                TermiButton(text = "Cancel", onClick = { deleteConfirm = false })
            }
        )
    }
}

@Composable
private fun PlayerOverlay(
    state: PlayerUiState,
    media: TermiMedia,
    controlsVisible: Boolean,
    immersive: Boolean,
    dragPosition: Float?,
    onToggleControls: () -> Unit,
    onDragPosition: (Float?) -> Unit,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onFullscreen: () -> Unit,
    onPip: () -> Unit,
    onTools: () -> Unit,
    onCast: () -> Unit,
    onScreenshot: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onToggleControls() },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) onSeekBy(-10_000L)
                            else onSeekBy(10_000L)
                        }
                    )
                }
        )

        if (state.isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp),
                color = TermiCyan,
                strokeWidth = 2.dp
            )
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = if (immersive) 15.dp else 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = if (immersive) 11.sp else 8.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.isPlaying) "PLAYING" else "PAUSED",
                            color = TermiCyan,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                    TermiIconButton(
                        icon = Icons.Rounded.Screenshot,
                        contentDescription = "Screenshot",
                        onClick = onScreenshot,
                        tint = TermiText,
                        size = if (immersive) 44.dp else 36.dp,
                        iconSize = if (immersive) 20.dp else 18.dp
                    )
                    Spacer(Modifier.width(4.dp))
                    TermiIconButton(
                        icon = Icons.Rounded.Cast,
                        contentDescription = "Cast",
                        onClick = onCast,
                        tint = TermiGreen,
                        size = if (immersive) 44.dp else 36.dp,
                        iconSize = if (immersive) 20.dp else 18.dp
                    )
                    Spacer(Modifier.width(4.dp))
                    TermiIconButton(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = "Picture in picture",
                        onClick = onPip,
                        tint = TermiText,
                        size = if (immersive) 44.dp else 36.dp,
                        iconSize = if (immersive) 20.dp else 18.dp
                    )
                    Spacer(Modifier.width(4.dp))
                    TermiIconButton(
                        icon = if (immersive) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (immersive) "Exit fullscreen" else "Fullscreen",
                        onClick = onFullscreen,
                        tint = TermiCyan,
                        size = if (immersive) 44.dp else 36.dp,
                        iconSize = if (immersive) 20.dp else 18.dp
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (immersive) 22.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TermiIconButton(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        onClick = { onSeekBy(-10_000L) },
                        tint = TermiText,
                        size = if (immersive) 48.dp else 40.dp,
                        iconSize = if (immersive) 24.dp else 20.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(if (immersive) 66.dp else 54.dp)
                            .clip(RoundedCornerShape(50))
                            .background(TermiCyan.copy(alpha = 0.16f))
                            .border(1.dp, TermiCyan.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .clickable(onClick = onTogglePlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = TermiCyan,
                            modifier = Modifier.size(if (immersive) 34.dp else 28.dp)
                        )
                    }
                    TermiIconButton(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        onClick = { onSeekBy(10_000L) },
                        tint = TermiText,
                        size = if (immersive) 48.dp else 40.dp,
                        iconSize = if (immersive) 24.dp else 20.dp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                        .padding(horizontal = if (immersive) 18.dp else 9.dp, vertical = 6.dp)
                ) {
                    val duration = state.durationMs.coerceAtLeast(1L)
                    val current = dragPosition ?: state.positionMs.toFloat()
                    Slider(
                        value = current.coerceIn(0f, duration.toFloat()),
                        onValueChange = { onDragPosition(it) },
                        onValueChangeFinished = {
                            val target = dragPosition
                            if (target != null) onSeek(target.roundToLong())
                            onDragPosition(null)
                        },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = TermiCyan,
                            activeTrackColor = TermiCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.height(38.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatDuration(current.toLong()),
                            color = TermiText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                        Text(
                            text = " / ${formatDuration(state.durationMs)}",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${state.speed}x",
                            color = TermiCyan,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Tools",
                            tint = TermiText,
                            modifier = Modifier
                                .size(if (immersive) 20.dp else 15.dp)
                                .clickable(onClick = onTools)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TermiGlassSoft)
            .border(1.dp, accent.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = TermiText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp)
        )
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
