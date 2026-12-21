package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eduCorePrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "educore_ultra_prefs"
)

data class LocalPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val languageCode: String = "tr",
    val rememberMe: Boolean = true,
    val lastSyncedMillis: Long = 0L,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val LAST_SYNC = androidx.datastore.preferences.core.longPreferencesKey("last_sync_ms")
    }

    val preferencesFlow: Flow<LocalPreferences> = context.eduCorePrefsDataStore.data.map { prefs ->
        LocalPreferences(
            themePreference = ThemePreference.fromRaw(prefs[Keys.THEME]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            languageCode = prefs[Keys.LANGUAGE] ?: "tr",
            rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
            lastSyncedMillis = prefs[Keys.LAST_SYNC] ?: 0L,
        )
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.eduCorePrefsDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.eduCorePrefsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setLanguage(code: String) {
        context.eduCorePrefsDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setRememberMe(remember: Boolean) {
        context.eduCorePrefsDataStore.edit { it[Keys.REMEMBER_ME] = remember }
    }

    suspend fun markSynced(nowMs: Long = System.currentTimeMillis()) {
        context.eduCorePrefsDataStore.edit { it[Keys.LAST_SYNC] = nowMs }
    }
}
