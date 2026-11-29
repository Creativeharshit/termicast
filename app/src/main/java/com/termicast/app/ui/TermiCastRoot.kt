package com.termicast.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.termicast.app.AppGraph
import com.termicast.app.ai.AiContext
import com.termicast.app.cast.CastServerState
import com.termicast.app.cast.NetworkCastDevice
import com.termicast.app.cast.RepairResult
import com.termicast.app.cast.ServerDoctor
import com.termicast.app.cast.ServerPhase
import com.termicast.app.cast.ServerSnapshot
import com.termicast.app.data.DeviceDiagnostics
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.TermiSettings
import com.termicast.app.data.formatDuration
import com.termicast.app.terminal.ShellSession
import com.termicast.app.terminal.TerminalBridge
import com.termicast.app.ui.components.CinematicIntro
import com.termicast.app.ui.components.CodeEditorBackground
import com.termicast.app.ui.components.MiniPlayerBar
import com.termicast.app.ui.components.TermiBottomNav
import com.termicast.app.ui.components.TermiHeader
import com.termicast.app.ui.components.TerminalPermissionCard
import com.termicast.app.ui.screens.AdminScreen
import com.termicast.app.ui.screens.AiScreen
import com.termicast.app.ui.screens.CastScreen
import com.termicast.app.ui.screens.FilesScreen
import com.termicast.app.ui.screens.PlayerScreen
import com.termicast.app.ui.screens.QueueScreen
import com.termicast.app.ui.screens.QuickPanelSheet
import com.termicast.app.ui.screens.RadarSheet
import com.termicast.app.ui.screens.SettingsScreen
import com.termicast.app.ui.screens.TerminalScreen
import com.termicast.app.ui.screens.VisualEnhancerScreen
import com.termicast.app.ui.theme.TermiBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TermiCastRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var introDone by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(TermiTab.TERMINAL) }
    var lastMainTab by rememberSaveable { mutableStateOf(TermiTab.TERMINAL) }
    var immersive by rememberSaveable { mutableStateOf(false) }
    var showQuickPanel by rememberSaveable { mutableStateOf(false) }
    var showRadar by rememberSaveable { mutableStateOf(false) }
    var showEnhancer by rememberSaveable { mutableStateOf(false) }
    var showAdmin by rememberSaveable { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(AppGraph.media.hasPermission()) }
    var permissionPromptVisible by remember { mutableStateOf(false) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var permissionDismissed by rememberSaveable { mutableStateOf(false) }
    var terminalSecondsReady by remember { mutableStateOf(false) }
    var castMedia by remember { mutableStateOf<TermiMedia?>(null) }

    val settings by AppGraph.settings.settings.collectAsState(initial = TermiSettings())
    val media by AppGraph.media.all.collectAsState()
    val mediaLoading by AppGraph.media.loading.collectAsState()
    val queue by AppGraph.queue.queue.collectAsState()
    val favorites by AppGraph.favorites.favorites.collectAsState()
    val bookmarks by AppGraph.bookmarks.bookmarks.collectAsState()
    val playerState by AppGraph.player.state.collectAsState()
    val serverState by AppGraph.castServer.state.collectAsState()
    val serverSnapshot by AppGraph.castServer.snapshot.collectAsState()
    val serverLogs by AppGraph.castServer.logs.collectAsState()
    val serverRequests by AppGraph.castServer.requests.collectAsState()
    val devices by AppGraph.dlna.devices.collectAsState()
    val scanning by AppGraph.dlna.scanning.collectAsState()
    var networkTargets by remember { mutableStateOf<List<NetworkCastDevice>>(emptyList()) }

    val shell = remember { ShellSession(File(context.filesDir, "home")) }
    DisposableEffect(shell) {
        onDispose { shell.stop() }
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun requestedPermissions(): Array<String> {
        val permissions = AppGraph.media.requiredPermissions().toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        return permissions.distinct().toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val granted = AppGraph.media.hasPermission()
        permissionGranted = granted
        permissionPromptVisible = false
        permissionRequested = true
        if (granted) {
            scope.launch {
                val items = AppGraph.media.load()
                notify("Library scan // ${items.size} real items")
            }
        } else {
            notify("Media permission denied. Files tab se dobara try kijiye.")
        }
    }

    fun requestPermissions() {
        permissionRequested = true
        permissionPromptVisible = false
        permissionLauncher.launch(requestedPermissions())
    }

    fun openAppSettings() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { notify("Settings open failed: ${it.message ?: "unknown"}") }
    }

    fun refreshLibrary() {
        if (!AppGraph.media.hasPermission()) {
            requestPermissions()
        } else {
            scope.launch {
                val items = AppGraph.media.load()
                notify("Library refreshed // ${items.size} real items")
            }
        }
    }

    fun selectMain(next: TermiTab) {
        tab = next
        lastMainTab = next
        showEnhancer = false
    }

    fun backToMain() {
        showEnhancer = false
        tab = lastMainTab
    }

    fun openPlayer(item: TermiMedia) {
        AppGraph.player.play(item)
        AppGraph.queue.add(item)
        AppGraph.castServer.setMedia(item)
        castMedia = item
        showEnhancer = false
        tab = TermiTab.PLAYER
        lastMainTab = TermiTab.PLAYER
    }

    fun addToQueue(item: TermiMedia) {
        AppGraph.queue.add(item)
        notify("Added to queue // ${item.title}")
    }

    fun toggleFavorite(item: TermiMedia) {
        val wasFavorite = favorites.contains(item.uri)
        AppGraph.favorites.toggle(item.uri)
        notify(if (wasFavorite) "Removed from favorites" else "Added to favorites")
    }

    fun saveBookmark(item: TermiMedia, positionMs: Long) {
        AppGraph.bookmarks.set(item.uri, positionMs)
        notify("Bookmark // ${formatDuration(positionMs)}")
    }

    fun removeBookmark(item: TermiMedia) {
        AppGraph.bookmarks.remove(item.uri)
        notify("Bookmark removed")
    }

    fun openCast(item: TermiMedia) {
        AppGraph.castServer.setMedia(item)
        castMedia = item
        showEnhancer = false
        tab = TermiTab.CAST
    }

    fun share(item: TermiMedia) {
        runCatching {
            val chooser = Intent.createChooser(
                AppGraph.media.shareIntent(item),
                "Share ${item.title}"
            ).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(chooser)
        }.onFailure {
            notify("Share failed: ${it.message ?: "unknown"}")
        }
    }

    fun deleteMedia(item: TermiMedia) {
        scope.launch {
            val result = withContext(Dispatchers.IO) { AppGraph.media.delete(item) }
            result.onSuccess {
                AppGraph.queue.remove(item.uri)
                AppGraph.bookmarks.remove(item.uri)
                if (AppGraph.player.current()?.uri == item.uri) {
                    AppGraph.player.clear()
                    immersive = false
                    context.findMainActivity()?.setLandscape(false)
                }
                if (castMedia?.uri == item.uri) {
                    castMedia = null
                    AppGraph.castServer.setMedia(null)
                }
                notify("Deleted // ${item.title}")
            }.onFailure {
                notify("Delete failed: ${it.message ?: "unknown"}")
            }
        }
    }

    fun toggleServer() {
        when (serverSnapshot.phase) {
            ServerPhase.RUNNING,
            ServerPhase.STARTING,
            ServerPhase.BINDING,
            ServerPhase.VERIFYING,
            ServerPhase.INITIALIZING -> {
                AppGraph.castServer.stop()
                notify("Cast server stopped")
            }

            else -> {
                AppGraph.castServer.start(settings.serverPort)
                notify("Starting cast server on port ${settings.serverPort}")
            }
        }
    }

    fun scanLan() {
        AppGraph.dlna.scan()
        notify("Scanning LAN for DLNA renderers...")
    }

    fun enterPip() {
        val activity = context.findMainActivity()
        if (activity == null) {
            notify("Picture-in-Picture is not available here")
            return
        }
        runCatching { activity.enterPip() }
            .onFailure { notify("Could not enter PiP: ${it.message ?: "unknown"}") }
    }

    fun enhancer() {
        if (playerState.current == null) {
            notify("Pehle koi video player me kholiye")
        } else {
            tab = TermiTab.PLAYER
            lastMainTab = TermiTab.PLAYER
            showEnhancer = true
        }
    }

    val bridge = TerminalBridge(
        serverSnapshot = { AppGraph.castServer.snapshot.value },
        serverLogs = { AppGraph.castServer.logs.value },
        startServer = { AppGraph.castServer.start(settings.serverPort) },
        stopServer = { AppGraph.castServer.stop() },
        restartServer = { AppGraph.castServer.restart(settings.serverPort) },
        repairServer = { AppGraph.castServer.autoRepair() },
        healthCheck = {
            val health = AppGraph.castServer.healthCheck()
            buildString {
                appendLine("HEALTH // ${if (health.ok) "OK" else "FAILED"} // ${health.latencyMs} ms")
                appendLine("checked: ${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date(health.checkedAt))}")
                appendLine("body: ${health.body}")
            }.trimEnd()
        },
        scanCast = {
            AppGraph.dlna.scan()
            var waited = 0
            while (AppGraph.dlna.scanning.value && waited < 7_000) {
                delay(120)
                waited += 120
            }
            val found = AppGraph.dlna.devices.value
            if (found.isEmpty()) {
                "CAST SCAN // 0 real DLNA renderers answered. Same Wi-Fi check kijiye; SSDP multicast block ho sakta hai."
            } else {
                buildString {
                    appendLine("CAST SCAN // ${found.size} real DLNA renderer(s)")
                    found.forEach { device ->
                        appendLine("• ${device.name} // ${device.model}")
                        appendLine("  ${device.location}")
                    }
                }.trimEnd()
            }
        },
        castStatus = {
            val snapshot = AppGraph.castServer.snapshot.value
            val found = AppGraph.dlna.devices.value
            buildString {
                appendLine("CAST STATUS")
                appendLine("local receiver: ${snapshot.phase.name} // ${snapshot.address()}")
                appendLine("health: ${ServerDoctor.healthLabel(snapshot)}")
                appendLine("dlna renderers discovered: ${found.size}")
                found.forEach { device -> appendLine("  • ${device.name} // ${device.model}") }
                appendLine("network targets identified: ${networkTargets.size}")
                appendLine()
                appendLine("READY: browser QR receiver, DLNA/UPnP, Roku ECP, Kodi JSON-RPC, VLC HTTP, AirPlay v1 video")
                appendLine("NOT BUILT: Google Cast SDK, Miracast, Fire TV ADB, Samsung Tizen, LG webOS SSAP, WebRTC")
            }.trimEnd()
        },
        networkTargets = { networkTargets },
        library = { AppGraph.media.cached() },
        refreshLibrary = {
            if (!AppGraph.media.hasPermission()) {
                "SCAN BLOCKED // media permission not granted. Files tab se permission dijiye."
            } else {
                val items = AppGraph.media.load()
                "FILES SCAN // ${items.size} real MediaStore items"
            }
        },
        queue = { AppGraph.queue.snapshot() },
        player = { AppGraph.player.state.value },
        diagnostics = {
            DeviceDiagnostics.fullReport(context, AppGraph.castServer.snapshot.value)
        },
        aiDiagnose = {
            ServerDoctor.diagnose(context, AppGraph.castServer.snapshot.value)
        },
        aiRepair = {
            val before = AppGraph.castServer.snapshot.value
            if (before.phase == ServerPhase.RUNNING) {
                "REPAIR // server already RUNNING on ${before.address()}.\nHealth: ${ServerDoctor.healthLabel(before)}\nNo restart performed."
            } else {
                val result = AppGraph.castServer.autoRepair()
                val after = AppGraph.castServer.snapshot.value
                buildString {
                    appendLine("REPAIR ${if (result.success) "SUCCESS" else "FAILED"} // ${result.message}")
                    appendLine("phase: ${after.phase.name}")
                    appendLine("address: ${after.address()}")
                    appendLine("health: ${ServerDoctor.healthLabel(after)}")
                    after.failure?.let { appendLine("failure: ${it.code} // ${it.reason}") }
                }.trimEnd()
            }
        },
        askAi = { question ->
            val aiContext = AiContext.from(
                media = AppGraph.media.cached(),
                queueCount = AppGraph.queue.snapshot().size,
                currentTitle = AppGraph.player.current()?.title,
                serverUrl = AppGraph.castServer.receiverUrl(),
                dlnaCount = AppGraph.dlna.devices.value.size
            )
            AppGraph.ai.reply(question, aiContext, settings).text
        }
    )

    val notificationGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    val multicastGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CHANGE_WIFI_MULTICAST_STATE
    ) == PackageManager.PERMISSION_GRANTED

    // Terminal-first, lifecycle-aware permission timing. Nothing is requested on the
    // intro screen and the timer only counts while the app is actually resumed.
    LaunchedEffect(introDone, tab, permissionGranted, permissionDismissed, permissionRequested) {
        if (!introDone || tab != TermiTab.TERMINAL || permissionGranted ||
            permissionDismissed || permissionRequested
        ) {
            terminalSecondsReady = false
            return@LaunchedEffect
        }
        terminalSecondsReady = false
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(5_000)
            terminalSecondsReady = true
        }
    }

    LaunchedEffect(
        terminalSecondsReady,
        serverSnapshot.phase,
        permissionGranted,
        permissionDismissed,
        permissionRequested,
        tab,
        introDone
    ) {
        val stable = serverSnapshot.phase != ServerPhase.INITIALIZING &&
            serverSnapshot.phase != ServerPhase.STARTING &&
            serverSnapshot.phase != ServerPhase.BINDING &&
            serverSnapshot.phase != ServerPhase.VERIFYING &&
            serverSnapshot.phase != ServerPhase.STOPPING
        permissionPromptVisible = terminalSecondsReady &&
            stable &&
            introDone &&
            tab == TermiTab.TERMINAL &&
            !permissionGranted &&
            !permissionDismissed &&
            !permissionRequested
    }

    LaunchedEffect(Unit) {
        if (AppGraph.media.hasPermission()) {
            AppGraph.media.load()
        }
    }

    LaunchedEffect(playerState.current?.uri) {
        val current = playerState.current
        if (current == null) {
            showEnhancer = false
            if (immersive) {
                immersive = false
                context.findMainActivity()?.setLandscape(false)
            }
        } else {
            castMedia = current
            AppGraph.castServer.setMedia(current)
        }
    }

    val serverUrl = (serverState as? CastServerState.On)?.let { "http://${it.ip}:${it.port}/" }
    val playerBookmark = playerState.current?.let { bookmarks[it.uri] }

    BackHandler(enabled = showAdmin) {
        showAdmin = false
    }
    BackHandler(enabled = !showAdmin && showEnhancer) {
        showEnhancer = false
    }
    BackHandler(enabled = !showAdmin && immersive) {
        immersive = false
        context.findMainActivity()?.setLandscape(false)
    }
    BackHandler(enabled = !showAdmin && !immersive && !tab.main) {
        backToMain()
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * settings.fontScale.coerceIn(0.9f, 1.8f)
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TermiBase)
        ) {
            CodeEditorBackground()

            when {
                !introDone -> CinematicIntro(
                    snapshot = serverSnapshot,
                    onStartServer = {
                        if (serverSnapshot.phase == ServerPhase.STOPPED ||
                            serverSnapshot.phase == ServerPhase.FAILED
                        ) {
                            AppGraph.castServer.start(settings.serverPort)
                        }
                    },
                    onRetry = {
                        AppGraph.castServer.restart(settings.serverPort)
                    },
                    onAutoFix = { AppGraph.castServer.autoRepair() },
                    onContinueOffline = {
                        introDone = true
                        tab = TermiTab.TERMINAL
                        lastMainTab = TermiTab.TERMINAL
                    },
                    onFinished = {
                        introDone = true
                        tab = TermiTab.TERMINAL
                        lastMainTab = TermiTab.TERMINAL
                    }
                )

                showAdmin -> AdminScreen(
                    snapshot = serverSnapshot,
                    logs = serverLogs,
                    requests = serverRequests,
                    settings = settings,
                    onBack = { showAdmin = false },
                    onStartServer = { AppGraph.castServer.start(settings.serverPort) },
                    onStopServer = { AppGraph.castServer.stop() },
                    onRestartServer = { AppGraph.castServer.restart(settings.serverPort) },
                    onAutoFix = { AppGraph.castServer.autoRepair() },
                    onHealthCheck = {
                        val health = AppGraph.castServer.healthCheck()
                        buildString {
                            appendLine("HEALTH // ${if (health.ok) "OK" else "FAILED"} // ${health.latencyMs} ms")
                            appendLine("body: ${health.body}")
                        }.trimEnd()
                    },
                    onSetPin = { pin -> AppGraph.settings.setAdminPin(pin) },
                    onVerifyPin = { pin -> AppGraph.settings.verifyAdminPin(pin) },
                    onClearPin = { AppGraph.settings.clearAdminPin() },
                    onSetAutoLockMinutes = { minutes ->
                        scope.launch { AppGraph.settings.setAdminAutoLockMinutes(minutes) }
                    },
                    onSnackbar = { notify(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                )

                immersive -> PlayerScreen(
                    state = playerState,
                    favorites = favorites,
                    bookmarkMs = playerBookmark,
                    isImmersive = true,
                    onImmersiveChange = { immersive = it },
                    onOpenFiles = { selectMain(TermiTab.FILES) },
                    onToggleFavorite = { toggleFavorite(it) },
                    onBookmark = { item, position -> saveBookmark(item, position) },
                    onRemoveBookmark = { removeBookmark(it) },
                    onCast = { openCast(it) },
                    onShare = { share(it) },
                    onDelete = { deleteMedia(it) },
                    onNavigateCast = { tab = TermiTab.CAST },
                    onSnackbar = { notify(it) },
                    modifier = Modifier.fillMaxSize()
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    TermiHeader(
                        settings = settings,
                        serverState = serverState,
                        onRadar = { showRadar = true },
                        onCast = { tab = TermiTab.CAST },
                        onAi = { tab = TermiTab.AI },
                        onMiniPlayer = { selectMain(TermiTab.PLAYER) },
                        onQuickPanel = { showQuickPanel = true },
                        onToggleServer = { toggleServer() },
                        onLogoClick = { selectMain(TermiTab.TERMINAL) }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (tab.main) Modifier else Modifier.navigationBarsPadding())
                    ) {
                        when (tab) {
                            TermiTab.TERMINAL -> TerminalScreen(
                                session = shell,
                                bridge = bridge,
                                serverSnapshot = serverSnapshot,
                                permissionNotice = if (permissionPromptVisible) {
                                    {
                                        TerminalPermissionCard(
                                            mediaGranted = permissionGranted,
                                            notificationsGranted = notificationGranted,
                                            multicastGranted = multicastGranted,
                                            onRequest = { requestPermissions() },
                                            onOpenSettings = { openAppSettings() },
                                            onDismiss = {
                                                permissionDismissed = true
                                                permissionPromptVisible = false
                                            }
                                        )
                                    }
                                } else {
                                    null
                                },
                                onOpenFiles = { selectMain(TermiTab.FILES) },
                                onOpenCast = { tab = TermiTab.CAST },
                                onOpenAdmin = { showAdmin = true },
                                onSnackbar = { notify(it) }
                            )

                            TermiTab.FILES -> FilesScreen(
                                media = media,
                                loading = mediaLoading,
                                permissionGranted = permissionGranted,
                                favorites = favorites,
                                bookmarks = bookmarks,
                                gridDefault = settings.gridView,
                                onRequestPermission = { requestPermissions() },
                                onRefresh = { refreshLibrary() },
                                onPlay = { openPlayer(it) },
                                onQueue = { addToQueue(it) },
                                onToggleFavorite = { toggleFavorite(it) },
                                onCast = { openCast(it) },
                                onShare = { share(it) },
                                onDelete = { deleteMedia(it) }
                            )

                            TermiTab.QUEUE -> QueueScreen(
                                queue = queue,
                                repeatMode = playerState.repeatMode,
                                currentUri = playerState.current?.uri,
                                favorites = favorites,
                                onPlay = { openPlayer(it) },
                                onRemove = {
                                    AppGraph.queue.remove(it.uri)
                                    notify("Removed from queue")
                                },
                                onMove = { from, to -> AppGraph.queue.move(from, to) },
                                onClear = {
                                    AppGraph.queue.clear()
                                    notify("Queue cleared")
                                },
                                onToggleFavorite = { toggleFavorite(it) },
                                onRepeatChange = { AppGraph.player.setRepeatMode(it) },
                                onOpenFiles = { selectMain(TermiTab.FILES) }
                            )

                            TermiTab.PLAYER -> {
                                if (showEnhancer && playerState.current != null) {
                                    VisualEnhancerScreen(
                                        state = playerState,
                                        onBack = { showEnhancer = false },
                                        onSnackbar = { notify(it) }
                                    )
                                } else {
                                    PlayerScreen(
                                        state = playerState,
                                        favorites = favorites,
                                        bookmarkMs = playerBookmark,
                                        isImmersive = false,
                                        onImmersiveChange = { immersive = it },
                                        onOpenFiles = { selectMain(TermiTab.FILES) },
                                        onToggleFavorite = { toggleFavorite(it) },
                                        onBookmark = { item, position -> saveBookmark(item, position) },
                                        onRemoveBookmark = { removeBookmark(it) },
                                        onCast = { openCast(it) },
                                        onShare = { share(it) },
                                        onDelete = { deleteMedia(it) },
                                        onNavigateCast = { tab = TermiTab.CAST },
                                        onSnackbar = { notify(it) }
                                    )
                                }
                            }

                            TermiTab.CAST -> CastScreen(
                                settings = settings,
                                serverState = serverState,
                                devices = devices,
                                scanning = scanning,
                                networkTargets = networkTargets,
                                onIdentifyNetworkTarget = { host, username, password ->
                                    val result = AppGraph.networkProtocols.identify(host, username, password)
                                    result.onSuccess { found ->
                                        networkTargets = (networkTargets.filterNot { it.id == found.id } + found)
                                    }
                                    result
                                },
                                onCastNetworkTarget = { device ->
                                    val item = castMedia ?: AppGraph.player.current()
                                    val mediaUrl = AppGraph.castServer.mediaUrl()
                                    if (item == null) Result.failure(IllegalStateException("Select a media file first"))
                                    else if (mediaUrl == null) Result.failure(IllegalStateException("Start the cast server first"))
                                    else AppGraph.networkProtocols.cast(device, mediaUrl, item.title)
                                },
                                onPauseNetworkTarget = { device -> AppGraph.networkProtocols.pause(device) },
                                currentMedia = castMedia ?: playerState.current,
                                library = media,
                                onBack = { backToMain() },
                                onToggleServer = { toggleServer() },
                                onSelectMedia = { item ->
                                    castMedia = item
                                    AppGraph.castServer.setMedia(item)
                                },
                                onScan = { scanLan() },
                                onCastDevice = { device ->
                                    val item = castMedia ?: AppGraph.player.current()
                                    val mediaUrl = AppGraph.castServer.mediaUrl()
                                    when {
                                        item == null -> Result.failure(
                                            IllegalStateException("Select a real media file first")
                                        )

                                        mediaUrl == null -> Result.failure(
                                            IllegalStateException("Start the cast server first")
                                        )

                                        else -> AppGraph.dlnaController.cast(
                                            device = device,
                                            mediaUrl = mediaUrl,
                                            title = item.title,
                                            mimeType = item.mimeType
                                        )
                                    }
                                },
                                onShare = { share(it) },
                                onCopyUrl = { url ->
                                    clipboard.setText(AnnotatedString(url))
                                    notify("Receiver URL copied")
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }.onFailure {
                                        notify("Could not open browser: ${it.message ?: "unknown"}")
                                    }
                                },
                                onSnackbar = { notify(it) }
                            )

                            TermiTab.AI -> AiScreen(
                                onBack = { backToMain() },
                                onOpenSettings = { tab = TermiTab.SETTINGS },
                                onSnackbar = { notify(it) }
                            )

                            TermiTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                libraryCount = media.size,
                                queueCount = queue.size,
                                favoriteCount = favorites.size,
                                bookmarkCount = bookmarks.size,
                                serverState = serverState,
                                onBack = { backToMain() },
                                onLogoVariant = { value ->
                                    scope.launch { AppGraph.settings.setLogoVariant(value) }
                                },
                                onAnimations = { value ->
                                    scope.launch { AppGraph.settings.setAnimations(value) }
                                },
                                onGridView = { value ->
                                    scope.launch { AppGraph.settings.setGridView(value) }
                                },
                                onFontScale = { value ->
                                    scope.launch { AppGraph.settings.setFontScale(value) }
                                },
                                onLogoScale = { value ->
                                    scope.launch { AppGraph.settings.setLogoScale(value) }
                                },
                                onServerPort = { value ->
                                    scope.launch { AppGraph.settings.setServerPort(value) }
                                },
                                onAiCloud = { value ->
                                    scope.launch { AppGraph.settings.setAiCloud(value) }
                                },
                                onAiBaseUrl = { value ->
                                    scope.launch { AppGraph.settings.setAiBaseUrl(value) }
                                },
                                onAiModel = { value ->
                                    scope.launch { AppGraph.settings.setAiModel(value) }
                                },
                                onAiApiKey = { value ->
                                    scope.launch { AppGraph.settings.setAiApiKey(value) }
                                },
                                onTestAi = {
                                    val aiContext = AiContext.from(
                                        media = AppGraph.media.cached(),
                                        queueCount = AppGraph.queue.snapshot().size,
                                        currentTitle = AppGraph.player.current()?.title,
                                        serverUrl = AppGraph.castServer.receiverUrl(),
                                        dlnaCount = AppGraph.dlna.devices.value.size
                                    )
                                    val reply = AppGraph.ai.reply("hello", aiContext, settings)
                                    "${reply.source.name} //\n\n${reply.text}"
                                },
                                onClearQueue = {
                                    AppGraph.queue.clear()
                                    notify("Queue cleared")
                                },
                                onClearFavorites = {
                                    AppGraph.favorites.clear()
                                    notify("Favorites cleared")
                                },
                                onClearBookmarks = {
                                    AppGraph.bookmarks.clear()
                                    notify("Bookmarks cleared")
                                },
                                onRefreshLibrary = { refreshLibrary() },
                                onOpenCast = { tab = TermiTab.CAST },
                                onOpenAdmin = { showAdmin = true },
                                onRequestPermissions = { requestPermissions() },
                                onOpenAppSettings = { openAppSettings() },
                                onSnackbar = { notify(it) }
                            )
                        }
                    }

                    if (playerState.current != null && tab != TermiTab.PLAYER) {
                        MiniPlayerBar(
                            state = playerState,
                            onOpen = { selectMain(TermiTab.PLAYER) },
                            onTogglePlay = { AppGraph.player.togglePlayPause() }
                        )
                    }

                    if (tab.main) {
                        TermiBottomNav(
                            current = tab,
                            onSelect = { selectMain(it) }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (immersive) 14.dp else 88.dp)
            )

            if (introDone && !showAdmin && showQuickPanel) {
                QuickPanelSheet(
                    settings = settings,
                    serverState = serverState,
                    playerState = playerState,
                    libraryCount = media.size,
                    queueCount = queue.size,
                    favoriteCount = favorites.size,
                    bookmarkCount = bookmarks.size,
                    dlnaCount = devices.size,
                    scanning = scanning,
                    onDismiss = { showQuickPanel = false },
                    onToggleServer = { toggleServer() },
                    onRadar = { showRadar = true },
                    onCast = { tab = TermiTab.CAST },
                    onAi = { tab = TermiTab.AI },
                    onSettings = { tab = TermiTab.SETTINGS },
                    onPlayer = { selectMain(TermiTab.PLAYER) },
                    onEnhancer = { enhancer() },
                    onScan = { scanLan() },
                    onPip = { enterPip() },
                    onTogglePlay = { AppGraph.player.togglePlayPause() },
                    onSnackbar = { notify(it) }
                )
            }

            if (introDone && !showAdmin && showRadar) {
                RadarSheet(
                    serverState = serverState,
                    devices = devices,
                    scanning = scanning,
                    libraryCount = media.size,
                    onDismiss = { showRadar = false },
                    onScan = { scanLan() },
                    onOpenCast = { tab = TermiTab.CAST }
                )
            }
        }
    }
}
