package com.mindattic.rapidread.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rapidread_settings")

enum class ReaderTheme { SYSTEM, LIGHT, DARK }

data class ReaderSettings(
    val wpm: Int = 300,
    val chunkSize: Int = 1,
    val smartPacing: Boolean = true,
    val theme: ReaderTheme = ReaderTheme.SYSTEM,
) {
    companion object {
        /** Every competitor's range in the brief tops out at 1000 WPM; RapidRead matches it. */
        const val MIN_WPM = 100
        const val MAX_WPM = 1000
        const val MIN_CHUNK_SIZE = 1
        const val MAX_CHUNK_SIZE = 5
    }
}

/** Persists reader preferences with DataStore, so WPM/chunk-size/theme survive a restart. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val WPM = intPreferencesKey("wpm")
        val CHUNK_SIZE = intPreferencesKey("chunk_size")
        val SMART_PACING = booleanPreferencesKey("smart_pacing")
        val THEME = stringPreferencesKey("theme")
    }

    val settings: Flow<ReaderSettings> = context.dataStore.data.map { prefs ->
        ReaderSettings(
            wpm = prefs[Keys.WPM] ?: ReaderSettings().wpm,
            chunkSize = prefs[Keys.CHUNK_SIZE] ?: ReaderSettings().chunkSize,
            smartPacing = prefs[Keys.SMART_PACING] ?: ReaderSettings().smartPacing,
            theme = prefs[Keys.THEME]?.let { runCatching { ReaderTheme.valueOf(it) }.getOrNull() }
                ?: ReaderTheme.SYSTEM,
        )
    }

    suspend fun setWpm(wpm: Int) = context.dataStore.edit { it[Keys.WPM] = wpm }
    suspend fun setChunkSize(size: Int) = context.dataStore.edit { it[Keys.CHUNK_SIZE] = size }
    suspend fun setSmartPacing(enabled: Boolean) = context.dataStore.edit { it[Keys.SMART_PACING] = enabled }
    suspend fun setTheme(theme: ReaderTheme) = context.dataStore.edit { it[Keys.THEME] = theme.name }
}
