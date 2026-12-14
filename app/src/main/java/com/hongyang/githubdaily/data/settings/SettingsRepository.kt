package com.hongyang.githubdaily.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastSuccessfulSync: Long? = null,
    val focusKeywords: String = "",
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dataStore = context.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                themeMode = preferences[Keys.THEME]
                    ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                    ?: ThemeMode.SYSTEM,
                lastSuccessfulSync = preferences[Keys.LAST_SYNC],
                focusKeywords = preferences[Keys.FOCUS_KEYWORDS].orEmpty(),
            )
        }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setTheme(themeMode: ThemeMode) {
        dataStore.edit { it[Keys.THEME] = themeMode.name }
    }

    suspend fun markSyncSuccess(timestamp: Long = System.currentTimeMillis()) {
        dataStore.edit { it[Keys.LAST_SYNC] = timestamp }
    }

    suspend fun setFocusKeywords(keywords: String) {
        dataStore.edit { it[Keys.FOCUS_KEYWORDS] = keywords.trim() }
    }

    suspend fun restore(settings: AppSettings) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME] = settings.themeMode.name
            preferences[Keys.FOCUS_KEYWORDS] = settings.focusKeywords
            if (settings.lastSuccessfulSync == null) {
                preferences.remove(Keys.LAST_SYNC)
            } else {
                preferences[Keys.LAST_SYNC] = settings.lastSuccessfulSync
            }
        }
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val LAST_SYNC = longPreferencesKey("last_successful_sync")
        val FOCUS_KEYWORDS = stringPreferencesKey("focus_keywords")
    }
}
