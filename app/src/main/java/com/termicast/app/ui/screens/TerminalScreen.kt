package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.cast.ServerPhase
import com.termicast.app.cast.ServerSnapshot
import com.termicast.app.data.DeviceDiagnostics
import com.termicast.app.data.formatBytes
import com.termicast.app.data.formatDuration
import com.termicast.app.terminal.ShellSession
import com.termicast.app.terminal.TerminalBridge
import com.termicast.app.terminal.TerminalLineKind
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.TermiTextField
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private const val TERMINAL_BANNER = """
╔╦╗╔═╗╦═╗╔╦╗╦╔═╗╔═╗╔═╗╔╦╗
 ║ ║╣ ╠╦╝║║║║║  ╠═╣╚═╗ ║
 ╩ ╚═╝╩╚═╩ ╩╩╚═╝╩ ╩╚═╝ ╩
"""

private fun helpText(): String = """
    TERMINAL HELP // NATIVE COMMAND ENVIRONMENT

    Built-ins (real app services):
      help                         show this help
      clear                        clear the screen
      status                       app + server + player status
      sysinfo / device             real device diagnostics
      network                      real network interfaces
      diagnostics                  full diagnostic report
      server status                real server lifecycle
      server start | stop | restart
      server logs                  real server log ring
      server health                live /health probe
      files                        real MediaStore library
      files scan                   rescan MediaStore
      queue                        persistent queue
      player                       current Media3 state
      cast scan                    real SSDP scan
      cast status                  server + discovered receivers
      ai <question>                Termi AI (offline/cloud)
      ai diagnose                  deterministic fault analysis
      ai repair                    safe server auto-repair
      admin                        open local admin console

    Real shell (app sandbox, no PTY/proot/root):
      pwd, ls -la, uname -a, getprop ro.product.model, df -h, ip addr

    Unknown commands are passed to /system/bin/sh. TermiCast never auto-runs
    commands suggested by AI.
""".trimIndent()

