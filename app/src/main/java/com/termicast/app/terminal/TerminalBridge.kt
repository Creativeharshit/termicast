package com.termicast.app.terminal

import com.termicast.app.cast.NetworkCastDevice
import com.termicast.app.cast.RepairResult
import com.termicast.app.cast.ServerLogEntry
import com.termicast.app.cast.ServerSnapshot
import com.termicast.app.data.TermiMedia
import com.termicast.app.player.PlayerUiState

/**
 * Connects the terminal interpreter to the real application services. No command
 * in TerminalScreen prints a hardcoded success message; every result is read from
 * these live sources.
 */
data class TerminalBridge(
    val serverSnapshot: () -> ServerSnapshot,
    val serverLogs: () -> List<ServerLogEntry>,
    val startServer: () -> Unit,
    val stopServer: () -> Unit,
    val restartServer: () -> Unit,
    val repairServer: suspend () -> RepairResult,
    val healthCheck: suspend () -> String,
    val scanCast: suspend () -> String,
    val castStatus: () -> String,
    val networkTargets: () -> List<NetworkCastDevice>,
    val library: () -> List<TermiMedia>,
    val refreshLibrary: suspend () -> String,
    val queue: () -> List<TermiMedia>,
    val player: () -> PlayerUiState,
    val diagnostics: suspend () -> String,
    val aiDiagnose: suspend () -> String,
    val aiRepair: suspend () -> String,
    val askAi: suspend (String) -> String
)
