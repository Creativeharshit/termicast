package com.termicast.app.cast

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.termicast.app.BuildConfig
import com.termicast.app.data.TermiMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.BindException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Real local HTTP media server + lifecycle engine.
 *
 * The UI only becomes RUNNING after the socket is actually bound, /health answers
 * over loopback, and /media has been probed. Every startup stage is tied to a real
 * operation; no fake progress is emitted.
 */
class LocalCastServer(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _state = MutableStateFlow<CastServerState>(CastServerState.Off)
    val state: StateFlow<CastServerState> = _state.asStateFlow()

    private val _snapshot = MutableStateFlow(ServerSnapshot())
    val snapshot: StateFlow<ServerSnapshot> = _snapshot.asStateFlow()

    private val _logs = MutableStateFlow<List<ServerLogEntry>>(emptyList())
    val logs: StateFlow<List<ServerLogEntry>> = _logs.asStateFlow()

    private val _requests = MutableStateFlow<List<ServerRequestEntry>>(emptyList())
    val requests: StateFlow<List<ServerRequestEntry>> = _requests.asStateFlow()

    private val requestCount = AtomicLong(0L)
    private val bytesServed = AtomicLong(0L)
    private val activeClients = AtomicInteger(0)

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var acceptJob: Job? = null

    @Volatile
    private var bootJob: Job? = null

    @Volatile
    private var media: TermiMedia? = null

    @Volatile
    private var desiredPort: Int = 8765

    @Volatile
    private var runningPort: Int = 0

    @Volatile
    private var startedAt: Long = 0L

    fun setMedia(item: TermiMedia?) {
        media = item
        _snapshot.update {
            it.copy(mediaTitle = item?.title, mediaMime = item?.mimeType)
        }
        log("INFO", if (item == null) "Media selection cleared" else "Media selected // ${item.title}")
    }

    fun currentMedia(): TermiMedia? = media

    fun start(port: Int = 8765) {
        if (bootJob?.isActive == true) return
        if (_snapshot.value.phase == ServerPhase.RUNNING) return
        desiredPort = port.coerceIn(1024, 65535)
        bootJob = scope.launch {
            mutex.withLock {
                if (_snapshot.value.phase == ServerPhase.RUNNING) return@withLock
                boot(desiredPort)
            }
        }
    }

    fun restart(port: Int = desiredPort) {
        desiredPort = port.coerceIn(1024, 65535)
        bootJob?.cancel()
        bootJob = scope.launch {
            mutex.withLock {
                shutdownSocket()
                _snapshot.update {
                    it.copy(
                        phase = ServerPhase.STOPPING,
                        step = "RESTARTING SERVER...",
                        stepIndex = 0,
                        stepTotal = 0,
                        failure = null,
                        health = null
                    )
                }
                _state.value = CastServerState.Starting
                log("INFO", "Restart requested on port $desiredPort")
                delay(140)
                boot(desiredPort)
            }
        }
    }

    fun stop() {
        bootJob?.cancel()
        bootJob = null
        scope.launch {
            mutex.withLock {
                if (_snapshot.value.phase == ServerPhase.STOPPED) return@withLock
                _snapshot.update {
                    it.copy(
                        phase = ServerPhase.STOPPING,
                        step = "STOPPING SERVER...",
                        stepIndex = 0,
                        stepTotal = 0,
                        health = null
                    )
                }
                _state.value = CastServerState.Off
                shutdownSocket()
                log("INFO", "Server stopped by user")
                delay(140)
                _snapshot.update {
                    it.copy(
                        phase = ServerPhase.STOPPED,
                        step = "SERVER STOPPED",
                        startedAt = 0L,
                        activeClients = 0
                    )
                }
                _state.value = CastServerState.Off
            }
        }
    }

    /**
     * Safe, app-owned repairs only: stop the socket, retry the configured port,
     * then try the next ten ports when the failure is a real port conflict.
     */
    suspend fun autoRepair(): RepairResult = withContext(Dispatchers.IO) {
        bootJob?.cancel()
        bootJob = null
        mutex.withLock {
            val previous = _snapshot.value
            val primary = (previous.port ?: desiredPort).coerceIn(1024, 65535)
            shutdownSocket()
            log("INFO", "AUTO FIX // repair started from port $primary")
            val candidates = (listOf(primary) + (1..10).map { primary + it })
                .filter { it in 1024..65535 }
            var last: ServerFailure? = null
            for (candidate in candidates) {
                currentCoroutineContext().ensureActive()
                val failure = boot(candidate)
                if (failure == null) {
                    desiredPort = candidate
                    return@withLock RepairResult(
                        success = true,
                        message = "Server repaired and health-verified on port $candidate.",
                        newPort = candidate
                    )
                }
                last = failure
                if (failure.code != "PORT_IN_USE") break
            }
            RepairResult(
                success = false,
                message = last?.reason ?: "Auto repair could not start the server.",
                newPort = null
            )
        }
    }

    suspend fun healthCheck(): ServerHealth = withContext(Dispatchers.IO) {
        val port = runningPort
        if (port <= 0) {
            return@withContext ServerHealth(
                ok = false,
                latencyMs = 0L,
                body = "Server is not bound",
                checkedAt = System.currentTimeMillis()
            )
        }
        val started = System.nanoTime()
        runCatching {
            val connection = (URL("http://127.0.0.1:$port/health").openConnection() as HttpURLConnection)
            connection.connectTimeout = 1500
            connection.readTimeout = 1500
            connection.requestMethod = "GET"
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            ServerHealth(
                ok = code == 200 && body.contains("\"ok\":true"),
                latencyMs = (System.nanoTime() - started) / 1_000_000L,
                body = body.take(700),
                checkedAt = System.currentTimeMillis()
            )
        }.getOrElse { error ->
            ServerHealth(
                ok = false,
                latencyMs = (System.nanoTime() - started) / 1_000_000L,
                body = error.message ?: "health check failed",
                checkedAt = System.currentTimeMillis()
            )
        }
    }

    fun receiverUrl(): String? {
        val state = _state.value as? CastServerState.On ?: return null
        return "http://${state.ip}:${state.port}/"
    }

    fun mediaUrl(): String? {
        val state = _state.value as? CastServerState.On ?: return null
        return "http://${state.ip}:${state.port}/media"
    }

    private suspend fun boot(requestedPort: Int): ServerFailure? {
        val totalSteps = 12
        requestCount.set(0L)
        bytesServed.set(0L)
        _requests.value = emptyList()
        _snapshot.value = ServerSnapshot(
            phase = ServerPhase.INITIALIZING,
            step = "INITIALIZING CORE ENGINE...",
            stepIndex = 1,
            stepTotal = totalSteps,
            port = requestedPort,
            mediaTitle = media?.title,
            mediaMime = media?.mimeType
        )
        _state.value = CastServerState.Starting
        log("INFO", "BOOT // app ${BuildConfig.VERSION_NAME} // requested port $requestedPort")

        suspend fun stage(phase: ServerPhase, text: String, index: Int) {
            currentCoroutineContext().ensureActive()
            _snapshot.update {
                it.copy(
                    phase = phase,
                    step = text,
                    stepIndex = index,
                    stepTotal = totalSteps,
                    failure = null
                )
            }
            _state.value = CastServerState.Starting
            delay(85)
        }

        val warnings = mutableListOf<String>()

        try {
            // 1. Core engine + private storage.
            val storageReady = runCatching {
                context.filesDir.mkdirs()
                context.cacheDir.mkdirs()
                context.filesDir.canWrite() && context.cacheDir.canWrite()
            }.getOrDefault(false)
            if (!storageReady) {
                return fail(
                    code = "STORAGE_UNAVAILABLE",
                    title = "PRIVATE STORAGE NOT WRITABLE",
                    reason = "TermiCast could not write to its app-private storage.",
                    component = "AppGraph / storage",
                    stage = "INITIALIZING CORE ENGINE",
                    diagnostic = "filesDir=${context.filesDir.absolutePath}\ncacheDir=${context.cacheDir.absolutePath}",
                    fixSteps = listOf(
                        "Free some internal storage space.",
                        "Close other apps that may be holding the storage.",
                        "Restart TermiCast and tap AI AUTO FIX."
                    ),
                    autoFixable = false
                )
            }

            // 2. Android environment.
            stage(ServerPhase.INITIALIZING, "CHECKING ANDROID ENVIRONMENT...", 2)
            log(
                "INFO",
                "env // Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) // " +
                    "${Runtime.getRuntime().availableProcessors()} cores // ${Build.MODEL}"
            )

            // 3. Network interfaces (real LAN IPv4).
            stage(ServerPhase.STARTING, "VERIFYING NETWORK INTERFACES...", 3)
            val ip = NetworkUtils.localIpv4()
            if (ip == null) {
                warnings += "No LAN IPv4 address. Browser/DLNA receivers cannot reach this phone until Wi-Fi is connected."
                log("WARN", "network // no LAN IPv4 address")
            } else {
                log("INFO", "network // LAN IPv4 $ip")
            }

            // 4. Storage headroom.
            stage(ServerPhase.STARTING, "INITIALIZING LOCAL STORAGE...", 4)
            val freeBytes = runCatching {
                StatFs(context.filesDir.absolutePath).availableBytes
            }.getOrDefault(0L)
            if (freeBytes in 1L until 8L * 1024L * 1024L) {
                warnings += "Less than 8 MB free in app storage. Streaming logs may be trimmed."
            }
            log("INFO", "storage // ${freeBytes / 1024L / 1024L} MB free in app storage")

            // 5. Server configuration.
            stage(ServerPhase.STARTING, "LOADING SERVER CONFIGURATION...", 5)
            if (requestedPort !in 1024..65535) {
                return fail(
                    code = "INVALID_CONFIG",
                    title = "INVALID SERVER PORT",
                    reason = "Port $requestedPort is outside the allowed range.",
                    component = "Server configuration",
                    stage = "LOADING SERVER CONFIGURATION",
                    diagnostic = "requestedPort=$requestedPort\nallowed=1024..65535",
                    fixSteps = listOf(
                        "Reset the port to 8765.",
                        "Tap AI AUTO FIX to retry on a valid port.",
                        "If you changed the port manually, choose 1024-65535."
                    ),
                    autoFixable = true
                )
            }

            // 6. HTTP server object.
            stage(ServerPhase.BINDING, "INITIALIZING HTTP SERVER...", 6)
            val socket = ServerSocket()
            socket.reuseAddress = true

            // 7. Real port binding.
            stage(ServerPhase.BINDING, "BINDING LOCAL SERVER PORT $requestedPort...", 7)
            try {
                socket.bind(InetSocketAddress(requestedPort))
            } catch (error: BindException) {
                runCatching { socket.close() }
                return fail(
                    code = "PORT_IN_USE",
                    title = "SERVER PORT ALREADY IN USE",
                    reason = "Port $requestedPort is already bound by another process.",
                    component = "HTTP server / ServerSocket",
                    stage = "BINDING LOCAL SERVER PORT",
                    diagnostic = error.message ?: "BindException",
                    fixSteps = listOf(
                        "Tap AI AUTO FIX to retry on the next free port.",
                        "Or stop the other app using port $requestedPort.",
                        "You can also change the port in Settings and restart."
                    ),
                    autoFixable = true
                )
            } catch (error: SecurityException) {
                runCatching { socket.close() }
                return fail(
                    code = "BIND_PERMISSION_DENIED",
                    title = "ANDROID BLOCKED THE SERVER SOCKET",
                    reason = "The app is not allowed to bind this local port.",
                    component = "HTTP server / Android sandbox",
                    stage = "BINDING LOCAL SERVER PORT",
                    diagnostic = error.message ?: "SecurityException",
                    fixSteps = listOf(
                        "Restart TermiCast.",
                        "Check whether a device policy or VPN app is blocking local sockets.",
                        "Try a port above 1024 in Settings."
                    ),
                    autoFixable = true
                )
            } catch (error: IOException) {
                runCatching { socket.close() }
                return fail(
                    code = "BIND_FAILED",
                    title = "SERVER SOCKET COULD NOT BIND",
                    reason = error.message ?: "I/O error while binding the local port.",
                    component = "HTTP server / ServerSocket",
                    stage = "BINDING LOCAL SERVER PORT",
                    diagnostic = error.toString(),
                    fixSteps = listOf(
                        "Tap AI AUTO FIX to retry the socket.",
                        "Disable VPN/private DNS temporarily and retry.",
                        "Restart the app if the error repeats."
                    ),
                    autoFixable = true
                )
            }

            serverSocket = socket
            runningPort = requestedPort
            startedAt = System.currentTimeMillis()
            acceptJob = scope.launch { acceptLoop(socket) }
            log("INFO", "socket // bound on 0.0.0.0:$requestedPort")

            // 8. Media engine / selected file check.
            stage(ServerPhase.STARTING, "INITIALIZING MEDIA STREAMING ENGINE...", 8)
            val selected = media
            if (selected != null) {
                val readable = runCatching {
                    context.contentResolver.openFileDescriptor(Uri.parse(selected.uri), "r")?.use { true } ?: false
                }.getOrDefault(false)
                if (!readable) {
                    warnings += "Selected media is no longer readable: ${selected.title}"
                    log("WARN", "media // selected file is not readable")
                } else {
                    log("INFO", "media // ready // ${selected.title} // ${selected.mimeType}")
                }
            } else {
                log("INFO", "media // no file selected; /media will answer 404 until one is chosen")
            }

            // 9. Casting services / permissions.
            stage(ServerPhase.STARTING, "INITIALIZING CASTING SERVICES...", 9)
            val multicastGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CHANGE_WIFI_MULTICAST_STATE
            ) == PackageManager.PERMISSION_GRANTED
            if (!multicastGranted) {
                warnings += "Multicast permission is not granted; SSDP discovery may miss renderers."
            }
            log(
                "INFO",
                "casting // browser receiver ready // DLNA discovery ${if (multicastGranted) "ready" else "degraded"}"
            )

            // 10. Protocol availability (truthful, compile-time real).
            stage(ServerPhase.VERIFYING, "CHECKING PROTOCOL AVAILABILITY...", 10)
            log(
                "INFO",
                "protocols // browser=READY dlna=READY roku=READY kodi=READY vlc=READY airplay_v1=READY " +
                    "google_cast=NOT_BUILT webos=NOT_BUILT tizen=NOT_BUILT miracast=NOT_BUILT"
            )

            // 11. Real HTTP health + media endpoint verification.
            stage(ServerPhase.VERIFYING, "VERIFYING SERVER HEALTH...", 11)
            delay(60)
            val health = healthCheck()
            if (!health.ok) {
                shutdownSocket()
                return fail(
                    code = "HEALTH_CHECK_FAILED",
                    title = "SERVER BOUND BUT HEALTH CHECK FAILED",
                    reason = "The socket bound, but http://127.0.0.1:$requestedPort/health did not answer correctly.",
                    component = "HTTP server / health endpoint",
                    stage = "VERIFYING SERVER HEALTH",
                    diagnostic = "latency=${health.latencyMs}ms\nbody=${health.body}",
                    fixSteps = listOf(
                        "Tap AI AUTO FIX to restart the socket.",
                        "Disable VPN/private DNS and retry.",
                        "If it still fails, copy the technical logs and restart the app."
                    ),
                    autoFixable = true
                )
            }

            val mediaCode = probe("/media", if (selected != null) "bytes=0-0" else null)
            val expectedMediaCode = if (selected != null) 206 else 404
            if (selected != null && mediaCode !in 200..206) {
                warnings += "Selected media endpoint returned HTTP $mediaCode; playback may fail."
            } else if (selected == null && mediaCode != 404) {
                warnings += "Empty media endpoint returned HTTP $mediaCode instead of 404."
            }
            log("INFO", "health // ${health.latencyMs} ms // media probe HTTP $mediaCode")

            // 12. Verified online.
            _snapshot.update {
                it.copy(
                    phase = ServerPhase.RUNNING,
                    step = "SERVER ONLINE — READY.",
                    stepIndex = totalSteps,
                    stepTotal = totalSteps,
                    ip = ip ?: "127.0.0.1",
                    port = requestedPort,
                    startedAt = startedAt,
                    health = health,
                    failure = null,
                    warnings = warnings,
                    mediaTitle = media?.title,
                    mediaMime = media?.mimeType
                )
            }
            publishRunningState()
            log("INFO", "SERVER ONLINE // ${ip ?: "127.0.0.1"}:$requestedPort // health ${health.latencyMs} ms")
            return null
        } catch (cancelled: CancellationException) {
            shutdownSocket()
            throw cancelled
        } catch (error: Exception) {
            shutdownSocket()
            return fail(
                code = "INTERNAL_ERROR",
                title = "SERVER START FAILED",
                reason = error.message ?: error.javaClass.simpleName,
                component = "LocalCastServer",
                stage = _snapshot.value.step,
                diagnostic = error.toString(),
                fixSteps = listOf(
                    "Tap AI AUTO FIX to retry safely.",
                    "Copy the technical logs for a detailed report.",
                    "Restart TermiCast if the error repeats."
                ),
                autoFixable = true
            )
        }
    }

    private fun fail(
        code: String,
        title: String,
        reason: String,
        component: String,
        stage: String,
        diagnostic: String,
        fixSteps: List<String>,
        autoFixable: Boolean
    ): ServerFailure {
        shutdownSocket()
        log("ERROR", "$code // $reason")
        val failure = ServerFailure(
            code = code,
            title = title,
            reason = reason,
            component = component,
            stage = stage,
            diagnostic = diagnostic,
            fixSteps = fixSteps,
            autoFixable = autoFixable,
            logs = _logs.value.takeLast(16).map { it.line() }
        )
        _snapshot.update {
            it.copy(
                phase = ServerPhase.FAILED,
                step = "SERVER START FAILED",
                stepIndex = 0,
                stepTotal = 0,
                failure = failure,
                health = null,
                startedAt = 0L,
                activeClients = 0
            )
        }
        _state.value = CastServerState.Error(reason, code)
        return failure
    }

    private fun publishRunningState() {
        val snap = _snapshot.value
        if (snap.phase != ServerPhase.RUNNING) return
        val clients = activeClients.get()
        val requests = requestCount.get()
        val bytes = bytesServed.get()
        val ip = snap.ip ?: NetworkUtils.localIpv4() ?: "127.0.0.1"
        val port = snap.port ?: runningPort
        _snapshot.update {
            it.copy(
                activeClients = clients,
                requests = requests,
                bytesServed = bytes
            )
        }
        _state.value = CastServerState.On(
            ip = ip,
            port = port,
            clients = clients,
            uptimeMs = snap.uptimeMs(),
            requests = requests,
            bytesServed = bytes,
            healthOk = snap.health?.ok == true
        )
    }

    private fun shutdownSocket() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        activeClients.set(0)
        runningPort = 0
        startedAt = 0L
    }

    private suspend fun acceptLoop(socket: ServerSocket) {
        while (currentCoroutineContext().isActive && !socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (error: SocketException) {
                break
            } catch (error: IOException) {
                log("ERROR", "accept failed // ${error.message ?: "IOException"}")
                break
            }
            activeClients.incrementAndGet()
            publishRunningState()
            scope.launch {
                try {
                    handleClient(client)
                } finally {
                    val remaining = activeClients.decrementAndGet()
                    if (remaining < 0) activeClients.set(0)
                    publishRunningState()
                }
            }
        }
    }

    private fun handleClient(client: Socket) {
        var method = "?"
        var path = "?"
        try {
            client.use { socket ->
                socket.soTimeout = 15_000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(' ', limit = 3)
                method = parts.getOrNull(0)?.uppercase(Locale.US) ?: "GET"
                path = parts.getOrNull(1)?.substringBefore('?') ?: "/"
                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        headers[line.substring(0, separator).trim().lowercase(Locale.US)] =
                            line.substring(separator + 1).trim()
                    }
                }
                val output = BufferedOutputStream(socket.getOutputStream())
                val result = route(method, path, headers, output)
                output.flush()
                recordRequest(method, path, result.code, result.bytes)
            }
        } catch (error: Exception) {
            if (error !is SocketException) {
                log("WARN", "client $method $path failed // ${error.message ?: error.javaClass.simpleName}")
            }
            recordRequest(method, path, 500, 0L)
        }
    }

    private fun route(
        method: String,
        path: String,
        headers: Map<String, String>,
        output: BufferedOutputStream
    ): RouteResult {
        val head = method == "HEAD"
        if (method != "GET" && method != "HEAD") {
            val body = "METHOD_NOT_ALLOWED".toByteArray(Charsets.UTF_8)
            writeResponse(output, 405, "Method Not Allowed", "text/plain; charset=utf-8", body, head = head)
            return RouteResult(405, 0L)
        }
        return when (path) {
            "/", "/index.html" -> {
                val body = receiverPage().toByteArray(Charsets.UTF_8)
                writeResponse(output, 200, "OK", "text/html; charset=utf-8", body, head = head)
                RouteResult(200, if (head) 0L else body.size.toLong())
            }

            "/health" -> {
                val body = healthJson().toByteArray(Charsets.UTF_8)
                writeResponse(output, 200, "OK", "application/json; charset=utf-8", body, head = head)
                RouteResult(200, if (head) 0L else body.size.toLong())
            }

            "/status" -> {
                val body = statusJson().toByteArray(Charsets.UTF_8)
                writeResponse(output, 200, "OK", "application/json; charset=utf-8", body, head = head)
                RouteResult(200, if (head) 0L else body.size.toLong())
            }

            "/media" -> serveMedia(output, headers, head)

            "/favicon.ico" -> {
                writeResponse(output, 204, "No Content", "text/plain; charset=utf-8", ByteArray(0), head = head)
                RouteResult(204, 0L)
            }

            else -> {
                val body = "NOT_FOUND".toByteArray(Charsets.UTF_8)
                writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", body, head = head)
                RouteResult(404, if (head) 0L else body.size.toLong())
            }
        }
    }

    private fun serveMedia(
        output: BufferedOutputStream,
        headers: Map<String, String>,
        head: Boolean
    ): RouteResult {
        val item = media
        if (item == null) {
            val body = "NO_MEDIA_SELECTED".toByteArray(Charsets.UTF_8)
            writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", body, head = head)
            return RouteResult(404, 0L)
        }
        val descriptor = runCatching {
            context.contentResolver.openFileDescriptor(Uri.parse(item.uri), "r")
        }.getOrNull()
        if (descriptor == null) {
            val body = "MEDIA_UNAVAILABLE".toByteArray(Charsets.UTF_8)
            writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", body, head = head)
            return RouteResult(404, 0L)
        }

        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
            val total = descriptor.statSize.takeIf { it > 0 } ?: item.sizeBytes
            var start = 0L
            var end = if (total > 0) total - 1 else 0L
            var partial = false
            val range = headers["range"]
            if (total > 0 && !range.isNullOrBlank() && range.startsWith("bytes=")) {
                val spec = range.removePrefix("bytes=").substringBefore(',').trim()
                val dash = spec.indexOf('-')
                if (dash >= 0) {
                    val first = spec.substring(0, dash).trim()
                    val second = spec.substring(dash + 1).trim()
                    if (first.isEmpty()) {
                        val suffix = second.toLongOrNull()
                        if (suffix != null && suffix > 0) {
                            start = (total - suffix).coerceAtLeast(0L)
                            end = total - 1
                            partial = true
                        }
                    } else {
                        start = first.toLongOrNull() ?: 0L
                        if (second.isNotEmpty()) {
                            end = (second.toLongOrNull() ?: end).coerceAtMost(total - 1)
                        }
                        partial = true
                    }
                }
            }
            if (total > 0 && (start < 0L || start >= total || start > end)) {
                val body = "RANGE_NOT_SATISFIABLE".toByteArray(Charsets.UTF_8)
                writeResponse(
                    output = output,
                    code = 416,
                    reason = "Range Not Satisfiable",
                    contentType = "text/plain; charset=utf-8",
                    body = body,
                    head = head,
                    extraHeaders = listOf("Content-Range" to "bytes */$total")
                )
                return RouteResult(416, 0L)
            }

            val length = if (total > 0) (end - start + 1).coerceAtLeast(0L) else 0L
            val header = buildString {
                append("HTTP/1.1 ")
                append(if (partial) "206 Partial Content" else "200 OK")
                append("\r\n")
                append("Content-Type: ${item.mimeType.ifBlank { "application/octet-stream" }}\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                if (total > 0) {
                    if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
                    append("Content-Length: $length\r\n")
                }
                append("Connection: close\r\n")
                append("Cache-Control: no-store\r\n")
                append("\r\n")
            }
            output.write(header.toByteArray(Charsets.US_ASCII))
            if (head) {
                return RouteResult(if (partial) 206 else 200, 0L)
            }
            var written = 0L
            if (total > 0) {
                input.channel.position(start)
                val buffer = ByteArray(64 * 1024)
                var remaining = length
                while (remaining > 0) {
                    val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    remaining -= read
                    written += read
                }
            } else {
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    written += read
                }
            }
            return RouteResult(if (partial) 206 else 200, written)
        }
    }

    private fun writeResponse(
        output: BufferedOutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
        head: Boolean,
        extraHeaders: List<Pair<String, String>> = emptyList()
    ) {
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            extraHeaders.forEach { (name, value) -> append("$name: $value\r\n") }
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n")
            append("Cache-Control: no-store\r\n")
            append("\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        if (!head) output.write(body)
    }

    private fun recordRequest(method: String, path: String, code: Int, bytes: Long) {
        requestCount.incrementAndGet()
        bytesServed.addAndGet(bytes)
        val entry = ServerRequestEntry(
            time = System.currentTimeMillis(),
            method = method,
            path = path,
            code = code,
            bytes = bytes
        )
        _requests.update { current ->
            val next = current + entry
            if (next.size > 80) next.takeLast(80) else next
        }
        _snapshot.update {
            it.copy(
                requests = requestCount.get(),
                bytesServed = bytesServed.get(),
                lastRequest = entry
            )
        }
        publishRunningState()
    }

    private fun probe(path: String, range: String? = null): Int {
        val port = runningPort
        if (port <= 0) return -1
        return runCatching {
            val connection = (URL("http://127.0.0.1:$port$path").openConnection() as HttpURLConnection)
            connection.connectTimeout = 1500
            connection.readTimeout = 2500
            connection.requestMethod = "GET"
            if (range != null) connection.setRequestProperty("Range", range)
            val code = connection.responseCode
            runCatching { connection.inputStream?.close() }
            connection.disconnect()
            code
        }.getOrDefault(-1)
    }

    private fun healthJson(): String {
        val snap = _snapshot.value
        return buildString {
            append("{\"ok\":true,\"app\":\"TermiCast\",")
            append("\"phase\":\"${snap.phase.name}\",")
            append("\"port\":$runningPort,")
            append("\"uptimeMs\":${snap.uptimeMs()},")
            append("\"requests\":${requestCount.get()},")
            append("\"bytesServed\":${bytesServed.get()},")
            append("\"clients\":${activeClients.get()},")
            append("\"media\":\"${escapeJson(media?.title.orEmpty())}\",")
            append("\"mediaMime\":\"${escapeJson(media?.mimeType.orEmpty())}\"}")
        }
    }

    private fun statusJson(): String {
        val snap = _snapshot.value
        return buildString {
            append("{\"ok\":true,\"app\":\"TermiCast\",\"version\":\"${BuildConfig.VERSION_NAME}\",")
            append("\"phase\":\"${snap.phase.name}\",")
            append("\"step\":\"${escapeJson(snap.step)}\",")
            append("\"ip\":\"${escapeJson(snap.ip.orEmpty())}\",")
            append("\"port\":${snap.port ?: 0},")
            append("\"uptimeMs\":${snap.uptimeMs()},")
            append("\"healthOk\":${snap.health?.ok == true},")
            append("\"healthLatencyMs\":${snap.health?.latencyMs ?: -1},")
            append("\"requests\":${requestCount.get()},")
            append("\"bytesServed\":${bytesServed.get()},")
            append("\"clients\":${activeClients.get()},")
            append("\"warnings\":[")
            snap.warnings.forEachIndexed { index, warning ->
                if (index > 0) append(',')
                append("\"${escapeJson(warning)}\"")
            }
            append("],")
            append("\"media\":\"${escapeJson(media?.title.orEmpty())}\",")
            append("\"mediaMime\":\"${escapeJson(media?.mimeType.orEmpty())}\"}")
        }
    }

    private fun receiverPage(): String {
        val item = media
        val title = escapeHtml(item?.title ?: "No media selected")
        val mime = escapeHtml(item?.mimeType ?: "video/mp4")
        return """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width,initial-scale=1">
              <meta name="theme-color" content="#030712">
              <title>TermiCast Receiver</title>
              <style>
                *{box-sizing:border-box}body{margin:0;min-height:100vh;display:grid;place-items:center;
                background:radial-gradient(circle at 20% 0%,#0b2a4a 0%,#030712 55%,#01040a 100%);
                color:#e8f1ff;font-family:"Cutive Mono",ui-monospace,monospace;padding:24px}
                main{width:min(920px,100%);border:1px solid #1d4ed8;border-radius:20px;padding:22px;
                background:rgba(13,30,58,.55);box-shadow:0 0 60px rgba(34,211,238,.12);backdrop-filter:blur(22px)}
                h1{margin:0 0 4px;font-size:20px;letter-spacing:.18em;color:#22d3ee}
                p{margin:0 0 16px;color:#8aa3c7;font-size:13px;word-break:break-word}
                video{width:100%;border-radius:14px;background:#000;outline:none}
                .hint{margin-top:14px;font-size:11px;color:#8aa3c7}
              </style>
            </head>
            <body>
              <main>
                <h1>TERMICAST // RECEIVER</h1>
                <p>$title · $mime</p>
                <video id="v" controls autoplay playsinline preload="metadata" src="/media"></video>
                <div class="hint">Served by TermiCast on your local network. Keep the phone app open.</div>
              </main>
              <script>
                const v=document.getElementById('v');
                v.addEventListener('error',()=>{document.querySelector('.hint').textContent='Playback failed. Try another codec or use DLNA.';});
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun log(level: String, message: String) {
        val entry = ServerLogEntry(System.currentTimeMillis(), level, message)
        _logs.update { current ->
            val next = current + entry
            if (next.size > 300) next.takeLast(300) else next
        }
    }

    private fun escapeHtml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun escapeJson(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
    }

    private data class RouteResult(val code: Int, val bytes: Long)
}
