package com.termicast.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.cast.RepairResult
import com.termicast.app.cast.ServerLogEntry
import com.termicast.app.cast.ServerPhase
import com.termicast.app.cast.ServerRequestEntry
import com.termicast.app.cast.ServerSnapshot
import com.termicast.app.data.DeviceDiagnostics
import com.termicast.app.data.TermiSettings
import com.termicast.app.data.formatBytes
import com.termicast.app.data.formatDuration
import com.termicast.app.ui.components.GlowLine
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.StatTile
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiCodeBlock
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.TermiSlider
import com.termicast.app.ui.components.TermiTextField
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    snapshot: ServerSnapshot,
    logs: List<ServerLogEntry>,
    requests: List<ServerRequestEntry>,
    settings: TermiSettings,
    onBack: () -> Unit,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRestartServer: () -> Unit,
    onAutoFix: suspend () -> RepairResult,
    onHealthCheck: suspend () -> String,
    onSetPin: suspend (String) -> Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onClearPin: suspend () -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var unlocked by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newPinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var repairResult by remember { mutableStateOf<RepairResult?>(null) }
    var healthResult by remember { mutableStateOf<String?>(null) }
    var confirmClearPin by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000)
            tick++
        }
    }

    LaunchedEffect(unlocked, settings.adminAutoLockMinutes) {
        if (unlocked) {
            delay(settings.adminAutoLockMinutes.coerceIn(1, 60) * 60_000L)
            if (unlocked) {
                unlocked = false
                pin = ""
                onSnackbar("Admin auto-locked after ${settings.adminAutoLockMinutes} min")
            }
        }
    }

    val accent = when (snapshot.phase) {
        ServerPhase.RUNNING -> TermiGreen
        ServerPhase.FAILED -> TermiRed
        ServerPhase.STOPPED -> TermiMuted
        else -> TermiAmber
    }

    fun lockNow() {
        unlocked = false
        pin = ""
        newPin = ""
        newPinConfirm = ""
        pinError = null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            TermiScreenTitle(
                title = "Admin console",
                subtitle = if (unlocked) "Authenticated // local backend" else "Locked // PIN required",
                icon = Icons.Rounded.AdminPanelSettings,
                accent = TermiCyan,
                onBack = onBack,
                actions = {
                    if (unlocked) {
                        TermiIconButton(
                            icon = Icons.Rounded.Lock,
                            contentDescription = "Lock admin",
                            onClick = { lockNow() },
                            tint = TermiAmber,
                            size = 34.dp,
                            iconSize = 16.dp
                        )
                    }
                    TermiPill(
                        text = if (unlocked) "UNLOCKED" else "LOCKED",
                        color = if (unlocked) TermiGreen else TermiAmber,
                        filled = unlocked
                    )
                }
            )
        }

        if (!unlocked) {
            item {
                TermiGlassCard(accent = TermiAmber) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = TermiAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (settings.adminPinSet) "ADMIN AUTHENTICATION" else "FIRST-RUN PIN SETUP",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                letterSpacing = 1.0.sp
                            )
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = if (settings.adminPinSet) {
                            "Ye console real server, logs, network aur repair controls expose karta hai. " +
                                "4-12 digit PIN daaliye. PIN salted PBKDF2 hash ke roop me local DataStore me rehta hai."
                        } else {
                            "Koi default password nahi hai. Pehli baar 4-12 digit PIN set kijiye. " +
                                "Ye PIN local DataStore me salted PBKDF2 hash ke roop me store hota hai, plaintext me nahi."
                        },
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                    )
                    Spacer(Modifier.height(9.dp))
                    TermiTextField(
                        value = pin,
                        onValueChange = {
                            pin = it.filter { ch -> ch.isDigit() }.take(12)
                            pinError = null
                        },
                        label = if (settings.adminPinSet) "Admin PIN" else "New PIN (4-12 digits)",
                        placeholder = "••••",
                        accent = TermiAmber,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (!settings.adminPinSet) {
                        Spacer(Modifier.height(6.dp))
                        TermiTextField(
                            value = confirmPin,
                            onValueChange = {
                                confirmPin = it.filter { ch -> ch.isDigit() }.take(12)
                                pinError = null
                            },
                            label = "Confirm PIN",
                            placeholder = "••••",
                            accent = TermiAmber,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )
                    }
                    pinError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = it,
                            color = TermiRed,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    TermiButton(
                        text = when {
                            busy -> "Working..."
                            settings.adminPinSet -> "Unlock console"
                            else -> "Set PIN and unlock"
                        },
                        onClick = {
                            if (busy) return@TermiButton
                            busy = true
                            pinError = null
                            scope.launch {
                                if (pin.length !in 4..12) {
                                    pinError = "PIN 4-12 digits ka hona chahiye."
                                } else if (!settings.adminPinSet) {
                                    if (pin != confirmPin) {
                                        pinError = "PIN aur confirm PIN match nahi kar rahe."
                                    } else if (onSetPin(pin)) {
                                        unlocked = true
                                        pin = ""
                                        confirmPin = ""
                                        onSnackbar("Admin PIN set. Console unlocked.")
                                    } else {
                                        pinError = "PIN set nahi ho paya. Dobara try kijiye."
                                    }
                                } else if (onVerifyPin(pin)) {
                                    unlocked = true
                                    pin = ""
                                    onSnackbar("Admin unlocked")
                                } else {
                                    pinError = "Galat PIN. Console locked rahega."
                                }
                                busy = false
                            }
                        },
                        accent = TermiGreen,
                        icon = Icons.Rounded.LockOpen,
                        filled = true,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Terminal se 'admin' command bhi yahi console kholta hai. Auto-lock default ${settings.adminAutoLockMinutes} min.",
                        color = TermiMuted.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                    )
                }
            }
            return@LazyColumn
        }

        item {
            TermiGlassCard(accent = accent) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TermiPill(text = snapshot.phase.name, color = accent, filled = snapshot.phase == ServerPhase.RUNNING)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = snapshot.address(),
                        color = TermiText,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (snapshot.health?.ok == true) "HEALTH OK" else "HEALTH ${snapshot.health?.let { "FAILED" } ?: "—"}",
                        color = if (snapshot.health?.ok == true) TermiGreen else TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = snapshot.step,
                    color = accent,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatTile("uptime", formatDuration(snapshot.uptimeMs()), accent = accent, modifier = Modifier.weight(1f))
                    StatTile("requests", snapshot.requests.toString(), accent = TermiCyan, modifier = Modifier.weight(1f))
                    StatTile("clients", snapshot.activeClients.toString(), accent = TermiGreen, modifier = Modifier.weight(1f))
                    StatTile("bytes", formatBytes(snapshot.bytesServed), accent = TermiPurple, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(7.dp))
                InfoRow("health", snapshot.health?.let { if (it.ok) "OK // ${it.latencyMs} ms" else "FAILED // ${it.latencyMs} ms" } ?: "not checked", accent = accent)
                InfoRow("media", snapshot.mediaTitle ?: "none selected", accent = TermiCyan)
                InfoRow("mime", snapshot.mediaMime ?: "—", accent = TermiMuted)
                if (snapshot.warnings.isNotEmpty()) {
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = "WARNINGS",
                        color = TermiAmber,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.0.sp)
                    )
                    snapshot.warnings.forEach { warning ->
                        Text(
                            text = "• $warning",
                            color = TermiAmber,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                        )
                    }
                }
                snapshot.failure?.let { failure ->
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = "FAILURE // ${failure.code}",
                        color = TermiRed,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.0.sp)
                    )
                    Text(
                        text = failure.reason,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                    )
                }
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Start",
                        onClick = onStartServer,
                        accent = TermiGreen,
                        icon = Icons.Rounded.PlayArrow,
                        enabled = snapshot.phase == ServerPhase.STOPPED || snapshot.phase == ServerPhase.FAILED,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Stop",
                        onClick = onStopServer,
                        accent = TermiRed,
                        icon = Icons.Rounded.Stop,
                        enabled = snapshot.phase != ServerPhase.STOPPED && snapshot.phase != ServerPhase.STOPPING,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Restart",
                        onClick = onRestartServer,
                        accent = TermiAmber,
                        icon = Icons.Rounded.Refresh,
                        enabled = snapshot.phase != ServerPhase.STOPPING,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Auto fix",
                        onClick = {
                            if (!busy) {
                                busy = true
                                repairResult = null
                                scope.launch {
                                    repairResult = runCatching { onAutoFix() }
                                        .getOrElse { RepairResult(false, it.message ?: "Auto repair failed") }
                                    busy = false
                                }
                            }
                        },
                        accent = TermiGreen,
                        filled = true,
                        enabled = !busy && snapshot.failure?.autoFixable == true,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Health probe",
                        onClick = {
                            if (!busy) {
                                busy = true
                                healthResult = null
                                scope.launch {
                                    healthResult = runCatching { onHealthCheck() }
                                        .getOrElse { "HEALTH PROBE FAILED // ${it.message ?: "unknown"}" }
                                    busy = false
                                }
                            }
                        },
                        accent = TermiCyan,
                        enabled = !busy && snapshot.phase == ServerPhase.RUNNING,
                        modifier = Modifier.weight(1f)
                    )
                }
                repairResult?.let { result ->
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = (if (result.success) "FIXED // " else "NOT FIXED // ") + result.message,
                        color = if (result.success) TermiGreen else TermiRed,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                    )
                }
                healthResult?.let { result ->
                    Spacer(Modifier.height(7.dp))
                    TermiCodeBlock(text = result, accent = TermiCyan, showCopy = false)
                }
            }
        }

        item { SectionLabel(index = "01", title = "system", accent = TermiCyan) }

        item {
            TermiGlassCard(accent = TermiCyan) {
                Text(
                    text = DeviceDiagnostics.device(context).trimEnd(),
                    color = TermiText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                )
                Spacer(Modifier.height(7.dp))
                TermiCodeBlock(
                    text = DeviceDiagnostics.runtime(),
                    accent = TermiCyan,
                    showCopy = false
                )
                Spacer(Modifier.height(7.dp))
                TermiCodeBlock(
                    text = DeviceDiagnostics.storage(context),
                    accent = TermiGreen,
                    showCopy = false
                )
                Spacer(Modifier.height(7.dp))
                TermiCodeBlock(
                    text = DeviceDiagnostics.network(context),
                    accent = TermiPurple,
                    showCopy = false
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "Live values refresh every 2 s. tick=$tick // no simulated metrics",
                    color = TermiMuted.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                )
            }
        }

        item { SectionLabel(index = "02", title = "server logs", accent = TermiGreen) }

        item {
            TermiGlassCard(accent = TermiGreen) {
                if (logs.isEmpty()) {
                    Text(
                        text = "No server log entries yet. Start the server to capture real lifecycle logs.",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                    )
                } else {
                    TermiCodeBlock(
                        text = logs.takeLast(32).joinToString("\n") { it.line() },
                        accent = TermiGreen
                    )
                }
            }
        }

        item { SectionLabel(index = "03", title = "http sessions", accent = TermiPurple) }

        item {
            TermiGlassCard(accent = TermiPurple) {
                InfoRow("active sockets", snapshot.activeClients.toString(), accent = TermiPurple)
                InfoRow("total requests", snapshot.requests.toString(), accent = TermiCyan)
                InfoRow("bytes served", formatBytes(snapshot.bytesServed), accent = TermiGreen)
                Spacer(Modifier.height(7.dp))
                if (requests.isEmpty()) {
                    Text(
                        text = "No HTTP requests captured yet.",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                    )
                } else {
                    TermiCodeBlock(
                        text = requests.takeLast(24).joinToString("\n") { it.line() },
                        accent = TermiPurple
                    )
                }
            }
        }

        item { SectionLabel(index = "04", title = "security", accent = TermiAmber) }

        item {
            TermiGlassCard(accent = TermiAmber) {
                Text(
                    text = "CHANGE ADMIN PIN",
                    color = TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.8.sp)
                )
                Spacer(Modifier.height(7.dp))
                TermiTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = "New PIN",
                    placeholder = "4-12 digits",
                    accent = TermiAmber,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(6.dp))
                TermiTextField(
                    value = newPinConfirm,
                    onValueChange = { newPinConfirm = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = "Confirm new PIN",
                    placeholder = "4-12 digits",
                    accent = TermiAmber,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
                Spacer(Modifier.height(7.dp))
                TermiButton(
                    text = "Update PIN",
                    onClick = {
                        if (newPin.length !in 4..12) {
                            onSnackbar("New PIN 4-12 digits ka hona chahiye")
                        } else if (newPin != newPinConfirm) {
                            onSnackbar("New PIN aur confirm PIN match nahi kar rahe")
                        } else {
                            scope.launch {
                                if (onSetPin(newPin)) {
                                    newPin = ""
                                    newPinConfirm = ""
                                    onSnackbar("Admin PIN updated")
                                } else {
                                    onSnackbar("PIN update failed")
                                }
                            }
                        }
                    },
                    accent = TermiAmber,
                    filled = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(9.dp))
                GlowLine(accent = TermiAmber.copy(alpha = 0.35f))
                Spacer(Modifier.height(8.dp))
                TermiSlider(
                    label = "Auto-lock",
                    value = settings.adminAutoLockMinutes.toFloat(),
                    valueRange = 1f..60f,
                    onValueChange = { onSetAutoLockMinutes(it.toInt().coerceIn(1, 60)) },
                    accent = TermiAmber,
                    valueLabel = "${settings.adminAutoLockMinutes} min",
                    steps = 58
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Lock now",
                        onClick = { lockNow() },
                        accent = TermiCyan,
                        icon = Icons.Rounded.Lock,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Remove PIN",
                        onClick = { confirmClearPin = true },
                        accent = TermiRed,
                        icon = Icons.Rounded.DeleteForever,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "PIN remove karne par console dobara first-run setup par chala jayega. Koi default PIN restore nahi hota.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
            }
        }

        item {
            TermiGlassCard(accent = TermiMuted, contentPadding = PaddingValues(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = TermiMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "ADMIN // local only. No cloud sync. No default credentials.",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 13.sp)
                    )
                }
            }
        }
    }

    if (confirmClearPin) {
        AlertDialog(
            onDismissRequest = { confirmClearPin = false },
            containerColor = TermiBase,
            title = {
                Text(
                    text = "REMOVE ADMIN PIN?",
                    color = TermiRed,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.0.sp)
                )
            },
            text = {
                Text(
                    text = "Console lock ho jayega aur next time naya PIN set karna hoga. Koi default PIN nahi hai.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                )
            },
            confirmButton = {
                TermiButton(
                    text = "Remove",
                    onClick = {
                        scope.launch {
                            onClearPin()
                            confirmClearPin = false
                            lockNow()
                            onSnackbar("Admin PIN removed")
                        }
                    },
                    accent = TermiRed,
                    filled = true
                )
            },
            dismissButton = {
                TermiButton(text = "Cancel", onClick = { confirmClearPin = false })
            }
        )
    }
}
