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
import kotlin.random.Random

class QueueRepository(
    private val dataStore: DataStore<Preferences>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val queueKey = stringPreferencesKey("queue_json")

    private val _queue = MutableStateFlow<List<TermiMedia>>(emptyList())
    val queue: StateFlow<List<TermiMedia>> = _queue.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { throwable ->
                    if (throwable is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                    else throw throwable
                }
                .map { prefs -> decode(prefs[queueKey]) }
                .collect { _queue.value = it }
        }
    }

    fun add(media: TermiMedia) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[queueKey])
                if (current.none { it.uri == media.uri }) {
                    prefs[queueKey] = encode(current + media)
                }
            }
        }
    }

    fun addAll(items: List<TermiMedia>) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[queueKey]).toMutableList()
                items.forEach { media ->
                    if (current.none { it.uri == media.uri }) current += media
                }
                prefs[queueKey] = encode(current)
            }
        }
    }

    fun remove(uri: String) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[queueKey]).filterNot { it.uri == uri }
                prefs[queueKey] = encode(current)
            }
        }
    }

    fun move(from: Int, to: Int) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = decode(prefs[queueKey]).toMutableList()
                if (from in current.indices && to in current.indices) {
                    val item = current.removeAt(from)
                    current.add(to, item)
                    prefs[queueKey] = encode(current)
                }
            }
        }
    }

    fun clear() {
        scope.launch {
            dataStore.edit { prefs -> prefs[queueKey] = encode(emptyList()) }
        }
    }

    fun snapshot(): List<TermiMedia> = _queue.value

    fun next(currentUri: String, repeat: RepeatMode): TermiMedia? {
        val list = _queue.value
        if (list.isEmpty()) return null
        val index = list.indexOfFirst { it.uri == currentUri }
        return when (repeat) {
            RepeatMode.ONE -> list.getOrNull(index)
            RepeatMode.SHUFFLE -> {
                if (list.size <= 1) list.firstOrNull()
                else {
                    val candidates = list.filterNot { it.uri == currentUri }
                    candidates[Random.nextInt(candidates.size)]
                }
            }
            RepeatMode.ALL -> {
                if (index < 0) list.firstOrNull()
                else list[(index + 1) % list.size]
            }
            RepeatMode.ORDER, RepeatMode.STOP -> {
                if (index < 0) list.firstOrNull() else list.getOrNull(index + 1)
            }
        }
    }

    fun previous(currentUri: String, repeat: RepeatMode): TermiMedia? {
        val list = _queue.value
        if (list.isEmpty()) return null
        val index = list.indexOfFirst { it.uri == currentUri }
        return when (repeat) {
            RepeatMode.ONE -> list.getOrNull(index)
            RepeatMode.SHUFFLE -> next(currentUri, repeat)
            RepeatMode.ALL -> {
                if (index < 0) list.lastOrNull()
                else list[(index - 1 + list.size) % list.size]
            }
            RepeatMode.ORDER, RepeatMode.STOP -> {
                if (index <= 0) null else list.getOrNull(index - 1)
            }
        }
    }

    private fun decode(raw: String?): List<TermiMedia> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<TermiMedia>>(raw) }.getOrDefault(emptyList())
    }

    private fun encode(items: List<TermiMedia>): String = json.encodeToString(items)
}
