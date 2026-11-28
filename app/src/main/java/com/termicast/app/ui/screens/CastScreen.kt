package com.termicast.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.termicast.app.AppGraph
import com.termicast.app.cast.CastBadge
import com.termicast.app.cast.CastMethodInfo
import com.termicast.app.cast.CastServerState
import com.termicast.app.cast.DlnaDevice
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.TermiSettings
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.launch

@Composable
fun CastScreen(
    settings: TermiSettings,
    serverState: CastServerState,
    devices: List<DlnaDevice>,
    scanning: Boolean,
    currentMedia: TermiMedia?,
    library: List<TermiMedia>,
    onBack: () -> Unit,
    onToggleServer: () -> Unit,
    onSelectMedia: (TermiMedia?) -> Unit,
    onScan: () -> Unit,
    onCastDevice: suspend (DlnaDevice) -> Result<Unit>,
    onShare: (TermiMedia) -> Unit,
    onCopyUrl: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val url = (serverState as? CastServerState.On)?.let { "http://${it.ip}:${it.port}/" }
    val qr = remember(url) { url?.let { generateQr(it) } }
    var mediaMenu by remember { mutableStateOf(false) }
    var activeDevice by remember { mutableStateOf<DlnaDevice?>(null) }
    var castingLocation by remember { mutableStateOf<String?>(null) }
    val serverOn = serverState is CastServerState.On

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            TermiScreenTitle(
                title = "Cast Deck",
                subtitle = "Browser QR // real DLNA // Bluetooth",
                icon = Icons.Rounded.Cast,
                accent = TermiGreen,
                onBack = onBack,
                actions = {
                    TermiIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Scan DLNA",
                        onClick = onScan,
                        tint = TermiCyan,
                        size = 31.dp,
                        iconSize = 16.dp,
                        enabled = !scanning
                    )
                }
            )
        }

        item {
            TermiGlassCard(accent = TermiGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.QrCode2, null, tint = TermiGreen, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "LOCAL CAST SERVER",
                            color = TermiText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.9.sp
                            )
                        )
                        Text(
                            text = when (serverState) {
                                is CastServerState.On -> "ONLINE // port ${serverState.port}"
                                is CastServerState.Starting -> "STARTING..."
                                is CastServerState.Error -> "ERROR // ${serverState.message}"
                                CastServerState.Off -> "OFFLINE // port ${settings.serverPort}"
                            },
                            color = when (serverState) {
                                is CastServerState.On -> TermiGreen
                                is CastServerState.Starting -> TermiAmber
                                is CastServerState.Error -> TermiRed
                                CastServerState.Off -> TermiMuted
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp)
                        )
                    }
                    TermiPill(
                        text = if (serverOn) "ON" else "OFF",
                        color = if (serverOn) TermiGreen else TermiMuted,
                        filled = serverOn
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(172.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qr != null) {
                            Image(
                                bitmap = qr,
                                contentDescription = "Cast receiver QR code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.QrCode2,
                                    null,
                                    tint = TermiBase.copy(alpha = 0.45f),
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = "SERVER OFF",
                                    color = TermiBase.copy(alpha = 0.55f),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "BROWSER RECEIVER",
                            color = TermiGreen,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Scan QR on a phone/tablet/TV browser connected to the same Wi-Fi. The receiver streams /media from this device.",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 11.sp)
                        )
                        Spacer(Modifier.height(7.dp))
                        if (url != null) {
                            SelectionContainer {
                                Text(
                                    text = url,
                                    color = TermiCyan,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                TermiIconButton(
                                    icon = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy URL",
                                    onClick = { onCopyUrl(url) },
                                    tint = TermiCyan,
                                    size = 28.dp,
                                    iconSize = 14.dp
                                )
                                TermiIconButton(
                                    icon = Icons.Rounded.OpenInNew,
                                    contentDescription = "Open URL",
                                    onClick = { onOpenUrl(url) },
                                    tint = TermiGreen,
                                    size = 28.dp,
                                    iconSize = 14.dp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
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
                        text = "Scan DLNA",
                        onClick = onScan,
                        accent = TermiCyan,
                        icon = Icons.Rounded.Wifi,
                        enabled = !scanning,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(9.dp))
                Box {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = TermiCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "CAST MEDIA",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.sp,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Text(
                                text = currentMedia?.title ?: "No media selected",
                                color = if (currentMedia != null) TermiText else TermiMuted,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TermiButton(
                            text = "Select",
                            onClick = { mediaMenu = true },
                            accent = TermiCyan,
                            enabled = library.isNotEmpty()
                        )
                    }
                    DropdownMenu(
                        expanded = mediaMenu,
                        onDismissRequest = { mediaMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "CLEAR SELECTION",
                                    color = TermiMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp)
                                )
                            },
                            onClick = {
                                mediaMenu = false
                                onSelectMedia(null)
                            }
                        )
                        library.take(30).forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        item.title,
                                        color = TermiText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    mediaMenu = false
                                    onSelectMedia(item)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionLabel(index = "01", title = "DLNA / UPnP renderers", accent = TermiCyan)
        }

        item {
            TermiGlassCard(accent = TermiCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Devices, null, tint = TermiCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "SSDP DISCOVERY",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = "M-SEARCH multicast on 239.255.255.250:1900",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp)
                        )
                    }
                    if (scanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TermiCyan,
                            strokeWidth = 1.5.dp
                        )
                    } else {
                        TermiPill(text = "${devices.size} FOUND", color = if (devices.isEmpty()) TermiMuted else TermiGreen)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (devices.isEmpty()) {
                    Text(
                        text = if (scanning) {
                            "Scanning the LAN for MediaRenderer devices..."
                        } else {
                            "No renderers yet. TV on kijiye, same Wi-Fi par rakhiye, phir SCAN DLNA dabaiye. Devices real discovery se aate hain."
                        },
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 13.sp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        devices.forEach { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TermiGlassSoft)
                                    .padding(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Wifi, null, tint = TermiGreen, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(7.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        color = TermiText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOf(device.model, device.location)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        color = TermiMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(5.dp))
                                TermiButton(
                                    text = if (castingLocation == device.location) "..." else "Cast",
                                    onClick = {
                                        scope.launch {
                                            castingLocation = device.location
                                            val result = onCastDevice(device)
                                            result.onSuccess {
                                                activeDevice = device
                                                onSnackbar("Casting to ${device.name}")
                                            }.onFailure {
                                                onSnackbar("DLNA failed: ${it.message ?: "unknown"}")
                                            }
                                            castingLocation = null
                                        }
                                    },
                                    accent = TermiGreen,
                                    enabled = serverOn && currentMedia != null && castingLocation == null
                                )
                            }
                        }
                    }
                }
                if (activeDevice != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = TermiGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "ACTIVE // ${activeDevice?.name}",
                            color = TermiGreen,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            modifier = Modifier.weight(1f)
                        )
                        TermiButton(
                            text = "Stop",
                            onClick = {
                                val device = activeDevice
                                if (device != null) {
                                    scope.launch {
                                        AppGraph.dlnaController.stop(device)
                                        activeDevice = null
                                        onSnackbar("DLNA session stopped")
                                    }
                                }
                            },
                            accent = TermiRed
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "Requires cast server ON + selected media. The phone serves the real file over HTTP; the renderer plays it.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 11.sp)
                )
            }
        }

        item {
            SectionLabel(index = "02", title = "Bluetooth / system handoff", accent = TermiCyan)
        }

        item {
            TermiGlassCard(accent = TermiPurple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bluetooth, null, tint = TermiPurple, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "SYSTEM SHARE",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp)
                        )
                        Text(
                            text = "Bluetooth / nearby / file transfer targets",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp)
                        )
                    }
                    TermiButton(
                        text = "Share",
                        onClick = { currentMedia?.let(onShare) },
                        accent = TermiPurple,
                        enabled = currentMedia != null
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Android share sheet handles Bluetooth file handoff. A2DP audio routing is controlled by the system, not a fake in-app toggle.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 11.sp)
                )
            }
        }

        item {
            SectionLabel(index = "03", title = "protocol matrix", accent = TermiGreen)
        }

        item {
            TermiGlassCard(accent = TermiMuted) {
                InfoRow("browser qr", "READY", accent = TermiGreen)
                InfoRow("dlna / upnp", "READY", accent = TermiGreen)
                InfoRow("bluetooth", "SYSTEM", accent = TermiCyan)
                InfoRow("other adapters", "M2", accent = TermiAmber)
            }
        }

        val methods = castMethods()
        items((methods.size + 1) / 2) { rowIndex ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                methods.drop(rowIndex * 2).take(2).forEach { method ->
                    ProtocolCard(method, Modifier.weight(1f))
                }
                if (methods.drop(rowIndex * 2).size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                text = "No fake devices. Only Browser QR, DLNA and Bluetooth are real in M1. Google Cast, AirPlay, Miracast, Roku, Fire TV, Android TV, Tizen, webOS, DIAL, Kodi, VLC and WebRTC adapters are scheduled for M2.",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 11.sp)
            )
        }
    }
}

