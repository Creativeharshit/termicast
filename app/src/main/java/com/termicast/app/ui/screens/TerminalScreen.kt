package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.terminal.ShellSession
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
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private const val TERMINAL_BANNER = """
╔╦╗╔═╗╦═╗╔╦╗╦╔═╗╔═╗╔═╗╔╦╗
 ║ ║╣ ╠╦╝║║║║║  ╠═╣╚═╗ ║
 ╩ ╚═╝╩╚═╩ ╩╩╚═╝╩ ╩╚═╝ ╩
"""

private const val TERMINAL_HELP = """
TERMINAL HELP

This is a real /system/bin/sh session running through ProcessBuilder.
M1 has no PTY and no proot. PTY + Alpine/Debian lands in M2.

Built-ins:
  help                 show this card
  clear                clear the screen
  termicast --status   app + shell status
  ai <question>        ask Termi AI (offline or cloud)
  restart              restart the shell (button)

Safe shell examples:
  pwd
  ls -la
  uname -a
  getprop ro.product.model
  df -h
  ip addr

TermiCast never auto-runs commands suggested by AI.
"""

@Composable
fun TerminalScreen(
    session: ShellSession,
    libraryCount: Int,
    queueCount: Int,
    serverUrl: String?,
    onAiCommand: suspend (String) -> String,
    onOpenFiles: () -> Unit,
    onOpenCast: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val lines by session.lines.collectAsState()
    val running by session.running.collectAsState()
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        session.start()
    }
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            delay(30)
            listState.scrollToItem(lines.lastIndex)
        }
    }

    fun statusText(): String {
        val dir = File(context.filesDir, "home").absolutePath
        return """
            TERMICAST STATUS

            shell: ${if (running) "/system/bin/sh ONLINE" else "OFFLINE"}
            pty: unavailable in M1
            cwd: $dir
            library: $libraryCount real items
            queue: $queueCount items
            cast_server: ${serverUrl ?: "off"}
            ai: offline engine + optional cloud
        """.trimIndent()
    }

    fun submit() {
        val command = input.trim()
        if (command.isEmpty()) return
        input = ""
        when {
            command == "clear" -> session.clear()
            command == "help" -> {
                session.appendCommand(command)
                session.appendSystem(TERMINAL_HELP)
            }
            command == "termicast --status" -> {
                session.appendCommand(command)
                session.appendSystem(statusText())
            }
            command == "restart" -> session.restart()
            command.startsWith("ai ") -> {
                val question = command.removePrefix("ai ").trim()
                session.appendCommand(command)
                if (question.isBlank()) {
                    session.appendError("USAGE // ai <question>")
                } else {
                    aiBusy = true
                    session.appendSystem("TERMI // thinking...")
                    scope.launch {
                        val answer = runCatching { onAiCommand(question) }
                            .getOrElse { "AI error: ${it.message ?: "unknown"}" }
                        session.appendAi(answer)
                        aiBusy = false
                    }
                }
            }
            else -> session.send(command)
        }
    }

    fun runQuick(command: String) {
        input = ""
        when (command) {
            "clear" -> session.clear()
            "help" -> {
                session.appendCommand(command)
                session.appendSystem(TERMINAL_HELP)
            }
            else -> session.send(command)
        }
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
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Restart shell",
                    onClick = { session.restart() },
                    tint = TermiGreen,
                    size = 31.dp,
                    iconSize = 15.dp
                )
            }
        )

        TermiGlassCard(accent = TermiGreen, contentPadding = PaddingValues(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = TERMINAL_BANNER.trimEnd(),
                    color = TermiGreen,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 0.2.sp
                    )
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    TermiPill(
                        text = if (running) "ONLINE" else "OFFLINE",
                        color = if (running) TermiGreen else TermiRed,
                        filled = running
                    )
                    Spacer(Modifier.height(4.dp))
                    TermiPill(text = "M1 // NO PTY", color = TermiAmber)
                }
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "NATIVE SHELL // ${if (running) "PROCESS ALIVE" else "NOT RUNNING"}",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                TermiButton(
                    text = "Files",
                    onClick = onOpenFiles,
                    accent = TermiCyan,
                    icon = Icons.Rounded.Folder
                )
                Spacer(Modifier.width(5.dp))
                TermiButton(
                    text = "Cast",
                    onClick = onOpenCast,
                    accent = TermiGreen,
                    icon = Icons.Rounded.PlayArrow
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
                "pwd",
                "ls -la",
                "uname -a",
                "df -h",
                "getprop ro.product.model",
                "ip addr",
                "help",
                "clear"
            ).forEach { command ->
                TermiChip(
                    text = command,
                    selected = false,
                    onClick = { runQuick(command) },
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
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp)
            )
            Spacer(Modifier.width(7.dp))
            TermiTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = if (aiBusy) "TERMI is thinking..." else "type a command... (ai <question>)",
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

