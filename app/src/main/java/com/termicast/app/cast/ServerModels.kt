package com.termicast.app.cast

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real server lifecycle phases. The UI must only show a phase when the matching
 * operation is actually running. See LocalCastServer.boot().
 */
enum class ServerPhase {
    STOPPED,
    INITIALIZING,
    STARTING,
    BINDING,
    VERIFYING,
    RUNNING,
    FAILED,
    STOPPING
}

data class ServerFailure(
    val code: String,
    val title: String,
    val reason: String,
    val component: String,
    val stage: String,
    val diagnostic: String,
    val fixSteps: List<String>,
    val autoFixable: Boolean,
    val logs: List<String> = emptyList()
)

data class ServerHealth(
    val ok: Boolean,
    val latencyMs: Long,
    val body: String,
    val checkedAt: Long = System.currentTimeMillis()
)

data class ServerLogEntry(
    val time: Long,
    val level: String,
    val message: String
) {
    fun line(): String {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(time))
        return "$stamp [$level] $message"
    }
}

data class ServerRequestEntry(
    val time: Long,
    val method: String,
    val path: String,
    val code: Int,
    val bytes: Long
) {
    fun line(): String {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(time))
        return "$stamp $method $path -> $code (${bytes} B)"
    }
}

data class ServerSnapshot(
    val phase: ServerPhase = ServerPhase.STOPPED,
    val step: String = "SERVER STOPPED",
    val stepIndex: Int = 0,
    val stepTotal: Int = 0,
    val ip: String? = null,
    val port: Int? = null,
    val startedAt: Long = 0L,
    val health: ServerHealth? = null,
    val failure: ServerFailure? = null,
    val warnings: List<String> = emptyList(),
    val requests: Long = 0L,
    val bytesServed: Long = 0L,
    val activeClients: Int = 0,
    val lastRequest: ServerRequestEntry? = null,
    val mediaTitle: String? = null,
    val mediaMime: String? = null
) {
    val running: Boolean get() = phase == ServerPhase.RUNNING

    fun uptimeMs(now: Long = System.currentTimeMillis()): Long {
        if (startedAt <= 0L) return 0L
        return (now - startedAt).coerceAtLeast(0L)
    }

    fun address(): String {
        val host = ip ?: return "not bound"
        val p = port ?: return host
        return "$host:$p"
    }
}

data class RepairResult(
    val success: Boolean,
    val message: String,
    val newPort: Int? = null
)
