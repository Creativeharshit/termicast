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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.BuildConfig
import com.termicast.app.cast.CastServerState
import com.termicast.app.data.TermiSettings
import com.termicast.app.ui.components.GlowLine
import com.termicast.app.ui.components.InfoRow
import com.termicast.app.ui.components.SectionLabel
import com.termicast.app.ui.components.StatTile
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiGlassCard
import com.termicast.app.ui.components.TermiLogo
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.TermiSlider
import com.termicast.app.ui.components.TermiSwitchRow
import com.termicast.app.ui.components.TermiTextField
import com.termicast.app.ui.components.UpdateCard
import com.termicast.app.ui.components.UpdateCheckingCard
import com.termicast.app.data.DeviceDiagnostics
import com.termicast.app.data.UpdateChecker
import com.termicast.app.data.UpdateResult
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.launch

private val logoVariants = listOf(
    "blue" to "CYAN BLUE",
    "cyan" to "CYAN GREEN",
    "purple" to "PURPLE PINK",
    "green" to "GREEN CYAN"
)

@Composable
fun SettingsScreen(
    settings: TermiSettings,
    libraryCount: Int,
    queueCount: Int,
    favoriteCount: Int,
    bookmarkCount: Int,
    serverState: CastServerState,
    onBack: () -> Unit,
    onLogoVariant: (String) -> Unit,
    onAnimations: (Boolean) -> Unit,
    onGridView: (Boolean) -> Unit,
    onFontScale: (Float) -> Unit,
    onLogoScale: (Float) -> Unit,
    onServerPort: (Int) -> Unit,
    onAiCloud: (Boolean) -> Unit,
    onAiBaseUrl: (String) -> Unit,
    onAiModel: (String) -> Unit,
    onAiApiKey: (String) -> Unit,
    onTestAi: suspend () -> String,
    onClearQueue: () -> Unit,
    onClearFavorites: () -> Unit,
    onClearBookmarks: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenAdmin: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var portText by remember(settings.serverPort) { mutableStateOf(settings.serverPort.toString()) }
    var baseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var model by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var apiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var keyVisible by remember { mutableStateOf(false) }
    var testBusy by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var clearTarget by remember { mutableStateOf<String?>(null) }
    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateDismissed by remember { mutableStateOf(false) }

    fun runUpdateCheck(force: Boolean) {
        if (checkingUpdate) return
        checkingUpdate = true
        updateDismissed = false
        scope.launch {
            val result = UpdateChecker.check(BuildConfig.VERSION_NAME, force = force)
            updateResult = result
            checkingUpdate = false
            if (result is UpdateResult.Error) onSnackbar(result.message)
        }
    }

    LaunchedEffect(Unit) {
        if (updateResult == null) runUpdateCheck(force = false)
    }

    val serverLabel = when (serverState) {
        is CastServerState.On -> "ONLINE // ${serverState.ip}:${serverState.port}"
        is CastServerState.Starting -> "STARTING..."
        is CastServerState.Error -> "ERROR // ${serverState.message}"
        CastServerState.Off -> "OFFLINE // port ${settings.serverPort}"
    }
    val serverColor = when (serverState) {
        is CastServerState.On -> TermiGreen
        is CastServerState.Starting -> TermiAmber
        is CastServerState.Error -> TermiRed
        CastServerState.Off -> TermiMuted
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            TermiScreenTitle(
                title = "Configuration",
                subtitle = "Native settings // DataStore",
                icon = Icons.Rounded.Storage,
                accent = TermiCyan,
                onBack = onBack,
                actions = {
                    TermiPill(
                        text = if (BuildConfig.DEBUG) "DEV" else "PRO",
                        color = if (BuildConfig.DEBUG) TermiAmber else TermiGreen,
                        filled = true
                    )
                }
            )
        }

        item {
            TermiGlassCard(accent = TermiCyan) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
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
                Spacer(Modifier.height(8.dp))
                InfoRow("storage", "local DataStore + MediaStore", accent = TermiCyan)
                InfoRow("cloud sync", "none", accent = TermiMuted)
                InfoRow("analytics", "none", accent = TermiMuted)
            }
        }

        item { SectionLabel(index = "01", title = "appearance", accent = TermiPurple) }

        item {
            TermiGlassCard(accent = TermiPurple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, null, tint = TermiPurple, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "LOGO PALETTE",
                        color = TermiText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp
                        )
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    logoVariants.forEach { (id, label) ->
                        TermiChip(
                            text = label,
                            selected = settings.logoVariant == id,
                            onClick = { onLogoVariant(id) },
                            accent = TermiPurple
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                TermiSwitchRow(
                    label = "Animations",
                    description = "Logo orbit + header motion. Off saves battery.",
                    checked = settings.animationsEnabled,
                    onCheckedChange = onAnimations,
                    accent = TermiPurple
                )
                Spacer(Modifier.height(6.dp))
                TermiSwitchRow(
                    label = "Grid library",
                    description = "Default layout for the Files tab.",
                    checked = settings.gridView,
                    onCheckedChange = onGridView,
                    accent = TermiCyan
                )
                Spacer(Modifier.height(9.dp))
                TermiGlassCard(accent = TermiPurple, contentPadding = PaddingValues(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TermiLogo(
                            size = 34.dp * settings.logoScale.coerceIn(0.6f, 2.0f),
                            variant = settings.logoVariant,
                            animated = settings.animationsEnabled
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "LIVE APPEARANCE PREVIEW",
                                color = TermiText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    letterSpacing = 0.7.sp
                                )
                            )
                            Text(
                                text = "Logo ${(settings.logoScale * 100).toInt()}% // Font ${(settings.fontScale * 100).toInt()}% // Cutive Mono",
                                color = TermiMuted,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
                TermiSlider(
                    label = "App logo size",
                    value = settings.logoScale,
                    valueRange = 0.6f..2.0f,
                    onValueChange = onLogoScale,
                    accent = TermiPurple,
                    valueLabel = "${(settings.logoScale * 100).toInt()}%",
                    steps = 27
                )
                Spacer(Modifier.height(4.dp))
                TermiSlider(
                    label = "Font size",
                    value = settings.fontScale,
                    valueRange = 0.9f..1.8f,
                    onValueChange = onFontScale,
                    accent = TermiCyan,
                    valueLabel = "${(settings.fontScale * 100).toInt()}%",
                    steps = 8
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TermiButton(
                        text = "A-",
                        onClick = { onFontScale((settings.fontScale - 0.1f).coerceIn(0.9f, 1.8f)) },
                        accent = TermiCyan,
                        enabled = settings.fontScale > 0.9f + 0.001f,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Reset",
                        onClick = { onFontScale(1.4f) },
                        accent = TermiCyan,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "A+",
                        onClick = { onFontScale((settings.fontScale + 0.1f).coerceIn(0.9f, 1.8f)) },
                        accent = TermiCyan,
                        enabled = settings.fontScale < 1.8f - 0.001f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                TermiButton(
                    text = "Reset appearance",
                    onClick = {
                        onFontScale(1.4f)
                        onLogoScale(1f)
                    },
                    accent = TermiMuted,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionLabel(index = "02", title = "cast server", accent = TermiGreen) }

        item {
            TermiGlassCard(accent = TermiGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = serverColor, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "LOCAL RECEIVER",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Text(
                            text = serverLabel,
                            color = serverColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                        )
                    }
                    TermiPill(
                        text = if (serverState is CastServerState.On) "ON" else "OFF",
                        color = serverColor,
                        filled = serverState is CastServerState.On
                    )
                }
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TermiTextField(
                        value = portText,
                        onValueChange = { value -> portText = value.filter { it.isDigit() }.take(5) },
                        modifier = Modifier.weight(1f),
                        label = "Port",
                        placeholder = "8765",
                        accent = TermiGreen,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(Modifier.width(7.dp))
                    TermiButton(
                        text = "Save",
                        onClick = {
                            val port = portText.toIntOrNull()
                            if (port == null || port !in 1024..65535) {
                                onSnackbar("Port 1024-65535 ke beech hona chahiye")
                            } else {
                                onServerPort(port)
                                onSnackbar("Port saved. Server restart par apply hoga.")
                            }
                        },
                        accent = TermiGreen,
                        icon = Icons.Rounded.Save
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Port change karne ke baad header ke server button se stop/start kijiye. QR receiver / aur /media serve karta hai.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
                Spacer(Modifier.height(8.dp))
                TermiButton(
                    text = "Open cast deck",
                    onClick = onOpenCast,
                    accent = TermiGreen,
                    icon = Icons.Rounded.Cast,
                    filled = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionLabel(index = "03", title = "ai engine", accent = TermiPurple) }

        item {
            TermiGlassCard(accent = TermiPurple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SmartToy, null, tint = TermiPurple, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "TERMI AI",
                            color = TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Text(
                            text = if (settings.aiCloudEnabled && settings.aiApiKey.isNotBlank()) {
                                "Cloud + offline fallback"
                            } else {
                                "Offline rule engine"
                            },
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                    }
                    TermiPill(
                        text = if (settings.aiCloudEnabled) "CLOUD" else "OFFLINE",
                        color = if (settings.aiCloudEnabled) TermiGreen else TermiPurple,
                        filled = true
                    )
                }
                Spacer(Modifier.height(9.dp))
                TermiSwitchRow(
                    label = "Cloud AI",
                    description = "OpenAI-compatible endpoint. Text prompt only. Media upload never.",
                    checked = settings.aiCloudEnabled,
                    onCheckedChange = onAiCloud,
                    accent = TermiPurple
                )
                Spacer(Modifier.height(8.dp))
                TermiTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = "Base URL",
                    placeholder = "https://api.openai.com/v1",
                    accent = TermiPurple
                )
                Spacer(Modifier.height(6.dp))
                TermiTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = "Model",
                    placeholder = "gpt-4o-mini",
                    accent = TermiPurple
                )
                Spacer(Modifier.height(6.dp))
                TermiTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = "API key",
                    placeholder = "sk-...",
                    accent = TermiPurple,
                    visualTransformation = if (keyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = if (keyVisible) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (keyVisible) "Hide key" else "Show key",
                            tint = TermiPurple,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(16.dp)
                                .clickable { keyVisible = !keyVisible }
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Save AI config",
                        onClick = {
                            onAiBaseUrl(baseUrl.trim().ifBlank { "https://api.openai.com/v1" })
                            onAiModel(model.trim().ifBlank { "gpt-4o-mini" })
                            onAiApiKey(apiKey.trim())
                            onSnackbar("AI config saved")
                        },
                        accent = TermiPurple,
                        icon = Icons.Rounded.Save,
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = if (testBusy) "Testing..." else "Test engine",
                        onClick = {
                            if (!testBusy) {
                                testBusy = true
                                testResult = null
                                scope.launch {
                                    testResult = runCatching { onTestAi() }
                                        .getOrElse { "ERROR // ${it.message ?: "unknown"}" }
                                    testBusy = false
                                }
                            }
                        },
                        accent = TermiCyan,
                        icon = Icons.Rounded.Science,
                        enabled = !testBusy,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Test saved config par chalta hai. Pehle SAVE AI CONFIG dabaiye. Key local DataStore me rehti hai.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
                testResult?.let { result ->
                    Spacer(Modifier.height(7.dp))
                    GlowLine(accent = TermiPurple.copy(alpha = 0.4f))
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = result,
                        color = TermiText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp)
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null, tint = TermiMuted, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "No media upload. No auto-run commands. No analytics.",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
            }
        }

        item { SectionLabel(index = "04", title = "data controls", accent = TermiAmber) }

        item {
            TermiGlassCard(accent = TermiAmber) {
                InfoRow("queue items", queueCount.toString(), accent = TermiAmber)
                InfoRow("favorites", favoriteCount.toString(), accent = TermiPink)
                InfoRow("bookmarks", bookmarkCount.toString(), accent = TermiAmber)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Clear queue",
                        onClick = { clearTarget = "queue" },
                        accent = TermiAmber,
                        icon = Icons.Rounded.QueueMusic,
                        enabled = queueCount > 0,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Clear favs",
                        onClick = { clearTarget = "favorites" },
                        accent = TermiPink,
                        icon = Icons.Rounded.Favorite,
                        enabled = favoriteCount > 0,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Clear marks",
                        onClick = { clearTarget = "bookmarks" },
                        accent = TermiAmber,
                        icon = Icons.Rounded.Bookmark,
                        enabled = bookmarkCount > 0,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ye sirf app data clear karta hai. Library files, MediaStore ya screenshots delete nahi hote.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
            }
        }

        item { SectionLabel(index = "05", title = "security & permissions", accent = TermiAmber) }

        item {
            TermiGlassCard(accent = TermiAmber) {
                InfoRow(
                    "permissions",
                    DeviceDiagnostics.permissionSummary(context),
                    accent = TermiGreen
                )
                InfoRow(
                    "admin pin",
                    if (settings.adminPinSet) "SET // salted hash" else "NOT SET",
                    accent = if (settings.adminPinSet) TermiGreen else TermiAmber
                )
                InfoRow("auto lock", "${settings.adminAutoLockMinutes} min", accent = TermiAmber)
                Spacer(Modifier.height(8.dp))
                TermiButton(
                    text = "Open admin console",
                    onClick = onOpenAdmin,
                    accent = TermiCyan,
                    icon = Icons.Rounded.AdminPanelSettings,
                    filled = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TermiButton(
                        text = "Grant access",
                        onClick = onRequestPermissions,
                        accent = TermiGreen,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "App settings",
                        onClick = onOpenAppSettings,
                        accent = TermiMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Media permission sirf real MediaStore files padhne ke liye. Notification permission background playback status ke liye. Admin PIN local PBKDF2 hash hai — koi default password nahi.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                )
            }
        }

        item { SectionLabel(index = "06", title = "about", accent = TermiCyan) }

        item {
            TermiGlassCard(accent = TermiCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = TermiCyan, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "TERMICAST // v${BuildConfig.VERSION_NAME}",
                        color = TermiText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.7.sp
                        )
                    )
                    Spacer(Modifier.weight(1f))
                    TermiPill(text = "GPLv3", color = TermiGreen)
                }
                Spacer(Modifier.height(7.dp))
                InfoRow("ui", "Jetpack Compose // native", accent = TermiCyan)
                InfoRow("player", "Media3 ExoPlayer 1.5.1", accent = TermiCyan)
                InfoRow("font", "Cutive Mono // OFL", accent = TermiCyan)
                InfoRow("shell", "/system/bin/sh // M1 no PTY", accent = TermiGreen)
                InfoRow("casting", "QR + DLNA + Bluetooth", accent = TermiGreen)
                InfoRow("m2", "PTY/proot, Room, Pro/Lite", accent = TermiAmber)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = TermiGreen, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "No WebView app shell. No demo media. No fake devices.",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                TermiButton(
                    text = "Refresh library scan",
                    onClick = onRefreshLibrary,
                    accent = TermiCyan,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TermiButton(
                    text = if (checkingUpdate) "Checking GitHub releases..." else "Check for updates",
                    onClick = { runUpdateCheck(force = true) },
                    accent = TermiGreen,
                    icon = Icons.Rounded.SystemUpdate,
                    enabled = !checkingUpdate,
                    modifier = Modifier.fillMaxWidth()
                )
                if (checkingUpdate) {
                    Spacer(Modifier.height(8.dp))
                    UpdateCheckingCard()
                } else {
                    val result = updateResult
                    if (result != null && !updateDismissed) {
                        Spacer(Modifier.height(8.dp))
                        UpdateCard(
                            result = result,
                            onOpenUrl = { url -> openUrl(context, url) },
                            onOpenRepo = { openUrl(context, UpdateChecker.RELEASES_URL) },
                            onRetry = { runUpdateCheck(force = true) },
                            onDismiss = { updateDismissed = true }
                        )
                    }
                }
            }
        }
    }

    clearTarget?.let { target ->
        val label = when (target) {
            "queue" -> "Queue"
            "favorites" -> "Favorites"
            else -> "Bookmarks"
        }
        val count = when (target) {
            "queue" -> queueCount
            "favorites" -> favoriteCount
            else -> bookmarkCount
        }
        AlertDialog(
            onDismissRequest = { clearTarget = null },
            containerColor = com.termicast.app.ui.theme.TermiBaseDeep,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "CLEAR ${label.uppercase()}?",
                    color = TermiAmber,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp)
                )
            },
            text = {
                Text(
                    text = "$count entries remove honge. Library files untouched rahengi.",
                    color = TermiMuted,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp)
                )
            },
            confirmButton = {
                TermiButton(
                    text = "Clear",
                    onClick = {
                        when (target) {
                            "queue" -> onClearQueue()
                            "favorites" -> onClearFavorites()
                            else -> onClearBookmarks()
                        }
                        clearTarget = null
                    },
                    accent = TermiRed,
                    filled = true
                )
            },
            dismissButton = {
                TermiButton(text = "Cancel", onClick = { clearTarget = null })
            }
        )
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
