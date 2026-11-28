package com.termicast.app.cast

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.termicast.app.data.TermiMedia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

class LocalCastServer(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<CastServerState>(CastServerState.Off)
    val state: StateFlow<CastServerState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var media: TermiMedia? = null

    fun setMedia(item: TermiMedia?) {
        media = item
    }

    fun currentMedia(): TermiMedia? = media

    fun start(port: Int = 8765) {
        if (_state.value is CastServerState.On || _state.value is CastServerState.Starting) return
        _state.value = CastServerState.Starting
        serverJob = scope.launch {
            try {
                val socket = ServerSocket()
                socket.reuseAddress = true
                socket.bind(InetSocketAddress(port))
                serverSocket = socket
                _state.value = CastServerState.On(
                    ip = NetworkUtils.localIpv4() ?: "0.0.0.0",
                    port = port,
                    clients = 0
                )
                while (isActive) {
                    val client = socket.accept()
                    launch { handleClient(client) }
                }
            } catch (error: Exception) {
                if (isActive) {
                    _state.value = CastServerState.Error(error.message ?: "Could not start cast server")
                }
            }
        }
    }

    fun stop() {
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = CastServerState.Off
    }

    fun receiverUrl(): String? {
        val state = _state.value as? CastServerState.On ?: return null
        return "http://${state.ip}:${state.port}/"
    }

    fun mediaUrl(): String? {
        val state = _state.value as? CastServerState.On ?: return null
        return "http://${state.ip}:${state.port}/media"
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            runCatching {
                socket.soTimeout = 12_000
                val reader = socket.getInputStream().bufferedReader(Charsets.UTF_8)
                val requestLine = reader.readLine() ?: return
                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) break
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        headers[line.substring(0, separator).trim().lowercase()] =
                            line.substring(separator + 1).trim()
                    }
                }
                val path = requestLine.split(' ').getOrNull(1)?.substringBefore('?') ?: "/"
                val output = BufferedOutputStream(socket.getOutputStream())
                when {
                    path == "/" || path == "/index.html" -> serveReceiverPage(output)
                    path == "/media" -> serveMedia(output, headers)
                    path == "/health" -> {
                        val body = "{\"ok\":true,\"app\":\"TermiCast\"}".toByteArray(Charsets.UTF_8)
                        writeResponse(output, 200, "OK", "application/json; charset=utf-8", body)
                    }
                    else -> {
                        val body = "NOT_FOUND".toByteArray(Charsets.UTF_8)
                        writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", body)
                    }
                }
                output.flush()
            }
        }
    }

    private fun serveReceiverPage(output: BufferedOutputStream) {
        val item = media
        val title = escapeHtml(item?.title ?: "No media selected")
        val mime = escapeHtml(item?.mimeType ?: "video/mp4")
        val html = """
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
        """.trimIndent().toByteArray(Charsets.UTF_8)
        writeResponse(output, 200, "OK", "text/html; charset=utf-8", html)
    }

    private fun serveMedia(output: BufferedOutputStream, headers: Map<String, String>) {
        val item = media
        if (item == null) {
            writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", "NO_MEDIA_SELECTED".toByteArray())
            return
        }
        val uri = Uri.parse(item.uri)
        val descriptor = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")
        }.getOrNull()
        if (descriptor == null) {
            writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", "MEDIA_UNAVAILABLE".toByteArray())
            return
        }
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
            val total = descriptor.statSize.takeIf { it > 0 } ?: item.sizeBytes
            var start = 0L
            var end = if (total > 0) total - 1 else 0L
            var partial = false
            val range = headers["range"]
            if (!range.isNullOrBlank() && range.startsWith("bytes=")) {
                val spec = range.removePrefix("bytes=").split('-', limit = 2)
                start = spec.getOrNull(0)?.toLongOrNull() ?: 0L
                val requestedEnd = spec.getOrNull(1)?.toLongOrNull()
                if (requestedEnd != null && requestedEnd > 0) end = requestedEnd
                if (total > 0) end = end.coerceAtMost(total - 1)
                partial = true
            }
            if (total > 0 && start >= total) {
                writeResponse(output, 416, "Range Not Satisfiable", "text/plain; charset=utf-8", "RANGE_ERROR".toByteArray())
                return
            }
            val length = if (total > 0) (end - start + 1).coerceAtLeast(0) else 0L
            val header = buildString {
                append("HTTP/1.1 ")
                append(if (partial) "206 Partial Content" else "200 OK")
                append("\r\n")
                append("Content-Type: ${item.mimeType.ifBlank { "application/octet-stream" }}\r\n")
                append("Accept-Ranges: bytes\r\n")
                if (total > 0) {
                    if (partial) append("Content-Range: bytes $start-$end/$total\r\n")
                    append("Content-Length: $length\r\n")
                }
                append("Connection: close\r\n")
                append("Cache-Control: no-store\r\n")
                append("\r\n")
            }
            output.write(header.toByteArray(Charsets.US_ASCII))
            if (total > 0) {
                input.channel.position(start)
                val buffer = ByteArray(64 * 1024)
                var remaining = length
                while (remaining > 0) {
                    val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    remaining -= read
                }
            }
        }
    }

    private fun writeResponse(
        output: BufferedOutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: ByteArray
    ) {
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Connection: close\r\n")
            append("Cache-Control: no-store\r\n")
            append("\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        output.write(body)
    }

    private fun escapeHtml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
