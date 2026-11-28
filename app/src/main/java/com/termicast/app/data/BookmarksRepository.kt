package com.termicast.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

class BookmarksRepository(
    private val dataStore: DataStore<Preferences>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private val key = stringPreferencesKey("bookmarks_json")

    private val _bookmarks = MutableStateFlow<Map<String, Long>>(emptyMap())
    val bookmarks: StateFlow<Map<String, Long>> = _bookmarks.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { throwable ->
                    if (throwable is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                    else throw throwable
                }
                .map { prefs -> decode(prefs[key]) }
                .collect { _bookmarks.value = it }
        }
    }

    fun set(uri: String, positionMs: Long) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[key]).toMutableMap()
                current[uri] = positionMs.coerceAtLeast(0L)
                prefs[key] = json.encodeToString(current)
            }
        }
    }

    fun remove(uri: String) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[key]).toMutableMap()
                current.remove(uri)
                prefs[key] = json.encodeToString(current)
            }
        }
    }

    fun clear() {
        scope.launch {
            dataStore.edit { prefs -> prefs[key] = "{}" }
        }
    }

    fun get(uri: String): Long? = _bookmarks.value[uri]

    private fun decode(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Long>>(raw)
        }.getOrDefault(emptyMap())
    }
}
