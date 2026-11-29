package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.TermiSettings
import com.termicast.app.player.PlayerUiState
import com.termicast.app.ui.components.GlowLine
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.MediaThumb
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.StatTile
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText

private data class QuickAction(
    val icon: ImageVector,
    val label: String,
    val sub: String,
    val accent: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPanelSheet(
    settings: TermiSettings,
    serverState: CastServerState,
    playerState: PlayerUiState,
    libraryCount: Int,
    queueCount: Int,
    favoriteCount: Int,
    bookmarkCount: Int,
    dlnaCount: Int,
    scanning: Boolean,
    onDismiss: () -> Unit,
    onToggleServer: () -> Unit,
    onRadar: () -> Unit,
    onCast: () -> Unit,
    onAi: () -> Unit,
    onSettings: () -> Unit,
    onPlayer: () -> Unit,
    onEnhancer: () -> Unit,
    onScan: () -> Unit,
    onPip: () -> Unit,
    onTogglePlay: () -> Unit,
    onSnackbar: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val serverOn = serverState is CastServerState.On
    val serverUrl = (serverState as? CastServerState.On)?.let { "http://${it.ip}:${it.port}/" }
    val serverColor = when (serverState) {
        is CastServerState.On -> TermiGreen
        is CastServerState.Starting -> TermiAmber
        is CastServerState.Error -> TermiRed
        CastServerState.Off -> TermiMuted
    }
    val current: TermiMedia? = playerState.current

    fun closeThen(action: () -> Unit) {
        action()
        onDismiss()
    }

    val actions = listOf(
        QuickAction(Icons.Rounded.Radar, "RADAR", "LAN devices", TermiCyan) {
            closeThen(onRadar)
        },
        QuickAction(Icons.Rounded.Cast, "CAST DECK", "QR + DLNA", TermiGreen) {
            closeThen(onCast)
        },
        QuickAction(Icons.Rounded.SmartToy, "TERMI AI", "Copilot", TermiPurple) {
            closeThen(onAi)
        },
        QuickAction(Icons.Rounded.PlayCircle, "PLAYER", "Tools", TermiCyan) {
            closeThen(onPlayer)
        },
        QuickAction(Icons.Rounded.AutoAwesome, "ENHANCER", "7 presets", TermiPurple) {
            closeThen(onEnhancer)
        },
        QuickAction(Icons.Rounded.Settings, "CONFIG", "Settings", TermiMuted) {
            closeThen(onSettings)
        },
        QuickAction(Icons.Rounded.PictureInPictureAlt, "PIP", "Floating", TermiCyan) {
            onDismiss()
            onPip()
        },
        QuickAction(Icons.Rounded.Wifi, "SCAN", if (scanning) "Scanning..." else "$dlnaCount found", TermiGreen) {
            onDismiss()
            onScan()
        }
    )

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
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, tint = TermiCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "QUICK PANEL",
                        color = TermiText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp
                        )
                    )
                    Text(
                        text = "Real app state // native controls",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                    )
                }
                TermiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close quick panel",
                    onClick = onDismiss,
                    size = 30.dp,
                    iconSize = 15.dp,
                    tint = TermiMuted
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatTile(
                    label = "library",
                    value = libraryCount.toString(),
                    accent = TermiCyan,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "queue",
                    value = queueCount.toString(),
                    accent = TermiGreen,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "favs",
                    value = favoriteCount.toString(),
                    accent = TermiPink,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "marks",
                    value = bookmarkCount.toString(),
                    accent = TermiAmber,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(9.dp))

            TermiGlassCard(accent = serverColor, contentPadding = PaddingValues(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = serverColor, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "CAST SERVER",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Text(
                            text = serverUrl ?: "OFFLINE // port ${settings.serverPort}",
                            color = serverColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TermiPill(
                        text = if (serverOn) "ON" else "OFF",
                        color = serverColor,
                        filled = serverOn
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = if (serverOn) "Stop server" else "Start server",
                        onClick = onToggleServer,
                        accent = if (serverOn) TermiRed else TermiGreen,
                        filled = !serverOn,
                        enabled = serverState !is CastServerState.Starting,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Open deck",
                        onClick = { closeThen(onCast) },
                        accent = TermiGreen,
                        icon = Icons.Rounded.Cast,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "QR receiver + real DLNA renderers. No demo devices.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                )
            }

            if (current != null) {
                Spacer(Modifier.height(9.dp))
                TermiGlassCard(accent = TermiCyan, contentPadding = PaddingValues(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MediaThumb(
                            media = current,
                            modifier = Modifier.size(width = 52.dp, height = 39.dp),
                            corner = 7.dp,
                            showDuration = false
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = current.title,
                                color = TermiText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (playerState.isPlaying) "PLAYING" else "PAUSED",
                                color = TermiCyan,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.7.sp
                                )
                            )
                        }
                        TermiIconButton(
                            icon = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            onClick = onTogglePlay,
                            tint = TermiCyan,
                            size = 32.dp,
                            iconSize = 17.dp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionLabel(index = "//", title = "jump to", accent = TermiCyan)
            Spacer(Modifier.height(8.dp))
            actions.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { action ->
                        QuickActionCard(action, Modifier.weight(1f))
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Spacer(Modifier.height(2.dp))
            TermiGlassCard(accent = TermiMuted, contentPadding = PaddingValues(9.dp)) {
                InfoRow("server port", settings.serverPort.toString(), accent = TermiCyan)
                InfoRow("dlna renderers", dlnaCount.toString(), accent = TermiGreen)
                InfoRow("scan state", if (scanning) "SCANNING" else "IDLE", accent = if (scanning) TermiAmber else TermiMuted)
                InfoRow("engine", "M1 native", accent = TermiMuted)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "M1 real: Browser QR, DLNA/UPnP, Bluetooth handoff. Google Cast, AirPlay, Roku, Tizen, webOS, Fire TV and other adapters arrive in M2.",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
            )
            Spacer(Modifier.height(7.dp))
            GlowLine(accent = TermiCyan.copy(alpha = 0.3f))
        }
    }
}

@Composable
private fun QuickActionCard(
    action: QuickAction,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TermiGlassSoft)
            .border(1.dp, action.accent.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .clickable(onClick = action.onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = action.label,
            tint = action.accent,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = action.label,
            color = TermiText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = action.sub,
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
