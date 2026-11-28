package com.termicast.app.cast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class DlnaController {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun cast(
        device: DlnaDevice,
        mediaUrl: String,
        title: String,
        mimeType: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = didlLite(title, mediaUrl, mimeType)
            val setUri = soapEnvelope(
                action = "SetAVTransportURI",
                inner = """
                    <InstanceID>0</InstanceID>
                    <CurrentURI>${xmlEscape(mediaUrl)}</CurrentURI>
                    <CurrentURIMetaData>${xmlEscape(metadata)}</CurrentURIMetaData>
                """.trimIndent()
            )
            post(device, "SetAVTransportURI", setUri)
            val play = soapEnvelope(
                action = "Play",
                inner = "<InstanceID>0</InstanceID><Speed>1</Speed>"
            )
            post(device, "Play", play)
        }
    }

    suspend fun pause(device: DlnaDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            post(
                device,
                "Pause",
                soapEnvelope("Pause", "<InstanceID>0</InstanceID>")
            )
        }
    }

    suspend fun stop(device: DlnaDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            post(
                device,
                "Stop",
                soapEnvelope("Stop", "<InstanceID>0</InstanceID>")
            )
        }
    }

    private fun post(device: DlnaDevice, action: String, body: String) {
        val request = Request.Builder()
            .url(device.controlUrl)
            .header("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
            .header("Content-Type", "text/xml; charset=\"utf-8\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val payload = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("DLNA $action failed: HTTP ${response.code} ${payload.take(300)}")
            }
            // UPnP SOAP faults can arrive with HTTP 200; treat them as real failures, never fake success.
            if (payload.contains("<errorCode", ignoreCase = true) || payload.contains("UPnPError", ignoreCase = true) || payload.contains("<fault", ignoreCase = true)) {
                error("DLNA $action rejected by renderer: ${payload.take(300)}")
            }
        }
    }

    private fun soapEnvelope(action: String, inner: String): String {
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"
                s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <s:Body>
                <u:$action xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                  $inner
                </u:$action>
              </s:Body>
            </s:Envelope>
        """.trimIndent()
    }

    private fun didlLite(title: String, mediaUrl: String, mimeType: String): String {
        return """
            <DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/"
                xmlns:dc="http://purl.org/dc/elements/1.1/"
                xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/">
              <item id="1" parentID="0" restricted="1">
                <dc:title>${xmlEscape(title)}</dc:title>
                <upnp:class>${if (mimeType.startsWith("audio/", ignoreCase = true)) "object.item.audioItem.musicTrack" else "object.item.videoItem"}</upnp:class>
                <res protocolInfo="http-get:*:${xmlEscape(mimeType)}:*">${xmlEscape(mediaUrl)}</res>
              </item>
            </DIDL-Lite>
        """.trimIndent()
    }

    private fun xmlEscape(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
