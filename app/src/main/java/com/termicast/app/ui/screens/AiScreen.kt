package com.termicast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.AppGraph
import com.termicast.app.ai.AiContext
import com.termicast.app.ai.AiReply
import com.termicast.app.ai.AiSource
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.TermiSettings
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiIconButton
import com.termicast.app.ui.components.TermiLogo
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.TermiTextField
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ChatMessage(
    val id: Long,
    val user: Boolean,
    val text: String,
    val source: AiSource? = null,
    val command: String? = null
)

private const val WELCOME = "TERMI AI // OFFLINE ENGINE\n\nNamaste. Main Termi hoon — aapka native cast, media aur shell copilot.\n\nMedia library, queue, player tools, DLNA/QR casting aur terminal commands — sab yahin se. Media upload never. Cloud AI opt-in hai.\n\nTry: \"library batao\", \"cast kaise karu\", \"recommend kuch\", \"player tools\"."

@Composable
fun AiScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by AppGraph.settings.settings.collectAsState(initial = TermiSettings())
    val media by AppGraph.media.all.collectAsState()
    val queue by AppGraph.queue.queue.collectAsState()
    val playerState by AppGraph.player.state.collectAsState()
    val serverState by AppGraph.castServer.state.collectAsState()
    val devices by AppGraph.dlna.devices.collectAsState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val messages = remember { mutableStateListOf(ChatMessage(1L, false, WELCOME, AiSource.OFFLINE)) }
    var nextId by remember { mutableLongStateOf(2L) }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val serverUrl = (serverState as? CastServerState.On)?.let { "http://${it.ip}:${it.port}/" }
    val aiContext = remember(media, queue.size, playerState.current?.title, serverUrl, devices.size) {
        AiContext.from(
            media = media,
            queueCount = queue.size,
            currentTitle = playerState.current?.title,
            serverUrl = serverUrl,
            dlnaCount = devices.size
        )
    }
    val cloudReady = settings.aiCloudEnabled && settings.aiApiKey.isNotBlank()
    val engineLabel = if (cloudReady) "CLOUD + OFFLINE FALLBACK" else "OFFLINE ENGINE"

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) {
            delay(30)
            listState.scrollToItem(messages.lastIndex)
        }
    }

    fun send(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || loading) return
        input = ""
        messages += ChatMessage(nextId++, true, clean)
        loading = true
        scope.launch {
            val reply: AiReply = runCatching {
                AppGraph.ai.reply(clean, aiContext, settings)
            }.getOrElse {
                AiReply(
                    "AI ERROR // ${it.message ?: "unknown"}\n\nOffline engine use karne ke liye CONFIG > AI ENGINE check kijiye.",
                    AiSource.OFFLINE
                )
            }
            messages += ChatMessage(
                id = nextId++,
                user = false,
                text = reply.text,
                source = reply.source,
                command = reply.command
            )
            loading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TermiScreenTitle(
            title = "Termi AI",
            subtitle = engineLabel,
            icon = Icons.Rounded.SmartToy,
            accent = TermiPurple,
            onBack = onBack,
            actions = {
                TermiIconButton(
                    icon = Icons.Rounded.ClearAll,
                    contentDescription = "Clear chat",
                    onClick = {
                        messages.clear()
                        messages += ChatMessage(nextId++, false, WELCOME, AiSource.OFFLINE)
                    },
                    tint = TermiMuted,
                    size = 31.dp,
                    iconSize = 15.dp
                )
                TermiIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "AI settings",
                    onClick = onOpenSettings,
                    tint = TermiCyan,
                    size = 31.dp,
                    iconSize = 15.dp
                )
            }
        )

        TermiGlassCard(accent = if (cloudReady) TermiGreen else TermiPurple) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (cloudReady) Icons.Rounded.Cloud else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = if (cloudReady) TermiGreen else TermiPurple,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = engineLabel,
                        color = if (cloudReady) TermiGreen else TermiPurple,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.7.sp
                        )
                    )
                    Text(
                        text = if (cloudReady) {
                            "Text-only cloud request + offline fallback. Media never uploaded."
                        } else {
                            "Free local rule engine. No key, no network. Cloud opt-in from CONFIG."
                        },
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                    )
                }
                TermiPill(
                    text = if (cloudReady) "CLOUD" else "OFFLINE",
                    color = if (cloudReady) TermiGreen else TermiPurple,
                    filled = true
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow(
                    label = "library",
                    value = "${media.size} items",
                    accent = TermiCyan,
                    modifier = Modifier.weight(1f)
                )
                InfoRow(
                    label = "queue",
                    value = "${queue.size} items",
                    accent = TermiAmber,
                    modifier = Modifier.weight(1f)
                )
                InfoRow(
                    label = "renderers",
                    value = devices.size.toString(),
                    accent = TermiGreen,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, null, tint = TermiMuted, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "No analytics. No ads. Commands are suggestions; auto-run never.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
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
                "What can you do?",
                "Library batao",
                "Recommend kuch",
                "Cast kaise karu?",
                "Player tools",
                "Privacy?",
                "Terminal commands"
            ).forEach { prompt ->
                TermiChip(
                    text = prompt,
                    selected = false,
                    onClick = { send(prompt) },
                    accent = TermiPurple
                )
            }
        }

        SectionLabel(index = "//", title = "conversation", accent = TermiPurple)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(messages.size, key = { messages[it].id }) { index ->
                val message = messages[index]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.user) Arrangement.End else Arrangement.Start
                ) {
                    if (!message.user) {
                        Box(
                            modifier = Modifier
                                .size(25.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(TermiPurple.copy(alpha = 0.12f))
                                .border(1.dp, TermiPurple.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            TermiLogo(size = 18.dp, variant = "purple", animated = false)
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (message.user) {
                                    Brush.horizontalGradient(
                                        listOf(TermiCyan.copy(alpha = 0.16f), TermiGlassSoft)
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(TermiGlassSoft, com.termicast.app.ui.theme.TermiBase.copy(alpha = 0.7f))
                                    )
                                }
                            )
                            .border(
                                1.dp,
                                if (message.user) TermiCyan.copy(alpha = 0.25f) else TermiPurple.copy(alpha = 0.16f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (message.user) "YOU" else "TERMI",
                                color = if (message.user) TermiCyan else TermiPurple,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp
                                )
                            )
                            if (message.source != null) {
                                Spacer(Modifier.width(5.dp))
                                TermiPill(
                                    text = message.source.name,
                                    color = if (message.source == AiSource.CLOUD) TermiGreen else TermiPurple
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy message",
                                tint = TermiMuted.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .padding(end = 1.dp)
                                    .clickableIcon {
                                        clipboard.setText(AnnotatedString(message.text))
                                        onSnackbar("Copied to clipboard")
                                    }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = message.text,
                            color = TermiText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 15.sp
                            )
                        )
                        if (message.command != null) {
                            Spacer(Modifier.height(6.dp))
                            TermiGlassCard(accent = TermiGreen, contentPadding = PaddingValues(7.dp)) {
                                Text(
                                    text = "$ ${message.command}",
                                    color = TermiGreen,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                                )
                            }
                        }
                    }
                }
            }
            if (loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TermiLogo(size = 20.dp, variant = "purple", animated = true)
                        Spacer(Modifier.width(7.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = TermiPurple,
                            strokeWidth = 1.5.dp
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "TERMI // thinking...",
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                        )
                    }
                }
            }
        }

        if (settings.aiCloudEnabled && settings.aiApiKey.isBlank()) {
            TermiGlassCard(accent = TermiAmber, contentPadding = PaddingValues(8.dp)) {
                Text(
                    text = "CLOUD ENABLED BUT API KEY EMPTY // offline engine active. CONFIG > AI ENGINE me key add kijiye.",
                    color = TermiAmber,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TermiTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = "Ask Termi...",
                accent = TermiPurple,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) })
            )
            Spacer(Modifier.width(6.dp))
            TermiIconButton(
                icon = Icons.Rounded.Send,
                contentDescription = "Send",
                onClick = { send(input) },
                tint = TermiPurple,
                size = 38.dp,
                iconSize = 17.dp,
                enabled = input.isNotBlank() && !loading
            )
        }

        TermiButton(
            text = "Open AI settings",
            onClick = onOpenSettings,
            accent = TermiCyan,
            icon = Icons.Rounded.Settings,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun Modifier.clickableIcon(onClick: () -> Unit): Modifier {
    return this.clickable(onClick = onClick)
}
