package com.termicast.app.cast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Real LAN control adapters. Devices must have their respective remote-control service enabled. */
class NetworkProtocolController {
    private val http = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(5000, TimeUnit.MILLISECONDS)
        .writeTimeout(5000, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    suspend fun identify(hostInput: String, username: String = "", password: String = ""): Result<NetworkCastDevice> = withContext(Dispatchers.IO) {
        runCatching {
            val host = normalizeHost(hostInput)
            // Roku ECP is normally exposed on TCP/8060. /query/device-info is a real ECP endpoint.
            request("http://$host:8060/query/device-info", username = username, password = password).use { response ->
                if (response.isSuccessful) return@runCatching NetworkCastDevice(
                    name = "Roku (${host})", host = host, port = 8060,
                    protocol = NetworkCastProtocol.ROKU_ECP, description = "Roku External Control Protocol", authUser = username, authPassword = password
                )
            }
            // Kodi JSON-RPC HTTP endpoint. Remote control over HTTP must be enabled in Kodi settings.
            val kodiBody = """{"jsonrpc":"2.0","id":1,"method":"JSONRPC.Ping"}"""
            request("http://$host:8080/jsonrpc", method = "POST", body = kodiBody, username = username, password = password).use { response ->
                if (response.isSuccessful && response.body?.string()?.contains("pong", true) == true) {
                    return@runCatching NetworkCastDevice(
                        name = "Kodi ($host)", host = host, port = 8080,
                        protocol = NetworkCastProtocol.KODI_JSON_RPC, description = "Kodi JSON-RPC over HTTP", authUser = username, authPassword = password
                    )
                }
            }
            // VLC HTTP interface status endpoint. VLC web interface must be enabled; auth may be required.
            request("http://$host:8080/requests/status.xml", username = username, password = password).use { response ->
                if (response.isSuccessful) {
                    return@runCatching NetworkCastDevice(
                        name = "VLC ($host)", host = host, port = 8080,
                        protocol = NetworkCastProtocol.VLC_HTTP, description = "VLC HTTP remote control", authUser = username, authPassword = password
                    )
                }
            }
            // AirPlay receivers expose real device info at /info on TCP/7000 (AirPlay v1 video).
            request("http://$host:7000/info", username = username, password = password).use { response ->
                if (response.isSuccessful) {
                    return@runCatching NetworkCastDevice(
                        name = "AirPlay ($host)", host = host, port = 7000,
                        protocol = NetworkCastProtocol.AIRPLAY, description = "AirPlay v1 video receiver", authUser = username, authPassword = password
                    )
                }
            }
            error("No supported Roku, Kodi, VLC or AirPlay control endpoint found at $host. Enable the device's network remote-control service and verify its port.")
        }
    }

    suspend fun cast(device: NetworkCastDevice, mediaUrl: String, title: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(mediaUrl.startsWith("http://") || mediaUrl.startsWith("https://")) { "Media URL must be an HTTP(S) URL" }
            when (device.protocol) {
                NetworkCastProtocol.ROKU_ECP -> {
                    // Roku Media Player channel (15985) accepts a reachable content URL.
                    val url = "http://${device.host}:${device.port}/launch/15985?contentID=${enc(mediaUrl)}&mediaType=movie"
                    request(url, method = "POST", username = device.authUser, password = device.authPassword).use { checkSuccess(it, "Roku ECP launch") }
                }
                NetworkCastProtocol.KODI_JSON_RPC -> {
                    val json = JSONObject().put("jsonrpc", "2.0").put("id", 1)
                        .put("method", "Player.Open")
                        .put("params", JSONObject().put("item", JSONObject().put("file", mediaUrl)))
                    request("http://${device.host}:${device.port}/jsonrpc", method = "POST", body = json.toString(), username = device.authUser, password = device.authPassword)
                        .use { response ->
                            checkSuccess(response, "Kodi JSON-RPC")
                            val payload = response.body?.string().orEmpty()
                            check(!payload.contains("\"error\"")) { "Kodi rejected Player.Open: $payload" }
                        }
                }
                NetworkCastProtocol.VLC_HTTP -> {
                    val url = "http://${device.host}:${device.port}/requests/status.xml?command=in_play&input=${enc(mediaUrl)}"
                    request(url, username = device.authUser, password = device.authPassword).use { response ->
                        if (response.code == 401) error("VLC requires its HTTP password. Configure it in VLC and use a credential-enabled adapter.")
                        checkSuccess(response, "VLC HTTP play")
                    }
                }
                NetworkCastProtocol.AIRPLAY -> {
                    // Real AirPlay v1 video: POST /play with a text/parameters body. Receiver pulls the URL itself.
                    val body = "Content-Location: $mediaUrl\r\nStart-Position: 0.0\r\n"
                    airPlayRequest(device, "/play", method = "POST", body = body).use { checkSuccess(it, "AirPlay play") }
                }
            }
        }
    }

