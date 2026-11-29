package com.termicast.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.cast.RepairResult
import com.termicast.app.cast.ServerFailure
import com.termicast.app.cast.ServerPhase
import com.termicast.app.cast.ServerSnapshot
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class IntroStage {
    HELLO,
    WELCOME,
    FINISHING
}

@Composable
fun CinematicIntro(
    snapshot: ServerSnapshot,
    onStartServer: () -> Unit,
    onRetry: () -> Unit,
    onAutoFix: suspend () -> RepairResult,
    onContinueOffline: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestSnapshot by rememberUpdatedState(snapshot)
    var stage by remember { mutableStateOf(IntroStage.HELLO) }
    var welcomeTyped by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var timedOut by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }
    var repairBusy by remember { mutableStateOf(false) }
    var repairResult by remember { mutableStateOf<RepairResult?>(null) }
    var copied by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    // Hello -> Welcome -> start the real server while Welcome types.
    LaunchedEffect(Unit) {
        delay(320)
        stage = IntroStage.HELLO
        delay(1650)
        stage = IntroStage.WELCOME
        onStartServer()
        delay(1500)
        welcomeTyped = true
    }

    // The only success transition is driven by the real server snapshot.
    LaunchedEffect(latestSnapshot.phase, welcomeTyped, showError) {
        when (latestSnapshot.phase) {
            ServerPhase.RUNNING -> {
                showError = false
                if (welcomeTyped && !finished) {
                    stage = IntroStage.FINISHING
                    delay(820)
                    if (!finished) {
                        finished = true
                        onFinished()
                    }
                }
            }

            ServerPhase.FAILED -> {
                showError = true
            }

            else -> Unit
        }
    }

    // A bound-but-hung boot is reported as a real timeout instead of pretending.
    LaunchedEffect(Unit) {
        delay(40_000)
        if (!finished && latestSnapshot.phase != ServerPhase.RUNNING && latestSnapshot.phase != ServerPhase.FAILED) {
            timedOut = true
            showError = true
        }
    }

    val helloAlpha by animateFloatAsState(
        targetValue = if (stage == IntroStage.HELLO) 1f else 0f,
        animationSpec = tween(360),
        label = "hello-alpha"
    )
    val helloBlur by animateFloatAsState(
        targetValue = if (stage == IntroStage.HELLO) 0f else 16f,
        animationSpec = tween(360),
        label = "hello-blur"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TermiBaseDeep)
    ) {
        CodeEditorBackground(
            modifier = Modifier
                .fillMaxSize()
                .blur(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 15.dp else 0.dp)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TermiBaseDeep.copy(alpha = 0.48f),
                            TermiBase.copy(alpha = 0.72f),
                            TermiBaseDeep.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TermiLogo(size = 40.dp, variant = "blue", animated = true)
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        text = "TERMICAST",
                        color = TermiText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 17.sp,
                            letterSpacing = 2.4.sp,
                            shadow = Shadow(TermiCyan.copy(alpha = 0.7f), Offset.Zero, 16f)
                        )
                    )
                    Text(
                        text = "CORE SYSTEM · ENGINEERED BY HARSHIT",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 1.0.sp
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = stage == IntroStage.HELLO,
                        enter = fadeIn(tween(380)),
                        exit = fadeOut(tween(320))
                    ) {
                        Text(
                            text = "Hello",
                            color = TermiText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 62.sp,
                                lineHeight = 70.sp,
                                letterSpacing = 3.sp,
                                shadow = Shadow(TermiCyan.copy(alpha = 0.72f), Offset.Zero, 30f)
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .alpha(helloAlpha)
                                .blur(helloBlur.dp)
                        )
                    }

                    if (stage != IntroStage.HELLO) {
                        Text(
                            text = "Welcome",
                            color = TermiText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 54.sp,
                                lineHeight = 62.sp,
                                letterSpacing = 2.2.sp,
                                shadow = Shadow(TermiCyan.copy(alpha = 0.72f), Offset.Zero, 28f)
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        ServerStartupPanel(snapshot = latestSnapshot)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusDot(
                    active = latestSnapshot.phase == ServerPhase.RUNNING,
                    color = when (latestSnapshot.phase) {
                        ServerPhase.RUNNING -> TermiGreen
                        ServerPhase.FAILED -> TermiRed
                        else -> TermiAmber
                    }
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = when (latestSnapshot.phase) {
                        ServerPhase.RUNNING -> "LOCAL ENGINE READY"
                        ServerPhase.FAILED -> "LOCAL ENGINE FAILED"
                        else -> "LOCAL ENGINE STARTING"
                    },
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.0.sp
                    )
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "NATIVE // NO WEBVIEW",
                    color = TermiMuted.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp)
                )
            }
        }

        if (showError) {
            val timeoutFailure = ServerFailure(
                code = "START_TIMEOUT",
                title = "SERVER START TIMED OUT",
                reason = "The startup sequence did not reach a verified RUNNING state within 40 seconds.",
                component = "LocalCastServer / lifecycle",
                stage = latestSnapshot.step,
                diagnostic = "phase=${latestSnapshot.phase.name}\nstep=${latestSnapshot.step}\nhealth=${latestSnapshot.health?.body ?: "none"}",
                fixSteps = listOf(
                    "Tap AI AUTO FIX to restart the socket safely.",
                    "Check whether Wi-Fi/LAN is connected.",
                    "Open technical logs and copy the diagnostic report."
                ),
                autoFixable = true,
                logs = latestSnapshot.failure?.logs.orEmpty()
            )
            val failure = latestSnapshot.failure ?: timeoutFailure
            ServerErrorOverlay(
                failure = failure,
                logs = latestSnapshot.failure?.logs ?: emptyList(),
                repairBusy = repairBusy,
                repairResult = repairResult,
                showLogs = showLogs,
                showManual = showManual,
                copied = copied,
                onAutoFix = {
                    if (!repairBusy) {
                        repairBusy = true
                        repairResult = null
                        scope.launch {
                            val result = runCatching { onAutoFix() }.getOrElse {
                                RepairResult(false, it.message ?: "Auto repair failed")
                            }
                            repairResult = result
                            repairBusy = false
                        }
                    }
                },
                onRetry = {
                    repairResult = null
                    onRetry()
                },
                onToggleLogs = { showLogs = !showLogs },
                onToggleManual = { showManual = !showManual },
                onCopy = {
                    val report = buildString {
                        appendLine("TERMICAST SERVER DIAGNOSTIC")
                        appendLine("code: ${failure.code}")
                        appendLine("title: ${failure.title}")
                        appendLine("reason: ${failure.reason}")
                        appendLine("component: ${failure.component}")
                        appendLine("stage: ${failure.stage}")
                        appendLine("diagnostic: ${failure.diagnostic}")
                        appendLine("fix steps:")
                        failure.fixSteps.forEach { appendLine("  - $it") }
                        appendLine("logs:")
                        failure.logs.forEach { appendLine("  $it") }
                    }
                    clipboard.setText(AnnotatedString(report))
                    copied = true
                },
                onContinueOffline = onContinueOffline
            )
        }
    }
}

