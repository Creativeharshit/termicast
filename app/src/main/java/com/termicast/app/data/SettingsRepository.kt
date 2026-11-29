package com.termicast.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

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
        val permissionsPromptDone = booleanPreferencesKey("permissions_prompt_done")
        val adminPinHash = stringPreferencesKey("admin_pin_hash")
        val adminPinSalt = stringPreferencesKey("admin_pin_salt")
        val adminAutoLockMinutes = intPreferencesKey("admin_auto_lock_minutes")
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
                fontScale = (prefs[Keys.fontScale] ?: 1.4f).coerceIn(0.9f, 1.8f),
                logoScale = (prefs[Keys.logoScale] ?: 1f).coerceIn(0.6f, 2.0f),
                permissionsPromptDone = prefs[Keys.permissionsPromptDone] ?: false,
                adminPinSet = !prefs[Keys.adminPinHash].isNullOrBlank(),
                adminAutoLockMinutes = (prefs[Keys.adminAutoLockMinutes] ?: 10).coerceIn(1, 60)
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

    suspend fun setFontScale(value: Float) = dataStore.edit { it[Keys.fontScale] = value.coerceIn(0.9f, 1.8f) }

    suspend fun setLogoScale(value: Float) = dataStore.edit { it[Keys.logoScale] = value.coerceIn(0.6f, 2.0f) }

    suspend fun setPermissionsPromptDone(value: Boolean) =
        dataStore.edit { it[Keys.permissionsPromptDone] = value }

    suspend fun setAdminAutoLockMinutes(value: Int) =
        dataStore.edit { it[Keys.adminAutoLockMinutes] = value.coerceIn(1, 60) }

    /**
     * Stores a salted PBKDF2 hash. There is no default PIN and no plaintext PIN
     * anywhere in DataStore.
     */
    suspend fun setAdminPin(pin: String): Boolean {
        if (pin.length !in 4..12 || pin.any { !it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = runCatching { hashPin(pin, salt) }.getOrNull() ?: return false
        dataStore.edit { prefs ->
            prefs[Keys.adminPinSalt] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[Keys.adminPinHash] = hash
        }
        return true
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        val prefs = dataStore.data.first()
        val salt = prefs[Keys.adminPinSalt]
            ?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() }
            ?: return false
        val expected = prefs[Keys.adminPinHash] ?: return false
        val actual = runCatching { hashPin(pin, salt) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            actual.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun clearAdminPin() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.adminPinHash)
            prefs.remove(Keys.adminPinSalt)
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            Base64.encodeToString(factory.generateSecret(spec).encoded, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }
}
