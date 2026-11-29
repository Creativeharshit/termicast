package com.termicast.app.data

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class TermiMedia(
    val id: Long,
    val uri: String,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val isVideo: Boolean,
    val dateAdded: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val bucket: String = ""
) {
    val isAudio: Boolean get() = !isVideo

    val displayDuration: String get() = formatDuration(durationMs)

    val displaySize: String get() = formatBytes(sizeBytes)

    val resolution: String
        get() = if (width > 0 && height > 0) "${width}x${height}" else "unknown"

    val extension: String
        get() = title.substringAfterLast('.', "").lowercase(Locale.ROOT)
}

enum class RepeatMode(val label: String) {
    ORDER("Order"),
    ONE("Repeat one"),
    ALL("Repeat all"),
    SHUFFLE("Shuffle"),
    STOP("Stop")
}

data class TermiSettings(
    val logoVariant: String = "blue",
    val animationsEnabled: Boolean = true,
    val gridView: Boolean = true,
    val aiCloudEnabled: Boolean = false,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiModel: String = "gpt-4o-mini",
    val aiApiKey: String = "",
    val searchWindowSec: Int = 10,
    val serverPort: Int = 8765,
    val includeHidden: Boolean = false,
    val fontScale: Float = 1.4f,
    val logoScale: Float = 1f,
    val permissionsPromptDone: Boolean = false,
    val adminPinSet: Boolean = false,
    val adminAutoLockMinutes: Int = 10
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) {
        "${value.toLong()} ${units[unit]}"
    } else {
        String.format(Locale.US, "%.1f %s", value, units[unit])
    }
}