@Composable
private fun ServerStartupPanel(snapshot: ServerSnapshot) {
    val accent = when (snapshot.phase) {
        ServerPhase.RUNNING -> TermiGreen
        ServerPhase.FAILED -> TermiRed
        ServerPhase.BINDING, ServerPhase.VERIFYING -> TermiCyan
        else -> TermiAmber
    }
    TermiGlassCard(
        accent = accent,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(active = snapshot.phase == ServerPhase.RUNNING, color = accent)
            Spacer(Modifier.width(7.dp))
            Text(
                text = when (snapshot.phase) {
                    ServerPhase.RUNNING -> "SERVER ONLINE"
                    ServerPhase.FAILED -> "SERVER FAILED"
                    ServerPhase.STOPPED -> "SERVER STOPPED"
                    else -> "SERVER STARTING..."
                },
                color = accent,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp
                )
            )
            Spacer(Modifier.weight(1f))
            TermiPill(text = snapshot.phase.name, color = accent)
        }
        Spacer(Modifier.height(11.dp))
        TypewriterText(
            text = snapshot.step,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.3.sp
            ),
            color = TermiText,
            speedMs = 14,
            cursor = snapshot.phase != ServerPhase.RUNNING && snapshot.phase != ServerPhase.FAILED
        )
        Spacer(Modifier.height(10.dp))
        StartupLine(phase = snapshot.phase, accent = accent)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StartupMetric(
                label = "LAN",
                value = snapshot.ip ?: "waiting",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            StartupMetric(
                label = "PORT",
                value = snapshot.port?.toString() ?: "—",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            StartupMetric(
                label = "HEALTH",
                value = snapshot.health?.let { if (it.ok) "${it.latencyMs} ms" else "FAILED" } ?: "—",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
        if (snapshot.warnings.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            Text(
                text = "WARN // ${snapshot.warnings.first()}",
                color = TermiAmber,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                maxLines = 2
            )
        }
        if (snapshot.phase == ServerPhase.RUNNING) {
            Spacer(Modifier.height(9.dp))
            Text(
                text = "Verified socket + /health + /media. Receivers can reach ${snapshot.address()}.",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
            )
        }
    }
}

@Composable
private fun StartupMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(TermiBase.copy(alpha = 0.48f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp)
        )
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            maxLines = 1
        )
    }
}

