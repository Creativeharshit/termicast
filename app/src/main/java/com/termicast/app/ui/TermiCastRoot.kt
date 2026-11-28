package com.termicast.app.ui

import android.content.Intent
import android.net.Uri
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
import com.termicast.app.AppGraph
import com.termicast.app.ai.AiContext
import com.termicast.app.cast.CastServerState
import com.termicast.app.cast.NetworkCastDevice
import com.termicast.app.data.TermiMedia
import com.termicast.app.data.TermiSettings
import com.termicast.app.data.formatDuration
import com.termicast.app.terminal.ShellSession
import com.termicast.app.ui.components.CodeEditorBackground
import com.termicast.app.ui.components.MiniPlayerBar
import com.termicast.app.ui.components.SplashScreen
import com.termicast.app.ui.components.TermiBottomNav
import com.termicast.app.ui.components.TermiHeader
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

    var booted by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(TermiTab.TERMINAL) }
    var lastMainTab by rememberSaveable { mutableStateOf(TermiTab.TERMINAL) }
    var immersive by rememberSaveable { mutableStateOf(false) }
    var showQuickPanel by rememberSaveable { mutableStateOf(false) }
    var showRadar by rememberSaveable { mutableStateOf(false) }
    var showEnhancer by rememberSaveable { mutableStateOf(false) }
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(AppGraph.media.hasPermission()) }
    var castMedia by remember { mutableStateOf<TermiMedia?>(null) }

    val settings by AppGraph.settings.settings.collectAsState(initial = TermiSettings())
    val media by AppGraph.media.all.collectAsState()
    val mediaLoading by AppGraph.media.loading.collectAsState()
    val queue by AppGraph.queue.queue.collectAsState()
    val favorites by AppGraph.favorites.favorites.collectAsState()
    val bookmarks by AppGraph.bookmarks.bookmarks.collectAsState()
    val playerState by AppGraph.player.state.collectAsState()
    val serverState by AppGraph.castServer.state.collectAsState()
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

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val granted = AppGraph.media.hasPermission()
        permissionGranted = granted
        if (granted) {
            scope.launch {
                val items = AppGraph.media.load()
                notify("Library scan // ${items.size} real items")
            }
        } else {
            notify("Media permission denied. Files tab se dobara try kijiye.")
        }
    }

    fun refreshLibrary() {
        if (!AppGraph.media.hasPermission()) {
            permissionLauncher.launch(AppGraph.media.requiredPermissions())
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
        when (serverState) {
            is CastServerState.On, is CastServerState.Starting -> {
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

    LaunchedEffect(Unit) {
        delay(1700)
        booted = true
    }

    LaunchedEffect(booted) {
        if (!booted) return@LaunchedEffect
        if (!AppGraph.media.hasPermission() && !permissionAsked) {
            permissionAsked = true
            permissionLauncher.launch(AppGraph.media.requiredPermissions())
        } else if (AppGraph.media.hasPermission()) {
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

    BackHandler(enabled = showEnhancer) {
        showEnhancer = false
    }
    BackHandler(enabled = immersive) {
        immersive = false
        context.findMainActivity()?.setLandscape(false)
    }
    BackHandler(enabled = !immersive && !tab.main) {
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

        if (!booted) {
            SplashScreen(onSkip = { booted = true })
        } else if (immersive) {
            PlayerScreen(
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
        } else {
            Column(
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
                            libraryCount = media.size,
                            queueCount = queue.size,
                            serverUrl = serverUrl,
                            onAiCommand = { question ->
                                val aiContext = AiContext.from(
                                    media = AppGraph.media.cached(),
                                    queueCount = AppGraph.queue.snapshot().size,
                                    currentTitle = AppGraph.player.current()?.title,
                                    serverUrl = AppGraph.castServer.receiverUrl(),
                                    dlnaCount = AppGraph.dlna.devices.value.size
                                )
                                AppGraph.ai.reply(question, aiContext, settings).text
                            },
                            onOpenFiles = { selectMain(TermiTab.FILES) },
                            onOpenCast = { tab = TermiTab.CAST },
                            onSnackbar = { notify(it) }
                        )

                        TermiTab.FILES -> FilesScreen(
                            media = media,
                            loading = mediaLoading,
                            permissionGranted = permissionGranted,
                            favorites = favorites,
                            bookmarks = bookmarks,
                            gridDefault = settings.gridView,
                            onRequestPermission = {
                                permissionLauncher.launch(AppGraph.media.requiredPermissions())
                            },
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

        if (showQuickPanel) {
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

        if (showRadar) {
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
