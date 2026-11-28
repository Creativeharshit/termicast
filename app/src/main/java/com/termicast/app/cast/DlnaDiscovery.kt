package com.termicast.app.cast

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

class DlnaDiscovery(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _devices = MutableStateFlow<List<DlnaDevice>>(emptyList())
    val devices: StateFlow<List<DlnaDevice>> = _devices.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private var scanJob: Job? = null
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    fun scan() {
        if (_scanning.value) return
        scanJob?.cancel()
        scanJob = scope.launch {
            _scanning.value = true
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val lock = wifi?.createMulticastLock("termicast-dlna")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }
            val found = linkedMapOf<String, DlnaDevice>()
            try {
                DatagramSocket().use { socket ->
                    socket.soTimeout = 2200
                    // Real SSDP M-SEARCH. Query MediaRenderer AND ssdp:all because many renderers only answer the latter.
                    val address = InetAddress.getByName("239.255.255.250")
                    val searchTargets = listOf(
                        "urn:schemas-upnp-org:device:MediaRenderer:1",
                        "urn:schemas-upnp-org:service:AVTransport:1",
                        "ssdp:all"
                    )
                    repeat(3) {
                        searchTargets.forEach { target ->
                            val request = (
                                "M-SEARCH * HTTP/1.1\r\n" +
                                    "HOST: 239.255.255.250:1900\r\n" +
                                    "MAN: \"ssdp:discover\"\r\n" +
                                    "MX: 2\r\n" +
                                    "ST: $target\r\n" +
                                    "USER-AGENT: TermiCast/1.0 UPnP/1.1\r\n" +
                                    "\r\n"
                                ).toByteArray(Charsets.US_ASCII)
                            socket.send(DatagramPacket(request, request.size, address, 1900))
                        }
                        // repeat for UDP reliability.
                    }
                    val buffer = ByteArray(8192)
                    val deadline = System.currentTimeMillis() + 4500
                    while (System.currentTimeMillis() < deadline) {
                        try {
                            val packet = DatagramPacket(buffer, buffer.size)
                            socket.receive(packet)
                            val response = String(packet.data, 0, packet.length, Charsets.UTF_8)
                            val location = response.lineSequence()
                                .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
                                ?.substringAfter(':')
                                ?.trim()
                                ?: continue
                            if (found.containsKey(location)) continue
                            fetchDevice(location)?.let { device ->
                                found[location] = device
                                _devices.value = found.values.toList()
                            }
                        } catch (_: java.net.SocketTimeoutException) {
                            // keep waiting until deadline
                        }
                    }
                }
            } finally {
                runCatching { if (lock?.isHeld == true) lock.release() }
                _scanning.value = false
            }
        }
    }

    private suspend fun fetchDevice(location: String): DlnaDevice? = withContext(Dispatchers.IO) {
        runCatching {
            val request = okhttp3.Request.Builder().url(location).build()
            val xml = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.bytes()
            } ?: return@runCatching null
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val document = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml))
            val friendlyName = document.getElementsByTagName("friendlyName")
                .item(0)?.textContent?.trim()
            val modelName = document.getElementsByTagName("modelName")
                .item(0)?.textContent?.trim()
            val services = document.getElementsByTagName("service")
            var controlUrl: String? = null
            for (index in 0 until services.length) {
                val service = services.item(index) as? Element ?: continue
                val type = service.getElementsByTagName("serviceType")
                    .item(0)?.textContent.orEmpty()
                if (type.contains("AVTransport", ignoreCase = true)) {
                    controlUrl = service.getElementsByTagName("controlURL")
                        .item(0)?.textContent?.trim()
                    if (!controlUrl.isNullOrBlank()) break
                }
            }
            if (controlUrl.isNullOrBlank()) return@runCatching null
            val resolved = URI(location).resolve(controlUrl).toString()
            DlnaDevice(
                name = friendlyName?.takeIf { it.isNotBlank() }
                    ?: modelName?.takeIf { it.isNotBlank() }
                    ?: URI(location).host,
                model = modelName.orEmpty(),
                location = location,
                controlUrl = resolved
            )
        }.getOrNull()
    }
}
