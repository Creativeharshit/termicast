package com.termicast.app.ai

import com.termicast.app.data.TermiMedia
import com.termicast.app.data.TermiSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AiSource {
    OFFLINE,
    CLOUD
}

data class AiReply(
    val text: String,
    val source: AiSource,
    val command: String? = null
)

data class AiContext(
    val mediaCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val queueCount: Int,
    val currentTitle: String?,
    val recentTitles: List<String>,
    val serverUrl: String?,
    val dlnaCount: Int,
    val version: String = com.termicast.app.BuildConfig.VERSION_NAME
) {
    companion object {
        fun from(
            media: List<TermiMedia>,
            queueCount: Int,
            currentTitle: String?,
            serverUrl: String?,
            dlnaCount: Int
        ): AiContext {
            return AiContext(
                mediaCount = media.size,
                videoCount = media.count { it.isVideo },
                audioCount = media.count { it.isAudio },
                queueCount = queueCount,
                currentTitle = currentTitle,
                recentTitles = media.take(6).map { it.title },
                serverUrl = serverUrl,
                dlnaCount = dlnaCount
            )
        }
    }
}

class TermiAi {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun reply(
        prompt: String,
        context: AiContext,
        settings: TermiSettings
    ): AiReply {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            return AiReply("Kuch likhiye, main sun raha hoon.", AiSource.OFFLINE)
        }
        if (settings.aiCloudEnabled && settings.aiApiKey.isNotBlank()) {
            val cloud = runCatching { cloudReply(clean, context, settings) }
            if (cloud.isSuccess) {
                return AiReply(cloud.getOrThrow(), AiSource.CLOUD)
            }
            val offline = offlineReply(clean, context)
            val reason = cloud.exceptionOrNull()?.message ?: "unknown cloud error"
            return AiReply(
                "CLOUD LINK FAILED: $reason\n\nOffline engine se jawab:\n\n$offline",
                AiSource.OFFLINE
            )
        }
        return AiReply(offlineReply(clean, context), AiSource.OFFLINE)
    }

    private suspend fun cloudReply(
        prompt: String,
        context: AiContext,
        settings: TermiSettings
    ): String = withContext(Dispatchers.IO) {
        val base = settings.aiBaseUrl.trim().trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val payload = buildJsonObject {
            put("model", settings.aiModel.ifBlank { "gpt-4o-mini" })
            put("temperature", 0.5)
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", systemPrompt(context))
                        }
                    )
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                }
            )
        }
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${settings.aiApiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: ${body.take(220)}")
            }
            val root = json.parseToJsonElement(body).jsonObject
            val content = root["choices"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("message")
                ?.jsonObject
                ?.get("content")
                ?.jsonPrimitive
                ?.content
            content?.takeIf { it.isNotBlank() }
                ?: error("Cloud response had no message content")
        }
    }

    private fun systemPrompt(context: AiContext): String {
        return """
            You are Termi AI, the native copilot inside TermiCast: a native Android casting,
            media player and terminal app. Reply in Hinglish (Roman Hindi + English technical
            terms), concise and terminal-flavoured. Use ONLY the real context below. Never invent
            files, devices, users or cast sessions. Never claim to run commands or cast anything.
            Shell commands may be suggested as text only. Media is never uploaded. If a feature is
            scheduled for M2, say so honestly.

            REAL CONTEXT
            version: ${context.version}
            media_count: ${context.mediaCount}
            video_count: ${context.videoCount}
            audio_count: ${context.audioCount}
            queue_count: ${context.queueCount}
            now_playing: ${context.currentTitle ?: "nothing"}
            recent_titles: ${context.recentTitles.joinToString(" | ").ifBlank { "none" }}
            cast_server: ${context.serverUrl ?: "off"}
            dlna_renderers_found: ${context.dlnaCount}
        """.trimIndent()
    }

    private fun offlineReply(prompt: String, context: AiContext): String {
        val text = prompt.lowercase(Locale.ROOT)
        return when {
            containsAny(text, "hello", "hi ", "hey", "namaste", "namaskar", "salam") ->
                greeting(context)

            containsAny(text, "what can you do", "capabilit", "features", "kya kar", "madad", "help") ->
                capabilities(context)

            containsAny(text, "library", "media", "kitni video", "kitne video", "kitna media", "files") ->
                library(context)

            containsAny(text, "recommend", "suggest", "kya dekhu", "kya sunu", "boring", "watch") ->
                recommendation(context)

            containsAny(text, "cast", "dlna", "qr", "browser", "tv", "chromecast", "airplay") ->
                casting(context)

            containsAny(text, "terminal", "shell", "command", "cmd", "linux", "proot", "pty") ->
                terminalHelp()

            containsAny(text, "player", "video", "subtitle", "equalizer", "eq", "brightness", "night", "effect", "enhancer") ->
                playerHelp()

            containsAny(text, "queue", "playlist", "next episode", "repeat", "shuffle") ->
                queueHelp(context)

            containsAny(text, "privacy", "data", "upload", "cloud", "api key", "safe", "track") ->
                privacy()

            containsAny(text, "version", "who are you", "tum kaun", "termi ai", "about") ->
                about(context)

            containsAny(text, "storage", "space", "khali", "df", "disk") ->
                "STORAGE CHECK\n\nAap shell me ye safe commands chala sakte hain:\n\n$ df -h\n$ du -sh /sdcard/DCIM 2>/dev/null\n\nTermiCast khud media upload nahi karta. Library scan MediaStore se hota hai."

            else -> fallback(context)
        }
    }

    private fun greeting(context: AiContext): String {
        val now = context.currentTitle?.let { "Abhi player me: $it" } ?: "Abhi player khali hai."
        return "TERMI ONLINE // OFFLINE ENGINE\n\nNamaste. Main Termi hoon — aapka native cast, media aur shell copilot.\n$now\n\nTry: \"library batao\", \"cast kaise karu\", \"player tools\", ya \"recommend kuch\"."
    }

    private fun capabilities(context: AiContext): String {
        return """
            TERMI AI // CAPABILITIES

            01  MEDIA      Library scan, real MediaStore files, favorites, queue.
            02  PLAYER     Speed, subtitles, audio tracks, EQ, A-B repeat, sleep timer,
                           effects, mirror, PiP, screenshot, background playback.
            03  CAST       Browser QR receiver, real DLNA/UPnP renderers, Bluetooth handoff.
            04  SHELL      /system/bin/sh session inside the app. M1 me PTY/proot nahi hai.
            05  PRIVACY    Offline-first. Cloud AI opt-in. Media upload never.

            Real context: ${context.mediaCount} media items, ${context.queueCount} queue items, ${context.dlnaCount} DLNA renderers.
        """.trimIndent()
    }

    private fun library(context: AiContext): String {
        if (context.mediaCount == 0) {
            return "LIBRARY EMPTY\n\nAbhi MediaStore me koi readable video/audio nahi mila. Files tab kholiye, media permission dijiye, phir REFRESH dabaiye. Main demo files nahi dikhata."
        }
        val recent = context.recentTitles.joinToString("\n") { "  • $it" }
        return """
            LIBRARY // REAL MEDIASTORE

            total: ${context.mediaCount}
            video: ${context.videoCount}
            audio: ${context.audioCount}

            recent:
            $recent

            Player me kuch bhi kholne ke liye Files tab use kijiye.
        """.trimIndent()
    }

    private fun recommendation(context: AiContext): String {
        if (context.mediaCount == 0) {
            return "Recommendation ke liye pehle library chahiye. Files tab me permission deke REFRESH dabaiye — phir main aapke real files me se suggest karunga."
        }
        val picks = context.recentTitles.take(3)
        val lines = picks.mapIndexed { index, title ->
            "0${index + 1}  $title"
        }.joinToString("\n")
        val current = context.currentTitle?.let { "\n\nAbhi chal raha: $it" } ?: ""
        return "AAJ KE PICKS // FROM YOUR LIBRARY\n\n$lines$current\n\nYe aapke recent MediaStore items hain. Queue me add karke Player se open kijiye."
    }

    private fun casting(context: AiContext): String {
        val server = context.serverUrl ?: "OFF"
        return """
            CAST // M1 REAL PATHS

            BROWSER QR
            1. Cast tab kholiye.
            2. Server START kijiye.
            3. Same Wi-Fi par receiver browser me QR URL kholiye.
            4. Video /media stream se chalega.

            DLNA / UPnP
            1. Server ON rakhiye.
            2. SCAN NETWORK dabaiye (real SSDP M-SEARCH).
            3. Renderer list me CAST dabaiye.

            BLUETOOTH
            System share sheet se file handoff. A2DP audio route Android control karta hai.

            Current server: $server
            Renderers found: ${context.dlnaCount}

            Google Cast, AirPlay, Roku, Tizen, webOS, Fire TV etc. M2 me aayenge. Fake devices nahi dikhaye jate.
        """.trimIndent()
    }

    private fun terminalHelp(): String {
        return """
            TERMINAL // NATIVE SHELL

            M1 engine: /system/bin/sh via ProcessBuilder.
            PTY + proot Alpine/Debian M2 me aayega.
            Working directory: app private home.

            Safe commands:
            $ pwd
            $ ls -la
            $ uname -a
            $ getprop ro.product.model
            $ df -h
            $ ip addr

            Terminal me `ai <sawal>` likhkar mujhse poochh bhi sakte hain. Main commands auto-run nahi karta.
        """.trimIndent()
    }

    private fun playerHelp(): String {
        return """
            PLAYER // TOOL MAP

            PLAYBACK   speed, repeat, A-B repeat, sleep timer, PiP, background service.
            VIDEO      brightness, contrast, saturation, night tint, mirror, aspect ratio.
            AUDIO      volume, volume boost, 5-band EQ, audio track picker.
            TEXT       sidecar SRT/VTT subtitles, on/off.
            EXTRAS     screenshot, share, delete, bookmark, favorite, cast.
            ENHANCER   7 presets, LIVE preview current video, DEMO frame clearly labelled.

            Fullscreen button smooth landscape rotation karta hai. Back se portrait wapas.
        """.trimIndent()
    }

    private fun queueHelp(context: AiContext): String {
        return """
            QUEUE // PERSISTENT

            queue items: ${context.queueCount}
            now playing: ${context.currentTitle ?: "nothing"}

            Queue tab me reorder, remove, play all, repeat modes (Order / One / All / Shuffle / Stop).
            Episode files (S01E02 style) end hone par AI next-episode match karta hai.
            Queue DataStore me persist hoti hai, app restart ke baad bhi rehti hai.
        """.trimIndent()
    }

    private fun privacy(): String {
        return """
            PRIVACY // NATIVE ONLY

            • Library scan: MediaStore, on-device.
            • Queue / favorites / bookmarks: local DataStore.
            • Cast server: local Wi-Fi only, no cloud relay.
            • AI offline: rule engine, zero network.
            • AI cloud: opt-in, aapki API key, sirf text prompt. Media upload never.
            • API key local DataStore me hai (encrypted storage M2).

            No analytics SDK. No ads. No WebView UI.
        """.trimIndent()
    }

    private fun about(context: AiContext): String {
        return """
            TERMI AI // v${context.version}

            Native Kotlin + Jetpack Compose.
            Media3 ExoPlayer. Cutive Mono. GPLv3.
            Offline engine: rule-based, free, no key.
            Cloud: OpenAI-compatible endpoint, optional.

            Aapke paas ${context.mediaCount} media items hain. Main unhe upload nahi karta.
        """.trimIndent()
    }

    private fun fallback(context: AiContext): String {
        return """
            OFFLINE ENGINE // NO MATCH

            Main ye samajh nahi paya. Aap ye poochh sakte hain:
            • library / recommend
            • cast / DLNA / QR
            • player tools / effects
            • terminal commands
            • privacy / cloud AI

            Cloud model enable karne ke liye CONFIG > AI ENGINE me API key daaliye.
            Abhi library me ${context.mediaCount} items hain.
        """.trimIndent()
    }

    private fun containsAny(text: String, vararg needles: String): Boolean {
        return needles.any { text.contains(it) }
    }
}
