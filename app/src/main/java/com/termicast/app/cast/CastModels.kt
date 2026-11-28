package com.termicast.app.cast

sealed interface CastServerState {
    data object Off : CastServerState
    data object Starting : CastServerState
    data class On(val ip: String, val port: Int, val clients: Int) : CastServerState
    data class Error(val message: String) : CastServerState
}

data class DlnaDevice(
    val name: String,
    val model: String,
    val location: String,
    val controlUrl: String
)

enum class CastBadge(val label: String) {
    READY("READY"),
    TRANSCODE("TRANSCODE"),
    UNSUPPORTED("UNSUPPORTED"),
    AUDIO_ONLY("AUDIO ONLY"),
    NO_DEVICE("NO DEVICE"),
    SYSTEM("SYSTEM"),
    UNAVAILABLE("UNAVAILABLE")
}

data class CastMethodInfo(
    val id: String,
    val name: String,
    val description: String,
    val badge: CastBadge,
    val enabled: Boolean
)