@Composable
fun TerminalScreen(
    session: ShellSession,
    bridge: TerminalBridge,
    serverSnapshot: ServerSnapshot,
    permissionNotice: (@Composable () -> Unit)? = null,
    onOpenFiles: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val lines by session.lines.collectAsState()
    val running by session.running.collectAsState()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val terminalInteraction = remember { MutableInteractionSource() }
    var input by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }
    var historyIndex by remember { mutableIntStateOf(-1) }

    val serverColor = when (serverSnapshot.phase) {
        ServerPhase.RUNNING -> TermiGreen
        ServerPhase.FAILED -> TermiRed
        ServerPhase.STOPPED -> TermiMuted
        else -> TermiAmber
    }

    LaunchedEffect(Unit) {
        session.start()
    }
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            delay(30)
            listState.scrollToItem(lines.lastIndex)
        }
    }

    fun focusTerminal() {
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    fun statusText(): String {
        val snap = bridge.serverSnapshot()
        val player = bridge.player()
        val library = bridge.library().size
        val queue = bridge.queue().size
        val dir = File(context.filesDir, "home").absolutePath
        return """
            TERMICAST STATUS

            shell: ${if (running) "/system/bin/sh ONLINE" else "OFFLINE"}
            cwd: $dir
            library: $library real items
            queue: $queue items
            server: ${snap.phase.name} // ${snap.address()}
            health: ${snap.health?.let { if (it.ok) "OK (${it.latencyMs} ms)" else "FAILED" } ?: "not checked"}
            player: ${player.current?.title ?: "nothing"} // ${if (player.isPlaying) "PLAYING" else "PAUSED/IDLE"}
            permissions: ${DeviceDiagnostics.permissionSummary(context)}
        """.trimIndent()
    }

    fun serverStatusText(): String {
        val snap = bridge.serverSnapshot()
        return buildString {
            appendLine("SERVER // ${snap.phase.name}")
            appendLine("step: ${snap.step}")
            appendLine("address: ${snap.address()}")
            appendLine("health: ${snap.health?.let { if (it.ok) "OK (${it.latencyMs} ms)" else "FAILED (${it.latencyMs} ms)" } ?: "not checked"}")
            appendLine("uptime: ${formatDuration(snap.uptimeMs())}")
            appendLine("requests: ${snap.requests} // bytes: ${formatBytes(snap.bytesServed)}")
            appendLine("clients: ${snap.activeClients}")
            if (snap.warnings.isNotEmpty()) {
                appendLine("warnings:")
                snap.warnings.forEach { appendLine("  - $it") }
            }
            snap.failure?.let {
                appendLine("failure: ${it.code} // ${it.reason}")
                appendLine("component: ${it.component}")
                appendLine("fix:")
                it.fixSteps.forEach { step -> appendLine("  - $step") }
            }
        }.trimEnd()
    }

    fun handleBuiltIn(command: String): Boolean {
        val lower = command.lowercase(Locale.ROOT).trim()
        when {
            lower == "clear" -> {
                session.clear()
                return true
            }

            lower == "help" || lower == "?" -> {
                session.appendCommand(command)
                session.appendSystem(helpText())
                return true
            }

            lower == "status" || lower == "termicast --status" -> {
                session.appendCommand(command)
                session.appendSystem(statusText())
                return true
            }

            lower == "sysinfo" || lower == "device" -> {
                session.appendCommand(command)
                session.appendSystem(DeviceDiagnostics.fullReport(context, bridge.serverSnapshot()))
                return true
            }

            lower == "network" || lower == "network status" -> {
                session.appendCommand(command)
                session.appendSystem(DeviceDiagnostics.network(context))
                return true
            }

            lower == "diagnostics" || lower == "diag" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem(runCatching { bridge.diagnostics() }.getOrElse { "DIAGNOSTICS FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "server" || lower == "server status" -> {
                session.appendCommand(command)
                session.appendSystem(serverStatusText())
                return true
            }

            lower == "server start" -> {
                session.appendCommand(command)
                bridge.startServer()
                session.appendSystem("SERVER START REQUESTED // actual state below")
                scope.launch {
                    delay(1200)
                    session.appendSystem(serverStatusText())
                }
                return true
            }

            lower == "server stop" -> {
                session.appendCommand(command)
                bridge.stopServer()
                session.appendSystem("SERVER STOP REQUESTED // actual state below")
                scope.launch {
                    delay(500)
                    session.appendSystem(serverStatusText())
                }
                return true
            }

            lower == "server restart" -> {
                session.appendCommand(command)
                bridge.restartServer()
                session.appendSystem("SERVER RESTART REQUESTED // actual state below")
                scope.launch {
                    delay(1900)
                    session.appendSystem(serverStatusText())
                }
                return true
            }

            lower == "server logs" || lower == "logs" -> {
                session.appendCommand(command)
                val logs = bridge.serverLogs().takeLast(30)
                if (logs.isEmpty()) {
                    session.appendSystem("SERVER LOGS // empty")
                } else {
                    session.appendSystem(logs.joinToString("\n") { it.line() })
                }
                return true
            }

            lower == "server health" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem(runCatching { bridge.healthCheck() }.getOrElse { "HEALTH CHECK FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "files" || lower == "files list" -> {
                session.appendCommand(command)
                val items = bridge.library()
                if (items.isEmpty()) {
                    session.appendSystem("FILES // no real MediaStore items. Grant media permission and run: files scan")
                } else {
                    val body = items.take(20).joinToString("\n") { item ->
                        "  ${item.title} // ${item.displayDuration} // ${item.resolution} // ${item.displaySize}"
                    }
                    session.appendSystem("FILES // ${items.size} real items\n$body")
                }
                return true
            }

            lower == "files scan" || lower == "files refresh" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem("FILES SCAN // reading MediaStore...")
                    session.appendSystem(runCatching { bridge.refreshLibrary() }.getOrElse { "SCAN FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "queue" || lower == "queue list" -> {
                session.appendCommand(command)
                val items = bridge.queue()
                if (items.isEmpty()) {
                    session.appendSystem("QUEUE // empty")
                } else {
                    val body = items.take(20).mapIndexed { index, item ->
                        "  ${index + 1}. ${item.title} // ${item.displayDuration}"
                    }.joinToString("\n")
                    session.appendSystem("QUEUE // ${items.size} items\n$body")
                }
                return true
            }

            lower == "player" || lower == "player status" -> {
                session.appendCommand(command)
                val state = bridge.player()
                session.appendSystem(
                    buildString {
                        appendLine("PLAYER // Media3 ExoPlayer")
                        appendLine("media: ${state.current?.title ?: "nothing"}")
                        appendLine("state: ${if (state.isPlaying) "PLAYING" else "PAUSED/IDLE"} // buffering=${state.isBuffering}")
                        appendLine("position: ${formatDuration(state.positionMs)} / ${formatDuration(state.durationMs)}")
                        appendLine("speed: ${state.speed}x // volume: ${(state.volume * 100).toInt()}%")
                        appendLine("decoder: ${state.decoder} // aspect: ${state.aspectRatio}")
                        appendLine("tracks: ${state.audioTracks.size} audio // subtitles=${state.subtitlesEnabled}")
                        state.error?.let { appendLine("error: $it") }
                    }.trimEnd()
                )
                return true
            }

            lower == "cast scan" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem("CAST SCAN // real SSDP M-SEARCH...")
                    session.appendSystem(runCatching { bridge.scanCast() }.getOrElse { "CAST SCAN FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "cast status" -> {
                session.appendCommand(command)
                session.appendSystem(bridge.castStatus())
                return true
            }

            lower == "ai diagnose" || lower == "diagnose" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem("TERMI DIAGNOSTICS // deterministic engine...")
                    session.appendAi(runCatching { bridge.aiDiagnose() }.getOrElse { "DIAGNOSE FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "ai repair" || lower == "repair" -> {
                session.appendCommand(command)
                scope.launch {
                    session.appendSystem("TERMI REPAIR // safe app-owned actions only...")
                    session.appendAi(runCatching { bridge.aiRepair() }.getOrElse { "REPAIR FAILED // ${it.message ?: "unknown"}" })
                }
                return true
            }

            lower == "admin" -> {
                session.appendCommand(command)
                session.appendSystem("ADMIN // opening local console")
                onOpenAdmin()
                return true
            }

            lower.startsWith("ai ") -> {
                val question = command.substring(3).trim()
                session.appendCommand(command)
                if (question.isBlank()) {
                    session.appendError("USAGE // ai <question>")
                } else if (aiBusy) {
                    session.appendError("TERMI BUSY // wait for the current answer")
                } else {
                    aiBusy = true
                    session.appendSystem("TERMI // thinking...")
                    scope.launch {
                        val answer = runCatching { bridge.askAi(question) }
                            .getOrElse { "AI error: ${it.message ?: "unknown"}" }
                        session.appendAi(answer)
                        aiBusy = false
                    }
                }
                return true
            }
        }
        return false
    }

    fun submit(raw: String = input) {
        val command = raw.trim()
        if (command.isEmpty()) return
        if (raw == input) input = ""
        if (history.lastOrNull() != command) history.add(command)
        historyIndex = history.size
        if (handleBuiltIn(command)) return
        session.send(command)
    }

    fun recallHistory(direction: Int) {
        if (history.isEmpty()) return
        historyIndex = (historyIndex + direction).coerceIn(0, history.size)
        input = if (historyIndex >= history.size) "" else history[historyIndex]
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        TermiScreenTitle(
            title = "Terminal",
            subtitle = "/system/bin/sh // ${if (running) "ONLINE" else "OFFLINE"}",
            icon = Icons.Rounded.Terminal,
            accent = TermiGreen,
            actions = {
                TermiIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy terminal",
                    onClick = {
                        val text = lines.joinToString("\n") { it.text }
                        clipboard.setText(AnnotatedString(text))
                        onSnackbar("Terminal output copied")
                    },
                    tint = TermiMuted,
                    size = 31.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Admin console",
                    onClick = onOpenAdmin,
                    tint = TermiCyan,
                    size = 31.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Restart shell",
                    onClick = { session.restart() },
                    tint = TermiGreen,
                    size = 31.dp,
                    iconSize = 15.dp
                )
            }
        )

        permissionNotice?.invoke()

        TermiGlassCard(accent = TermiGreen, contentPadding = PaddingValues(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = TERMINAL_BANNER.trimEnd(),
                    color = TermiGreen,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        letterSpacing = 0.2.sp
                    )
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    TermiPill(
                        text = serverSnapshot.phase.name,
                        color = serverColor,
                        filled = serverSnapshot.phase == ServerPhase.RUNNING
                    )
                    Spacer(Modifier.height(4.dp))
                    TermiPill(
                        text = if (running) "NATIVE SH" else "SHELL OFF",
                        color = if (running) TermiGreen else TermiRed
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "SERVER // ${serverSnapshot.step}",
                color = serverColor,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.4.sp
                ),
                maxLines = 2
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${serverSnapshot.address()} // health ${serverSnapshot.health?.let { "${it.latencyMs}ms" } ?: "—"} // clients ${serverSnapshot.activeClients}",
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.4.sp
                ),
                maxLines = 1
            )
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TermiButton(
                    text = "Files",
                    onClick = onOpenFiles,
                    accent = TermiCyan,
                    icon = Icons.Rounded.Folder
                )
                TermiButton(
                    text = "Cast",
                    onClick = onOpenCast,
                    accent = TermiGreen,
                    icon = Icons.Rounded.PlayArrow
                )
                TermiButton(
                    text = "Admin",
                    onClick = onOpenAdmin,
                    accent = TermiPurple,
                    icon = Icons.Rounded.AdminPanelSettings
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                "server status",
                "sysinfo",
                "cast status",
                "diagnostics",
                "pwd",
                "ls -la",
                "uname -a",
                "df -h",
                "help",
                "clear"
            ).forEach { command ->
                TermiChip(
                    text = command,
                    selected = false,
                    onClick = { submit(command) },
                    accent = TermiGreen
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(TermiBaseDeep, TermiBase.copy(alpha = 0.98f))
                    )
                )
                .border(1.dp, TermiGreen.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = terminalInteraction,
                    indication = null
                ) { focusTerminal() }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(lines.size, key = { lines[it].id }) { index ->
                    val line = lines[index]
                    Text(
                        text = line.text.ifBlank { " " },
                        color = when (line.kind) {
                            TerminalLineKind.COMMAND -> TermiCyan
                            TerminalLineKind.OUTPUT -> TermiText
                            TerminalLineKind.ERROR -> TermiRed
                            TerminalLineKind.SYSTEM -> TermiGreen.copy(alpha = 0.9f)
                            TerminalLineKind.AI -> TermiPurple
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            letterSpacing = 0.15.sp
                        )
                    )
                }
            }
            if (!running) {
                TermiButton(
                    text = "Restart shell",
                    onClick = { session.restart() },
                    accent = TermiGreen,
                    filled = true,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$",
                color = TermiGreen,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { focusTerminal() }
            )
            Spacer(Modifier.width(7.dp))
            TermiTextField(
                value = input,
                onValueChange = {
                    input = it
                    historyIndex = history.size
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionUp -> {
                                recallHistory(-1)
                                true
                            }

                            Key.DirectionDown -> {
                                recallHistory(1)
                                true
                            }

                            else -> false
                        }
                    },
                placeholder = if (aiBusy) "TERMI is thinking..." else "type command or shell... (help)",
                accent = TermiGreen,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submit() })
            )
            Spacer(Modifier.width(6.dp))
            TermiIconButton(
                icon = Icons.Rounded.Send,
                contentDescription = "Run command",
                onClick = { submit() },
                tint = TermiGreen,
                size = 38.dp,
                iconSize = 17.dp,
                enabled = input.isNotBlank() && !aiBusy
            )
        }
    }
}