    suspend fun pause(device: NetworkCastDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            when (device.protocol) {
                NetworkCastProtocol.ROKU_ECP -> request("http://${device.host}:${device.port}/keypress/Play", method = "POST", username = device.authUser, password = device.authPassword).use { checkSuccess(it, "Roku pause/play key") }
                NetworkCastProtocol.KODI_JSON_RPC -> {
                    val response = kodiResult(device, "Player.GetActivePlayers", JSONObject())
                    val players = response.optJSONArray("result")
                    val playerId = players?.optJSONObject(0)?.optInt("playerid", -1) ?: -1
                    check(playerId >= 0) { "Kodi has no active player to pause" }
                    kodi(device, "Player.PlayPause", JSONObject().put("playerid", playerId))
                }
                NetworkCastProtocol.VLC_HTTP -> request("http://${device.host}:${device.port}/requests/status.xml?command=pl_pause", username = device.authUser, password = device.authPassword).use { checkSuccess(it, "VLC pause") }
                NetworkCastProtocol.AIRPLAY -> airPlayRequest(device, "/rate?value=0.0", method = "POST").use { checkSuccess(it, "AirPlay pause") }
            }
        }
    }

    private fun kodi(device: NetworkCastDevice, method: String, params: JSONObject) {
        kodiResult(device, method, params)
    }

    private fun kodiResult(device: NetworkCastDevice, method: String, params: JSONObject): JSONObject {
        val body = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params)
        request("http://${device.host}:${device.port}/jsonrpc", method = "POST", body = body.toString(), username = device.authUser, password = device.authPassword).use { response ->
            checkSuccess(response, "Kodi $method")
            val payload = JSONObject(response.body?.string().orEmpty())
            check(!payload.has("error")) { "Kodi $method rejected: ${payload.optJSONObject("error")}" }
            return payload
        }
    }

    private fun airPlayRequest(device: NetworkCastDevice, path: String, method: String = "GET", body: String? = null): okhttp3.Response {
        val url = "http://${device.host}:${device.port}$path"
        val builder = Request.Builder().url(url).header("User-Agent", "TermiCast/1.0").header("X-Apple-ProtocolVersion", "1")
        if (device.authPassword.isNotEmpty()) builder.header("Authorization", Credentials.basic(device.authUser, device.authPassword))
        val emptyBody = "".toRequestBody("text/parameters; charset=utf-8".toMediaType())
        when (method.uppercase()) {
            "POST" -> builder.post((body ?: "").toRequestBody("text/parameters; charset=utf-8".toMediaType()))
            "PUT" -> builder.put((body ?: "").toRequestBody("text/parameters; charset=utf-8".toMediaType()))
            "GET" -> Unit
            else -> builder.method(method.uppercase(), body?.toRequestBody("text/parameters; charset=utf-8".toMediaType()) ?: emptyBody)
        }
        return http.newCall(builder.build()).execute()
    }

    private fun request(url: String, method: String = "GET", body: String? = null, username: String? = null, password: String? = null): okhttp3.Response {
        val builder = Request.Builder().url(url)
        if (password != null && password.isNotEmpty()) builder.header("Authorization", Credentials.basic(username.orEmpty(), password))
        if (method == "POST") builder.post((body ?: "").toRequestBody("application/json; charset=utf-8".toMediaType()))
        return http.newCall(builder.build()).execute()
    }

    private fun checkSuccess(response: okhttp3.Response, label: String) {
        if (!response.isSuccessful) error("$label failed: HTTP ${response.code}")
    }

    private fun normalizeHost(input: String): String {
        val raw = input.trim().removePrefix("http://").removePrefix("https://").substringBefore('/').substringBefore(':')
        require(raw.isNotBlank()) { "Enter a device IP address or hostname" }
        require(raw.matches(Regex("[A-Za-z0-9.-]{1,253}"))) { "Invalid host name or IP address" }
        return raw
    }

    private fun enc(value: String): String = java.net.URLEncoder.encode(value, Charsets.UTF_8.name())
}