@Composable
private fun StartupLine(phase: ServerPhase, accent: Color) {
    val transition = rememberInfiniteTransition(label = "startup-line")
    val duration = when (phase) {
        ServerPhase.BINDING -> 1100
        ServerPhase.VERIFYING -> 800
        ServerPhase.RUNNING -> 2200
        ServerPhase.FAILED -> 2600
        else -> 2600
    }
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "startup-line-progress"
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
    ) {
        drawRoundRect(
            color = accent.copy(alpha = 0.14f),
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
        )
        if (phase == ServerPhase.FAILED) {
            drawRoundRect(
                color = TermiRed.copy(alpha = 0.8f),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
            )
            return@Canvas
        }
        if (phase == ServerPhase.RUNNING) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(TermiCyan, TermiGreen, TermiCyan)),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
            )
            return@Canvas
        }
        val highlight = size.width * 0.34f
        val start = (size.width + highlight) * progress - highlight
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, accent, Color.Transparent),
                startX = start,
                endX = start + highlight
            ),
            topLeft = Offset(start, 0f),
            size = Size(highlight, size.height)
        )
    }
}

@Composable
private fun ServerErrorOverlay(
    failure: ServerFailure,
    logs: List<String>,
    repairBusy: Boolean,
    repairResult: RepairResult?,
    showLogs: Boolean,
    showManual: Boolean,
    copied: Boolean,
    onAutoFix: () -> Unit,
    onRetry: () -> Unit,
    onToggleLogs: () -> Unit,
    onToggleManual: () -> Unit,
    onCopy: () -> Unit,
    onContinueOffline: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TermiBaseDeep.copy(alpha = 0.86f))
            .padding(horizontal = 16.dp, vertical = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        TermiGlassCard(
            accent = TermiRed,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = TermiRed,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SERVER START FAILED",
                        color = TermiRed,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 15.sp,
                            letterSpacing = 1.3.sp
                        )
                    )
                    Spacer(Modifier.weight(1f))
                    TermiPill(text = failure.code, color = TermiRed)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = failure.title,
                    color = TermiText,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = failure.reason,
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp)
                )
                Spacer(Modifier.height(9.dp))
                ErrorRow("component", failure.component)
                ErrorRow("stage", failure.stage)
                ErrorRow("diagnostic", failure.diagnostic)
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "WHY",
                    color = TermiAmber,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "The engine verified the socket, health endpoint and media route before reporting success. This failure is the real startup state, not a simulated progress message.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = if (repairBusy) "Repairing..." else "AI Auto Fix",
                        onClick = onAutoFix,
                        accent = TermiGreen,
                        enabled = !repairBusy && failure.autoFixable,
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Manual Fix",
                        onClick = onToggleManual,
                        accent = TermiAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = if (showLogs) "Hide Logs" else "View Logs",
                        onClick = onToggleLogs,
                        accent = TermiCyan,
                        icon = Icons.Rounded.Terminal,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Retry",
                        onClick = onRetry,
                        accent = TermiCyan,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (repairResult != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = (if (repairResult.success) "FIXED // " else "NOT FIXED // ") + repairResult.message,
                        color = if (repairResult.success) TermiGreen else TermiRed,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                    )
                }
                if (showManual) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "MANUAL FIX",
                        color = TermiAmber,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp)
                    )
                    Spacer(Modifier.height(5.dp))
                    failure.fixSteps.forEachIndexed { index, step ->
                        Text(
                            text = "${index + 1}. $step",
                            color = TermiText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
                        )
                        Spacer(Modifier.height(3.dp))
                    }
                    Spacer(Modifier.height(5.dp))
                    TermiButton(
                        text = if (copied) "Copied" else "Copy diagnostic report",
                        onClick = onCopy,
                        accent = TermiCyan,
                        icon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (showLogs) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "TECHNICAL LOGS",
                        color = TermiCyan,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp)
                    )
                    Spacer(Modifier.height(5.dp))
                    TermiCodeBlock(
                        text = logs.takeLast(24).joinToString("\n").ifBlank { "No log entries were captured." },
                        accent = TermiCyan
                    )
                }
                Spacer(Modifier.height(12.dp))
                TermiButton(
                    text = "Continue without server",
                    onClick = onContinueOffline,
                    accent = TermiMuted,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "Casting needs the local server. Player, Files and Terminal can still run offline.",
                    color = TermiMuted.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ErrorRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label.uppercase(),
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
            modifier = Modifier.width(78.dp)
        )
        Text(
            text = value,
            color = TermiText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
            modifier = Modifier.weight(1f)
        )
    }
}
