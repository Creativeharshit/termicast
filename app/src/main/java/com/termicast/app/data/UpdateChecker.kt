package com.termicast.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val version: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val downloadUrl: String?
)

object UpdateChecker {
    const val REPO = "Creativeharshit/termicast"
    const val REPO_URL = "https://github.com/$REPO"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Real update check against GitHub Releases. Returns null when no newer real release exists,
     * network fails, or no release is published. Never fabricates an update.
     */
    suspend fun checkLatest(
        currentVersion: String,
        apiUrl: String = LATEST_RELEASE_API
    ): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "TermiCast/$currentVersion")
            .build()

        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            response.body?.string().orEmpty()
        }
        if (body.isBlank()) return@withContext null

        runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull
                ?.removePrefix("v")?.trim().orEmpty()
            if (tag.isEmpty() || !isNewerVersion(tag, currentVersion)) return@runCatching null

            val title = root["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "TermiCast $tag"
            val notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: REPO_URL

            val assets = root["assets"]?.jsonArray ?: JsonArray(emptyList())
            val downloadUrl = assets.firstOrNull { element ->
                val obj = element.jsonObject
                val url = obj["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                url.endsWith(".apk", ignoreCase = true) || name.endsWith(".apk", ignoreCase = true)
            }?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.contentOrNull

            UpdateInfo(
                version = tag,
                title = title,
                notes = notes,
                htmlUrl = htmlUrl,
                downloadUrl = downloadUrl
            )
        }.getOrNull()
    }

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val a = parseVersion(candidate)
        val b = parseVersion(current)
        val size = maxOf(a.size, b.size)
        for (index in 0 until size) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun parseVersion(value: String): List<Int> {
        return value
            .removePrefix("v")
            .trim()
            .split(".", "-", "+")
            .filter { it.isNotBlank() }
            .map { token ->
                token.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
    }
}
