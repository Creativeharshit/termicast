package com.termicast.app.cast

sealed interface CastServerState {
    data object Off : CastServerState
    data object Starting : CastServerState
    data class On(
        val ip: String,
        val port: Int,
        val clients: Int,
        val uptimeMs: Long = 0L,
        val requests: Long = 0L,
        val bytesServed: Long = 0L,
        val healthOk: Boolean = false
    ) : CastServerState

    data class Error(
        val message: String,
        val code: String = "SERVER_ERROR"
    ) : CastServerState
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
    UNAVAILABLE("NOT BUILT")
}

data class CastMethodInfo(
    val id: String,
    val name: String,
    val description: String,
    val badge: CastBadge,
    val enabled: Boolean
)

enum class NetworkCastProtocol { ROKU_ECP, KODI_JSON_RPC, VLC_HTTP, AIRPLAY }

data class NetworkCastDevice(
    val name: String,
    val host: String,
    val port: Int,
    val protocol: NetworkCastProtocol,
    val description: String = "",
    val authUser: String = "",
    val authPassword: String = ""
) {
    val id: String get() = "${protocol.name}@$host:$port"
}
