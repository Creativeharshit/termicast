package com.termicast.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.BuildConfig
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.TermiSettings
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText

@Composable
fun TermiHeader(
    settings: TermiSettings,
    serverState: CastServerState,
    onRadar: () -> Unit,
    onCast: () -> Unit,
    onAi: () -> Unit,
    onMiniPlayer: () -> Unit,
    onQuickPanel: () -> Unit,
    onToggleServer: () -> Unit,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val serverLabel = when (serverState) {
        is CastServerState.On -> "${serverState.ip}:${serverState.port}"
        is CastServerState.Starting -> "SERVER STARTING"
        is CastServerState.Error -> "SERVER ERROR"
        CastServerState.Off -> "SERVER OFF"
    }
    val serverColor = when (serverState) {
        is CastServerState.On -> TermiGreen
        is CastServerState.Starting -> TermiAmber
        is CastServerState.Error -> TermiRed
        CastServerState.Off -> TermiMuted
    }
    val serverActive = serverState is CastServerState.On || serverState is CastServerState.Starting

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        TermiBase.copy(alpha = 0.94f),
                        TermiGlassSoft.copy(alpha = 0.92f)
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLogoClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermiLogo(
                    size = 30.dp * settings.logoScale.coerceIn(0.6f, 2.0f),
                    variant = settings.logoVariant,
                    animated = settings.animationsEnabled
                )
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "TERMICAST",
                            color = TermiText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 14.sp,
                                letterSpacing = 1.4.sp,
                                shadow = Shadow(TermiCyan.copy(alpha = 0.55f), Offset.Zero, 12f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(Modifier.width(5.dp))
                        TermiPill(
                            text = if (BuildConfig.DEBUG) "DEV" else "PRO",
                            color = if (BuildConfig.DEBUG) TermiAmber else TermiGreen
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(active = serverActive, color = serverColor)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = serverLabel,
                            color = serverColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "  •  v1.0.0",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermiIconButton(
                    icon = Icons.Rounded.Radar,
                    contentDescription = "Network radar",
                    onClick = onRadar,
                    tint = TermiCyan,
                    size = 29.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.Cast,
                    contentDescription = "Cast",
                    onClick = onCast,
                    tint = TermiText,
                    size = 29.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.SmartToy,
                    contentDescription = "Termi AI",
                    onClick = onAi,
                    tint = TermiCyan,
                    size = 29.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.PlayCircle,
                    contentDescription = "Mini player",
                    onClick = onMiniPlayer,
                    tint = TermiText,
                    size = 29.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Quick panel",
                    onClick = onQuickPanel,
                    tint = TermiMuted,
                    size = 29.dp,
                    iconSize = 15.dp
                )
            }
        }
        Spacer(Modifier.size(6.dp))
        GlowLine(accent = serverColor.copy(alpha = 0.55f))
    }
}
