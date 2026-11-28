package com.termicast.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

class FavoritesRepository(
    private val dataStore: DataStore<Preferences>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val key = stringSetPreferencesKey("favorites")

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { throwable ->
                    if (throwable is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
                    else throw throwable
                }
                .map { prefs -> prefs[key] ?: emptySet() }
                .collect { _favorites.value = it }
        }
    }

    fun toggle(uri: String) {
        scope.launch {
            dataStore.edit { prefs ->
                val current = (prefs[key] ?: emptySet()).toMutableSet()
                if (!current.add(uri)) current.remove(uri)
                prefs[key] = current
            }
        }
    }

    fun clear() {
        scope.launch {
            dataStore.edit { prefs -> prefs[key] = emptySet() }
        }
    }

    fun isFavorite(uri: String): Boolean = _favorites.value.contains(uri)
}
