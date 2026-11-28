package com.termicast.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.AppGraph
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.RepeatMode
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.formatDuration
import com.termicast.app.player.PlayerUiState
import com.termicast.app.ui.components.GlowLine
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiSlider
import com.termicast.app.ui.components.TermiSwitchRow
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlin.math.roundToInt

enum class PlayerToolTab(val label: String) {
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    PLAYBACK("PLAYBACK"),
    CAST("CAST")
}

private data class ColorFilterPreset(
    val name: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val tint: Float
)

private val colorFilters = listOf(
    ColorFilterPreset("NONE", 100f, 100f, 100f, 0f),
    ColorFilterPreset("WARM", 108f, 104f, 108f, 16f),
    ColorFilterPreset("COOL", 104f, 108f, 106f, -20f),
    ColorFilterPreset("VIVID", 108f, 116f, 126f, 0f),
    ColorFilterPreset("MONO", 104f, 112f, 0f, 0f),
    ColorFilterPreset("NIGHT", 82f, 94f, 92f, 38f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerToolsSheet(
    state: PlayerUiState,
    media: TermiMedia,
    favorite: Boolean,
    bookmarkMs: Long?,
    initialTab: PlayerToolTab,
    onDismiss: () -> Unit,
    onPickSubtitle: () -> Unit,
    onOpenEnhancer: () -> Unit,
    onCast: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onBookmark: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemoveBookmark: () -> Unit,
    onSnackbar: (String) -> Unit
) {
    val serverState by AppGraph.castServer.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf(initialTab) }
    val bands = remember(state.equalizerBands) {
        List(5) { index -> state.equalizerBands.getOrElse(index) { 0 } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TermiBaseDeep,
        contentColor = TermiText,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = TermiMuted.copy(alpha = 0.5f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = TermiCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "PLAYER TOOLS",
                        color = TermiText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp
                        )
                    )
                    Text(
                        text = media.title,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TermiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close tools",
                    onClick = onDismiss,
                    size = 30.dp,
                    iconSize = 15.dp,
                    tint = TermiMuted
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PlayerToolTab.entries.forEach { option ->
                    TermiChip(
                        text = option.label,
                        selected = tab == option,
                        onClick = { tab = option },
                        accent = TermiCyan
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            GlowLine(accent = TermiCyan.copy(alpha = 0.35f))
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                when (tab) {
                    PlayerToolTab.VIDEO -> {
                        item { SectionLabel("01", "video effects", TermiCyan) }
                        item {
                            TermiSlider(
                                label = "Brightness",
                                value = state.brightness,
                                valueRange = 40f..180f,
                                onValueChange = { AppGraph.player.setBrightness(it) },
                                accent = TermiCyan,
                                valueLabel = "${state.brightness.roundToInt()}%"
                            )
                        }
                        item {
                            TermiSlider(
                                label = "Contrast",
                                value = state.contrast,
                                valueRange = 40f..180f,
                                onValueChange = { AppGraph.player.setContrast(it) },
                                accent = TermiCyan,
                                valueLabel = "${state.contrast.roundToInt()}%"
                            )
                        }
                        item {
                            TermiSlider(
                                label = "Saturation",
                                value = state.saturation,
                                valueRange = 0f..180f,
                                onValueChange = { AppGraph.player.setSaturation(it) },
                                accent = TermiCyan,
                                valueLabel = "${state.saturation.roundToInt()}%"
                            )
                        }
                        item {
                            TermiSlider(
                                label = "Night tint",
                                value = state.nightTint,
                                valueRange = -100f..100f,
                                onValueChange = { AppGraph.player.setNightTint(it) },
                                accent = TermiAmber,
                                valueLabel = "${state.nightTint.roundToInt()}"
                            )
                        }
                        item {
                            TermiButton(
                                text = "Open visual enhancer",
                                onClick = {
                                    onDismiss()
                                    onOpenEnhancer()
                                },
                                accent = TermiPurple,
                                icon = Icons.Rounded.AutoAwesome,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item { SectionLabel("02", "colour filters", TermiCyan) }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                colorFilters.forEach { filter ->
                                    TermiChip(
                                        text = filter.name,
                                        selected = kotlin.math.abs(state.brightness - filter.brightness) < 0.5f &&
                                            kotlin.math.abs(state.saturation - filter.saturation) < 0.5f &&
                                            kotlin.math.abs(state.nightTint - filter.tint) < 0.5f,
                                        onClick = {
                                            AppGraph.player.setBrightness(filter.brightness)
                                            AppGraph.player.setContrast(filter.contrast)
                                            AppGraph.player.setSaturation(filter.saturation)
                                            AppGraph.player.setNightTint(filter.tint)
                                        },
                                        accent = if (filter.name == "NIGHT") TermiAmber else TermiCyan
                                    )
                                }
                            }
                        }
                        item { SectionLabel("03", "geometry", TermiCyan) }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf(
                                    "Fit", "Fill", "Stretch", "16:9", "4:3", "18:9", "19.5:9",
                                    "20:9", "21:9", "1.85:1", "2.21:1", "2.35:1", "2.39:1"
                                ).forEach { ratio ->
                                    TermiChip(
                                        text = ratio,
                                        selected = state.aspectRatio == ratio,
                                        onClick = { AppGraph.player.setAspectRatio(ratio) },
                                        accent = TermiCyan
                                    )
                                }
                            }
                        }
                        item {
                            TermiSwitchRow(
                                label = "Mirror video",
                                description = "Horizontal flip // live graphics layer",
                                checked = state.mirror,
                                onCheckedChange = { AppGraph.player.setMirror(it) },
                                accent = TermiPurple
                            )
                        }
                        item {
                            TermiGlassCard(accent = TermiMuted) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Memory, null, tint = TermiMuted, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = "DECODER",
                                        color = TermiMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 1.sp
                                        )
                                    )
                                    Spacer(Modifier.weight(1f))
                                    TermiPill(text = "HARDWARE", color = TermiGreen)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = "MediaCodec hardware path active. Software decoder preference is scheduled for M2; no fake toggle is shown.",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                                )
                            }
                        }
                    }

                    PlayerToolTab.AUDIO -> {
                        item { SectionLabel("01", "volume", TermiCyan) }
                        item {
                            TermiSlider(
                                label = "Player volume",
                                value = state.volume,
                                valueRange = 0f..1f,
                                onValueChange = { AppGraph.player.setVolume(it) },
                                accent = TermiCyan,
                                valueLabel = "${(state.volume * 100).roundToInt()}%"
                            )
                        }
                        item {
                            TermiSlider(
                                label = "Volume boost",
                                value = state.volumeBoost.toFloat(),
                                valueRange = 100f..200f,
                                onValueChange = { AppGraph.player.setVolumeBoost(it.roundToInt()) },
                                accent = TermiAmber,
                                valueLabel = "${state.volumeBoost}%"
                            )
                        }
                        item {
                            Text(
                                text = "LoudnessEnhancer applies above 100%. Effect depends on device audio DSP.",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                            )
                        }
                        item { SectionLabel("02", "5-band equalizer", TermiCyan) }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val labels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
                                labels.forEachIndexed { index, label ->
                                    TermiSlider(
                                        label = label,
                                        value = bands[index].toFloat(),
                                        valueRange = -12f..12f,
                                        steps = 23,
                                        onValueChange = { value ->
                                            val updated = List(5) { position ->
                                                if (position == index) value.roundToInt()
                                                else bands[position]
                                            }
                                            AppGraph.player.setEqualizerBands(updated)
                                        },
                                        accent = TermiPurple,
                                        valueLabel = "${bands[index]} dB"
                                    )
                                }
                            }
                        }
                        item { SectionLabel("03", "audio tracks", TermiCyan) }
                        item {
                            if (state.audioTracks.isEmpty()) {
                                Text(
                                    text = "No alternate audio tracks detected for this file.",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    state.audioTracks.forEach { track ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.VolumeUp, null, tint = TermiCyan, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = track.label,
                                                color = TermiText,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (state.selectedAudioTrackId == track.id) {
                                                TermiPill(text = "ACTIVE", color = TermiGreen, filled = true)
                                            } else {
                                                TermiButton(
                                                    text = "Select",
                                                    onClick = { AppGraph.player.selectAudioTrack(track) },
                                                    accent = TermiCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { SectionLabel("04", "subtitles", TermiCyan) }
                        item {
                            TermiSwitchRow(
                                label = "Subtitles",
                                description = "Sidecar SRT / VTT track",
                                checked = state.subtitlesEnabled,
                                onCheckedChange = { AppGraph.player.setSubtitleEnabled(it) },
                                accent = TermiCyan
                            )
                        }
                        item {
                            TermiButton(
                                text = "Load subtitle file",
                                onClick = onPickSubtitle,
                                accent = TermiCyan,
                                icon = Icons.Rounded.Subtitles,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    PlayerToolTab.PLAYBACK -> {
                        item { SectionLabel("01", "speed", TermiCyan) }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f).forEach { speed ->
                                    TermiChip(
                                        text = "${speed}x",
                                        selected = kotlin.math.abs(state.speed - speed) < 0.01f,
                                        onClick = { AppGraph.player.setSpeed(speed) },
                                        accent = TermiCyan
                                    )
                                }
                            }
                        }
                        item { SectionLabel("02", "repeat mode", TermiCyan) }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                RepeatMode.entries.forEach { mode ->
                                    TermiChip(
                                        text = mode.label,
                                        selected = state.repeatMode == mode,
                                        onClick = { AppGraph.player.setRepeatMode(mode) },
                                        accent = if (mode == RepeatMode.SHUFFLE) TermiPink else TermiCyan
                                    )
                                }
                            }
                        }
                        item { SectionLabel("03", "A-B repeat", TermiAmber) }
                        item {
                            TermiGlassCard(accent = TermiAmber) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "A  ${state.abStartMs?.let(::formatDuration) ?: "--:--"}",
                                        color = TermiAmber,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "B  ${state.abEndMs?.let(::formatDuration) ?: "--:--"}",
                                        color = TermiAmber,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    if (state.abStartMs != null && state.abEndMs != null) {
                                        TermiPill(text = "LOOPING", color = TermiGreen, filled = true)
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TermiButton(
                                        text = "Set A",
                                        onClick = {
                                            AppGraph.player.setAbRepeat(state.positionMs, state.abEndMs)
                                        },
                                        accent = TermiAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TermiButton(
                                        text = "Set B",
                                        onClick = {
                                            val start = state.abStartMs
                                            if (start == null) {
                                                onSnackbar("Set point A first")
                                            } else {
                                                AppGraph.player.setAbRepeat(start, state.positionMs)
                                            }
                                        },
                                        accent = TermiAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TermiButton(
                                        text = "Clear",
                                        onClick = { AppGraph.player.clearAbRepeat() },
                                        accent = TermiMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        item { SectionLabel("04", "sleep timer", TermiCyan) }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf(null, 15, 30, 45, 60).forEach { minutes ->
                                    TermiChip(
                                        text = minutes?.let { "${it}m" } ?: "OFF",
                                        selected = state.sleepTimerMinutes == minutes,
                                        onClick = { AppGraph.player.setSleepTimer(minutes) },
                                        accent = TermiCyan
                                    )
                                }
                            }
                        }
                        item { SectionLabel("05", "background & actions", TermiCyan) }
                        item {
                            TermiGlassCard(accent = TermiGreen) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, null, tint = TermiGreen, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = "FOREGROUND PLAYBACK SERVICE",
                                        color = TermiGreen,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 0.7.sp
                                        )
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Notification controls + MediaSession active. Playback continues when the app is backgrounded.",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                                )
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TermiButton(
                                    text = "Bookmark",
                                    onClick = {
                                        onBookmark()
                                        onSnackbar("Bookmark saved at ${formatDuration(state.positionMs)}")
                                    },
                                    accent = TermiAmber,
                                    icon = Icons.Rounded.Bookmark,
                                    modifier = Modifier.weight(1f)
                                )
                                TermiButton(
                                    text = if (favorite) "Unfavorite" else "Favorite",
                                    onClick = onToggleFavorite,
                                    accent = TermiPink,
                                    icon = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (bookmarkMs != null) {
                            item {
                                TermiGlassCard(accent = TermiAmber) {
                                    InfoRow("bookmark", formatDuration(bookmarkMs), accent = TermiAmber)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TermiButton(
                                            text = "Resume",
                                            onClick = {
                                                AppGraph.player.seekTo(bookmarkMs)
                                                onDismiss()
                                            },
                                            accent = TermiAmber,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TermiButton(
                                            text = "Remove",
                                            onClick = onRemoveBookmark,
                                            accent = TermiMuted,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TermiButton(
                                    text = "Share",
                                    onClick = onShare,
                                    accent = TermiCyan,
                                    icon = Icons.Rounded.Share,
                                    modifier = Modifier.weight(1f)
                                )
                                TermiButton(
                                    text = "Delete file",
                                    onClick = {
                                        onDismiss()
                                        onDelete()
                                    },
                                    accent = TermiRed,
                                    icon = Icons.Rounded.Delete,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    PlayerToolTab.CAST -> {
                        item { SectionLabel("01", "browser qr", TermiGreen) }
                        item {
                            TermiGlassCard(accent = TermiGreen) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.QrCode2, null, tint = TermiGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "LOCAL CAST SERVER",
                                            color = TermiGreen,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
                                        )
                                        Text(
                                            text = when (val server = serverState) {
                                                is CastServerState.On -> "http://${server.ip}:${server.port}/"
                                                is CastServerState.Starting -> "STARTING..."
                                                is CastServerState.Error -> "ERROR: ${server.message}"
                                                CastServerState.Off -> "SERVER OFF"
                                            },
                                            color = TermiMuted,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TermiPill(
                                        text = if (serverState is CastServerState.On) "ON" else "OFF",
                                        color = if (serverState is CastServerState.On) TermiGreen else TermiMuted
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Open the Cast screen for the QR code, media picker and real DLNA renderer list.",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp)
                                )
                                Spacer(Modifier.height(8.dp))
                                TermiButton(
                                    text = "Open cast screen",
                                    onClick = {
                                        onDismiss()
                                        onCast()
                                    },
                                    accent = TermiGreen,
                                    icon = Icons.Rounded.Cast,
                                    filled = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        item { SectionLabel("02", "network", TermiGreen) }
                        item {
                            TermiGlassCard(accent = TermiCyan) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Wifi, null, tint = TermiCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = "DLNA / UPnP",
                                        color = TermiText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TermiPill(text = "REAL SSDP", color = TermiGreen)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = "SSDP M-SEARCH + SOAP AVTransport. Devices are discovered on the current LAN; no demo renderers.",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                                )
                            }
                        }
                        item {
                            TermiButton(
                                text = "Bluetooth / system share",
                                onClick = onShare,
                                accent = TermiCyan,
                                icon = Icons.Rounded.Share,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Text(
                                text = "M1 real: Browser QR, DLNA, Bluetooth handoff. Google Cast, AirPlay, Roku, Tizen, webOS, Fire TV and WebRTC are M2 adapters and stay unavailable.",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}
