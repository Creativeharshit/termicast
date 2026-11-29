package com.termicast.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val version: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val downloadUrl: String?,
    val publishedAt: String? = null,
    val assetSizeBytes: Long? = null
)

sealed interface UpdateResult {
    data class Newer(val info: UpdateInfo) : UpdateResult
    data class Current(val info: UpdateInfo) : UpdateResult
    data class NoRelease(val message: String) : UpdateResult
    data class Error(val message: String) : UpdateResult
}

object UpdateChecker {
    const val REPO = "Creativeharshit/termicast"
    const val REPO_URL = "https://github.com/$REPO"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"

    private const val CACHE_MS = 10 * 60 * 1000L
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .callTimeout(12, TimeUnit.SECONDS)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private var cachedResult: UpdateResult? = null
    private var cachedAt: Long = 0L
    private var cachedVersion: String? = null

    /**
     * Real update check against GitHub Releases. The result distinguishes a newer release,
     * an up-to-date release, a repository without releases and a real network/API failure.
     * Nothing is fabricated and no release is ever auto-installed.
     */
    suspend fun check(
        currentVersion: String,
        apiUrl: String = LATEST_RELEASE_API,
        force: Boolean = false
    ): UpdateResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cachedResult
        if (!force && cached != null && cachedVersion == currentVersion && now - cachedAt < CACHE_MS) {
            return@withContext cached
        }
        val result = performCheck(currentVersion, apiUrl)
        cachedResult = result
        cachedAt = now
        cachedVersion = currentVersion
        result
    }

    /** Compatibility helper for callers that only need a real newer release. */
    suspend fun checkLatest(
        currentVersion: String,
        apiUrl: String = LATEST_RELEASE_API
    ): UpdateInfo? = when (val result = check(currentVersion, apiUrl)) {
        is UpdateResult.Newer -> result.info
        else -> null
    }

    private fun performCheck(currentVersion: String, apiUrl: String): UpdateResult {
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "TermiCast/$currentVersion")
            .build()

        val response = runCatching { client.newCall(request).execute() }
            .getOrElse { error ->
                return UpdateResult.Error(
                    "Network error: ${error.message ?: error.javaClass.simpleName}"
                )
            }

        response.use {
            if (it.code == 404) {
                return UpdateResult.NoRelease("No GitHub release has been published yet.")
            }
            if (!it.isSuccessful) {
                return UpdateResult.Error("GitHub API returned HTTP ${it.code}.")
            }
            val body = it.body?.string().orEmpty()
            if (body.isBlank()) {
                return UpdateResult.Error("GitHub API returned an empty response.")
            }
            return parseRelease(body, currentVersion)
        }
    }

    private fun parseRelease(body: String, currentVersion: String): UpdateResult {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }
            .getOrElse { return UpdateResult.Error("GitHub release JSON could not be parsed.") }

        val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull
            ?.removePrefix("v")?.trim().orEmpty()
        if (tag.isBlank()) {
            return UpdateResult.Error("Latest release has no version tag.")
        }

        val title = root["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: "TermiCast $tag"
        val notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: REPO_URL
        val publishedAt = root["published_at"]?.jsonPrimitive?.contentOrNull

        val assets = root["assets"]?.jsonArray ?: JsonArray(emptyList())
        val apk = assets
            .mapNotNull { it as? JsonObject }
            .firstOrNull { asset ->
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val name = asset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                url.endsWith(".apk", ignoreCase = true) || name.endsWith(".apk", ignoreCase = true)
            }
        val downloadUrl = apk?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
        val assetSize = apk?.get("size")?.jsonPrimitive?.longOrNull

        val info = UpdateInfo(
            version = tag,
            title = title,
            notes = notes,
            htmlUrl = htmlUrl,
            downloadUrl = downloadUrl,
            publishedAt = publishedAt,
            assetSizeBytes = assetSize
        )
        return if (isNewerVersion(tag, currentVersion)) {
            UpdateResult.Newer(info)
        } else {
            UpdateResult.Current(info)
        }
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
