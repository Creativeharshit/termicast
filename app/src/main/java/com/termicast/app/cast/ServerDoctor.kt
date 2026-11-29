package com.termicast.app.cast

import android.content.Context
import com.termicast.app.data.DeviceDiagnostics
import com.termicast.app.data.formatBytes
import com.termicast.app.data.formatDuration

/**
 * Deterministic fault analysis for the local server. It reads the real
 * ServerSnapshot (phase, bound address, health probe, failure) plus real device
 * state. No cloud model is involved and no fix is claimed before it is executed.
 */
object ServerDoctor {

    fun diagnose(context: Context, snapshot: ServerSnapshot): String = buildString {
        appendLine("TERMI DIAGNOSTICS // DETERMINISTIC ENGINE")
        appendLine("time: ${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())}")
        appendLine()
        appendLine("SERVER SNAPSHOT")
        appendLine("phase: ${snapshot.phase.name}")
        appendLine("step: ${snapshot.step}")
        appendLine("address: ${snapshot.address()}")
        appendLine("health: ${healthLabel(snapshot)}")
        appendLine("uptime: ${formatDuration(snapshot.uptimeMs())}")
        appendLine("requests: ${snapshot.requests} // bytes: ${formatBytes(snapshot.bytesServed)}")
        appendLine("active clients: ${snapshot.activeClients}")
        appendLine("media: ${snapshot.mediaTitle ?: "none selected"}")
        appendLine()

        val failure = snapshot.failure
        if (failure != null) {
            appendLine("FAULT FOUND")
            appendLine("code: ${failure.code}")
            appendLine("title: ${failure.title}")
            appendLine("reason: ${failure.reason}")
            appendLine("component: ${failure.component}")
            appendLine("stage: ${failure.stage}")
            appendLine("auto-fixable: ${failure.autoFixable}")
            appendLine("diagnostic: ${failure.diagnostic}")
            appendLine()
            appendLine("WHY")
            appendLine(why(failure))
            appendLine()
            appendLine("SAFE FIX STEPS")
            failure.fixSteps.forEachIndexed { index, step -> appendLine("${index + 1}. $step") }
            appendLine()
        } else if (snapshot.phase == ServerPhase.RUNNING) {
            appendLine("NO SERVER FAULT")
            appendLine("The socket is bound and /health answered over loopback.")
            if (snapshot.warnings.isNotEmpty()) {
                appendLine()
                appendLine("WARNINGS (real, non-fatal)")
                snapshot.warnings.forEach { appendLine("- $it") }
            }
            appendLine()
        } else {
            appendLine("NO SERVER FAULT RECORDED")
            appendLine("The server is ${snapshot.phase.name.lowercase()}. Start it to run health verification.")
            appendLine()
        }

        appendLine("DEVICE CHECKS")
        appendLine(DeviceDiagnostics.permissionSummary(context))
        appendLine(DeviceDiagnostics.storage(context).trimEnd())
        appendLine(DeviceDiagnostics.network(context).trimEnd())
    }

    fun why(failure: ServerFailure): String = when (failure.code) {
        "PORT_IN_USE" ->
            "Android allows only one listener per TCP port. The socket bind failed before TermiCast could accept any receiver request, so the app honestly reports FAILED instead of pretending to be online."

        "BIND_PERMISSION_DENIED" ->
            "The Android sandbox or a device policy blocked the local socket. No HTTP server can exist without a bound port, so retrying the same bind would only repeat the failure."

        "HEALTH_CHECK_FAILED" ->
            "The TCP socket accepted the bind, but the app's own /health request did not receive the expected JSON. That usually means a VPN/private-DNS layer or a stale socket is intercepting loopback traffic."

        "STORAGE_UNAVAILABLE" ->
            "TermiCast needs app-private storage for logs, settings and cache. Without it the server cannot keep reliable state."

        "INVALID_CONFIG" ->
            "The configured port is outside the valid TCP range, so the bind was rejected before it touched the network."

        "START_TIMEOUT" ->
            "The lifecycle did not reach a verified RUNNING state in time. TermiCast will not show a fake success screen; the real snapshot stays visible."

        else ->
            "The startup engine caught a real exception in ${failure.component}. The diagnostic below is the actual failure text captured at the ${failure.stage} stage."
    }

    fun healthLabel(snapshot: ServerSnapshot): String {
        val health = snapshot.health ?: return "not checked"
        return if (health.ok) "OK (${health.latencyMs} ms)" else "FAILED (${health.latencyMs} ms)"
    }
}
