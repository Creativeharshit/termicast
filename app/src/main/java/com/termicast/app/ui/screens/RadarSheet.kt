package com.termicast.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.cast.CastServerState
import com.termicast.app.cast.DlnaDevice
import com.termicast.app.cast.NetworkUtils
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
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
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarSheet(
    serverState: CastServerState,
    devices: List<DlnaDevice>,
    scanning: Boolean,
    libraryCount: Int,
    onDismiss: () -> Unit,
    onScan: () -> Unit,
    onOpenCast: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "radar-sweep"
    )
    val localIp = remember { NetworkUtils.localIpv4() }
    val serverColor = when (serverState) {
        is CastServerState.On -> TermiGreen
        is CastServerState.Starting -> TermiAmber
        is CastServerState.Error -> TermiRed
        CastServerState.Off -> TermiMuted
    }
    val serverUrl = (serverState as? CastServerState.On)?.let { "http://${it.ip}:${it.port}/" }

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
                Icon(Icons.Rounded.Radar, null, tint = TermiCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "NETWORK RADAR",
                        color = TermiText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp
                        )
                    )
                    Text(
                        text = "Real SSDP scan // current LAN",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                    )
                }
                TermiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close radar",
                    onClick = onDismiss,
                    size = 30.dp,
                    iconSize = 15.dp,
                    tint = TermiMuted
                )
            }
            Spacer(Modifier.height(9.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.55f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF02070F))
                    .border(1.dp, TermiCyan.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = minOf(size.width, size.height) * 0.46f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(TermiCyan.copy(alpha = 0.10f), Color.Transparent),
                            center = center,
                            radius = maxRadius
                        ),
                        radius = maxRadius,
                        center = center
                    )
                    listOf(0.32f, 0.62f, 0.94f).forEach { fraction ->
                        drawCircle(
                            color = TermiCyan.copy(alpha = 0.18f),
                            radius = maxRadius * fraction,
                            center = center,
                            style = Stroke(width = 1f)
                        )
                    }
                    drawLine(
                        color = TermiCyan.copy(alpha = 0.14f),
                        start = Offset(center.x - maxRadius, center.y),
                        end = Offset(center.x + maxRadius, center.y),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = TermiCyan.copy(alpha = 0.14f),
                        start = Offset(center.x, center.y - maxRadius),
                        end = Offset(center.x, center.y + maxRadius),
                        strokeWidth = 1f
                    )
                    val radians = Math.toRadians(sweep.toDouble())
                    val end = Offset(
                        center.x + cos(radians).toFloat() * maxRadius,
                        center.y + sin(radians).toFloat() * maxRadius
                    )
                    for (trail in 0 until 7) {
                        val trailRad = Math.toRadians((sweep - trail * 5f).toDouble())
                        drawLine(
                            color = TermiCyan.copy(alpha = 0.28f - trail * 0.035f),
                            start = center,
                            end = Offset(
                                center.x + cos(trailRad).toFloat() * maxRadius,
                                center.y + sin(trailRad).toFloat() * maxRadius
                            ),
                            strokeWidth = 1.2f
                        )
                    }
                    drawLine(
                        color = TermiCyan.copy(alpha = 0.7f),
                        start = center,
                        end = end,
                        strokeWidth = 1.6f
                    )
                    drawCircle(TermiCyan.copy(alpha = 0.35f), radius = 3f, center = center)
                    devices.take(9).forEachIndexed { index, _ ->
                        val angle = Math.toRadians((index * 43.0 + 18.0))
                        val radius = maxRadius * (0.36f + 0.11f * (index % 5))
                        val point = Offset(
                            center.x + cos(angle).toFloat() * radius,
                            center.y + sin(angle).toFloat() * radius
                        )
                        drawCircle(TermiGreen.copy(alpha = 0.2f), radius = 9f, center = point)
                        drawCircle(TermiGreen, radius = 3.4f, center = point)
                    }
                    if (scanning) {
                        drawCircle(
                            color = TermiAmber.copy(alpha = 0.22f),
                            radius = maxRadius,
                            center = center,
                            style = Stroke(width = 2f)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    TermiPill(
                        text = if (scanning) "SCANNING" else "${devices.size} RENDERERS",
                        color = if (scanning) TermiAmber else if (devices.isEmpty()) TermiMuted else TermiGreen,
                        filled = !scanning && devices.isNotEmpty()
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "SSDP // 239.255.255.250:1900",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                    Text(
                        text = "M-SEARCH MediaRenderer:1",
                        color = TermiCyan.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(16.dp),
                        color = TermiAmber,
                        strokeWidth = 1.5.dp
                    )
                }
            }

            Spacer(Modifier.height(9.dp))
            TermiGlassCard(accent = serverColor, contentPadding = PaddingValues(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = serverColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "CAST SERVER",
                        color = TermiText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.7.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TermiPill(
                        text = when (serverState) {
                            is CastServerState.On -> "ON"
                            is CastServerState.Starting -> "STARTING"
                            is CastServerState.Error -> "ERROR"
                            CastServerState.Off -> "OFF"
                        },
                        color = serverColor,
                        filled = serverState is CastServerState.On
                    )
                }
                Spacer(Modifier.height(6.dp))
                InfoRow("device ip", localIp ?: "not connected", accent = TermiCyan)
                InfoRow("receiver", serverUrl ?: "server off", accent = serverColor)
                InfoRow("library", "$libraryCount real items", accent = TermiCyan)
                InfoRow("renderers", devices.size.toString(), accent = TermiGreen)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = if (scanning) "Scanning..." else "Scan LAN",
                        onClick = onScan,
                        accent = TermiCyan,
                        enabled = !scanning,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Open cast deck",
                        onClick = {
                            onDismiss()
                            onOpenCast()
                        },
                        accent = TermiGreen,
                        icon = Icons.Rounded.Cast,
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionLabel(index = "//", title = "discovered renderers", accent = TermiGreen)
            Spacer(Modifier.height(8.dp))

            if (devices.isEmpty()) {
                TermiGlassCard(accent = TermiMuted, contentPadding = PaddingValues(11.dp)) {
                    Text(
                        text = if (scanning) {
                            "LAN par MediaRenderer devices dhoondhe ja rahe hain..."
                        } else {
                            "Abhi koi DLNA renderer nahi mila. TV same Wi-Fi par on kijiye, phir SCAN LAN dabaiye. TermiCast demo devices kabhi nahi banata."
                        },
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    devices.forEach { device ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(TermiGlassSoft)
                                .border(1.dp, TermiGreen.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = TermiGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = device.name,
                                    color = TermiText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(device.model, device.controlUrl)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TermiPill(text = "DLNA", color = TermiGreen)
                        }
                    }
                }
            }

            Spacer(Modifier.height(7.dp))
            Text(
                text = "Radar blips sirf real discovered devices ke liye draw hote hain. No mock devices, no fake signal strength.",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
            )
        }
    }
}