@Composable
private fun ProtocolCard(
    method: CastMethodInfo,
    modifier: Modifier = Modifier
) {
    val color = when (method.badge) {
        CastBadge.READY -> TermiGreen
        CastBadge.SYSTEM -> TermiCyan
        CastBadge.TRANSCODE -> TermiAmber
        CastBadge.AUDIO_ONLY -> TermiAmber
        CastBadge.UNSUPPORTED -> TermiRed
        CastBadge.NO_DEVICE, CastBadge.UNAVAILABLE -> TermiMuted
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(TermiGlassSoft)
            .border(1.dp, color.copy(alpha = 0.18f), RoundedCornerShape(11.dp))
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = method.name,
                color = if (method.enabled) TermiText else TermiMuted,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TermiPill(text = method.badge.label, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = method.description,
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, lineHeight = 9.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun castMethods(): List<CastMethodInfo> {
    return listOf(
        CastMethodInfo("browser", "Browser QR", "Local HTTP receiver", CastBadge.READY, true),
        CastMethodInfo("dlna", "DLNA / UPnP", "SSDP + SOAP AVTransport", CastBadge.READY, true),
        CastMethodInfo("bt", "Bluetooth", "System share handoff", CastBadge.SYSTEM, true),
        CastMethodInfo("cast", "Google Cast", "Cast SDK adapter", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("airplay", "AirPlay", "RAOP / AirPlay 2", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("miracast", "Miracast", "Wi-Fi Display handoff", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("roku", "Roku ECP", "ECP + DIAL", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("firetv", "Fire TV", "ADB / DIAL adapter", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("androidtv", "Android TV", "Remote service", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("tizen", "Samsung Tizen", "WebSocket remote", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("webos", "LG webOS", "SSAP WebSocket", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("dial", "DIAL", "Discovery + launch", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("kodi", "Kodi", "JSON-RPC", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("vlc", "VLC", "HTTP + RC", CastBadge.UNAVAILABLE, false),
        CastMethodInfo("webrtc", "WebRTC", "Mirror transport", CastBadge.UNAVAILABLE, false)
    )
}

private fun generateQr(text: String, size: Int = 512): androidx.compose.ui.graphics.ImageBitmap? {
    return runCatching {
        val matrix = MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(
                    x,
                    y,
                    if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                )
            }
        }
        bitmap.asImageBitmap()
    }.getOrNull()
}
