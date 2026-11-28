package com.termicast.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class SettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val logoVariant = stringPreferencesKey("logo_variant")
        val animations = booleanPreferencesKey("animations")
        val gridView = booleanPreferencesKey("grid_view")
        val aiCloud = booleanPreferencesKey("ai_cloud")
        val aiBaseUrl = stringPreferencesKey("ai_base_url")
        val aiModel = stringPreferencesKey("ai_model")
        val aiApiKey = stringPreferencesKey("ai_api_key")
        val searchWindow = intPreferencesKey("search_window")
        val serverPort = intPreferencesKey("server_port")
        val includeHidden = booleanPreferencesKey("include_hidden")
        val fontScale = floatPreferencesKey("font_scale")
        val logoScale = floatPreferencesKey("logo_scale")
    }

    val settings: Flow<TermiSettings> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw throwable
        }
        .map { prefs ->
            TermiSettings(
                logoVariant = prefs[Keys.logoVariant] ?: "blue",
                animationsEnabled = prefs[Keys.animations] ?: true,
                gridView = prefs[Keys.gridView] ?: true,
                aiCloudEnabled = prefs[Keys.aiCloud] ?: false,
                aiBaseUrl = prefs[Keys.aiBaseUrl] ?: "https://api.openai.com/v1",
                aiModel = prefs[Keys.aiModel] ?: "gpt-4o-mini",
                aiApiKey = prefs[Keys.aiApiKey] ?: "",
                searchWindowSec = prefs[Keys.searchWindow] ?: 10,
                serverPort = prefs[Keys.serverPort] ?: 8765,
                includeHidden = prefs[Keys.includeHidden] ?: false,
                fontScale = (prefs[Keys.fontScale] ?: 1.25f).coerceIn(0.7f, 1.6f),
                logoScale = (prefs[Keys.logoScale] ?: 1f).coerceIn(0.6f, 2.0f)
            )
        }

    suspend fun setLogoVariant(value: String) = dataStore.edit { it[Keys.logoVariant] = value }

    suspend fun setAnimations(value: Boolean) = dataStore.edit { it[Keys.animations] = value }

    suspend fun setGridView(value: Boolean) = dataStore.edit { it[Keys.gridView] = value }

    suspend fun setAiCloud(value: Boolean) = dataStore.edit { it[Keys.aiCloud] = value }

    suspend fun setAiBaseUrl(value: String) = dataStore.edit { it[Keys.aiBaseUrl] = value }

    suspend fun setAiModel(value: String) = dataStore.edit { it[Keys.aiModel] = value }

    suspend fun setAiApiKey(value: String) = dataStore.edit { it[Keys.aiApiKey] = value }

    suspend fun setSearchWindow(value: Int) = dataStore.edit { it[Keys.searchWindow] = value }

    suspend fun setServerPort(value: Int) = dataStore.edit { it[Keys.serverPort] = value }

    suspend fun setIncludeHidden(value: Boolean) = dataStore.edit { it[Keys.includeHidden] = value }

    suspend fun setFontScale(value: Float) = dataStore.edit { it[Keys.fontScale] = value.coerceIn(0.7f, 1.6f) }

    suspend fun setLogoScale(value: Float) = dataStore.edit { it[Keys.logoScale] = value.coerceIn(0.6f, 2.0f) }
}
