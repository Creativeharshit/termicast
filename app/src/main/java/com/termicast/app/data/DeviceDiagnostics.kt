package com.termicast.app.data

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaCodecList
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.termicast.app.cast.ServerSnapshot
import java.util.Locale

/**
 * Real device diagnostics. Every value comes from Android APIs or /proc; nothing
 * here is simulated. Values that the OS does not expose are reported as unknown.
 */
object DeviceDiagnostics {

    fun fullReport(context: Context, server: ServerSnapshot): String = buildString {
        appendLine("TERMICAST // DEVICE DIAGNOSTICS")
        appendLine("generated: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(java.util.Date())}")
        appendLine()
        appendLine(device(context))
        appendLine()
        appendLine(runtime())
        appendLine()
        appendLine(storage(context))
        appendLine()
        appendLine(network(context))
        appendLine()
        appendLine(permissions(context))
        appendLine()
        appendLine(codecs())
        appendLine()
        appendLine(serverSummary(server))
    }

    fun device(context: Context): String {
        val metrics = context.resources.displayMetrics
        return buildString {
            appendLine("DEVICE")
            appendLine("model: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("device: ${Build.DEVICE} // product: ${Build.PRODUCT}")
            appendLine("android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("build: ${Build.ID}")
            appendLine("abis: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("screen: ${metrics.widthPixels}x${metrics.heightPixels} @ ${metrics.densityDpi} dpi")
        }
    }

    fun runtime(): String {
        val runtime = Runtime.getRuntime()
        val used = runtime.totalMemory() - runtime.freeMemory()
        val load = runCatching {
            java.io.File("/proc/loadavg").readText().trim()
        }.getOrDefault("unavailable")
        return buildString {
            appendLine("RUNTIME")
            appendLine("cores: ${runtime.availableProcessors()}")
            appendLine("heap: ${formatBytes(used)} used / ${formatBytes(runtime.maxMemory())} max")
            appendLine("loadavg: $load")
            appendLine("uptime: ${formatDuration(android.os.SystemClock.elapsedRealtime())}")
        }
    }

    fun storage(context: Context): String {
        val internal = runCatching {
            StatFs(context.filesDir.absolutePath).let {
                it.blockCountLong * it.blockSizeLong to it.availableBlocksLong * it.blockSizeLong
            }
        }.getOrNull()
        val external = runCatching {
            val dir = Environment.getExternalStorageDirectory()
            StatFs(dir.absolutePath).let {
                it.blockCountLong * it.blockSizeLong to it.availableBlocksLong * it.blockSizeLong
            }
        }.getOrNull()
        return buildString {
            appendLine("STORAGE")
            if (internal != null) {
                val (total, free) = internal
                appendLine("app-private: ${formatBytes(total - free)} used / ${formatBytes(total)} total")
                appendLine("app-private free: ${formatBytes(free)}")
            } else {
                appendLine("app-private: unavailable")
            }
            if (external != null) {
                val (total, free) = external
                appendLine("shared storage: ${formatBytes(total - free)} used / ${formatBytes(total)} total")
                appendLine("shared free: ${formatBytes(free)}")
            } else {
                appendLine("shared storage: unavailable")
            }
        }
    }

    fun network(context: Context): String {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val active = manager?.activeNetwork
        val caps = active?.let { manager?.getNetworkCapabilities(it) }
        val link = active?.let { manager?.getLinkProperties(it) }
        val transports = buildList {
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) add("WIFI")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) add("CELLULAR")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) add("ETHERNET")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) add("VPN")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) == true) add("BLUETOOTH")
        }.ifEmpty { listOf("NONE") }
        val addresses = link?.linkAddresses
            ?.mapNotNull { it.address.hostAddress }
            ?.filterNot { it.contains(':') }
            ?.joinToString(", ")
            .orEmpty()
        val lan = com.termicast.app.cast.NetworkUtils.localIpv4() ?: "unavailable"
        return buildString {
            appendLine("NETWORK")
            appendLine("active transports: ${transports.joinToString(", ")}")
            appendLine(
                "validated: ${caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true}"
            )
            appendLine("metered: ${manager?.isActiveNetworkMetered == true}")
            appendLine("interface: ${link?.interfaceName ?: "unknown"}")
            appendLine("local addresses: ${addresses.ifBlank { "unknown" }}")
            appendLine("LAN IPv4: $lan")
        }
    }

    fun permissions(context: Context): String {
        fun status(permission: String): String {
            return if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                "GRANTED"
            } else {
                "DENIED"
            }
        }
        val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            "video=${status(Manifest.permission.READ_MEDIA_VIDEO)} audio=${status(Manifest.permission.READ_MEDIA_AUDIO)}"
        } else {
            "storage=${status(Manifest.permission.READ_EXTERNAL_STORAGE)}"
        }
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            status(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            "not required below Android 13"
        }
        return buildString {
            appendLine("PERMISSIONS")
            appendLine("media: $media")
            appendLine("notifications: $notifications")
            appendLine("multicast: ${status(Manifest.permission.CHANGE_WIFI_MULTICAST_STATE)}")
            appendLine("network state: ${status(Manifest.permission.ACCESS_NETWORK_STATE)}")
        }
    }

    fun codecs(): String {
        return runCatching {
            val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            val video = linkedSetOf<String>()
            val audio = linkedSetOf<String>()
            var decoders = 0
            var encoders = 0
            infos.forEach { info ->
                if (info.isEncoder) encoders++ else decoders++
                runCatching {
                    info.supportedTypes.forEach { type ->
                        if (type.startsWith("video/")) video += type
                        if (type.startsWith("audio/")) audio += type
                    }
                }
            }
            buildString {
                appendLine("MEDIA CODECS")
                appendLine("codecs: ${infos.size} (${decoders} decoders / ${encoders} encoders)")
                appendLine("video: ${video.sorted().joinToString(", ").ifBlank { "none reported" }}")
                appendLine("audio: ${audio.sorted().joinToString(", ").ifBlank { "none reported" }}")
            }
        }.getOrElse { "MEDIA CODECS\nunavailable: ${it.message ?: "query failed"}\n" }
    }

    fun serverSummary(server: ServerSnapshot): String {
        val failure = server.failure
        return buildString {
            appendLine("SERVER")
            appendLine("phase: ${server.phase.name}")
            appendLine("step: ${server.step}")
            appendLine("address: ${server.address()}")
            appendLine("health: ${server.health?.let { if (it.ok) "OK (${it.latencyMs} ms)" else "FAILED (${it.latencyMs} ms)" } ?: "not checked"}")
            appendLine("uptime: ${formatDuration(server.uptimeMs())}")
            appendLine("requests: ${server.requests} // bytes: ${formatBytes(server.bytesServed)}")
            appendLine("active clients: ${server.activeClients}")
            if (server.warnings.isNotEmpty()) {
                appendLine("warnings:")
                server.warnings.forEach { appendLine("  - $it") }
            }
            if (failure != null) {
                appendLine("failure: ${failure.code} // ${failure.title}")
                appendLine("reason: ${failure.reason}")
                appendLine("component: ${failure.component}")
                appendLine("stage: ${failure.stage}")
            }
        }
    }

    fun permissionSummary(context: Context): String {
        val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        val notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return "media=${if (media) "GRANTED" else "DENIED"} // notifications=${if (notifications) "GRANTED" else "DENIED"}"
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0s"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }
}
