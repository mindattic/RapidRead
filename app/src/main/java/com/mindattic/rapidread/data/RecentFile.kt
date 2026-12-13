package com.mindattic.rapidread.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.recentFilesDataStore by preferencesDataStore(name = "rapidread_recent_files")

/** One file or URL the reader has opened before, newest first. */
data class RecentFile(
    val uri: String,
    val displayName: String,
    val mimeType: String?,
    val openedAt: Long,
)

/**
 * Keeps the last [MAX_RECENT] opened files/URLs, newest first, so reopening one is a tap on Home
 * instead of hunting through the system file picker again.
 */
class RecentFilesRepository(private val context: Context) {

    companion object {
        const val MAX_RECENT = 10
        private val KEY = stringPreferencesKey("recent_files_json")
    }

    val recentFiles: Flow<List<RecentFile>> = context.recentFilesDataStore.data.map { prefs ->
        decode(prefs[KEY])
    }

    suspend fun addRecent(uri: String, displayName: String, mimeType: String?) {
        context.recentFilesDataStore.edit { prefs ->
            val existing = decode(prefs[KEY]).filterNot { it.uri == uri }
            val updated = listOf(RecentFile(uri, displayName, mimeType, System.currentTimeMillis())) + existing
            prefs[KEY] = encode(updated.take(MAX_RECENT))
        }
    }

    suspend fun remove(uri: String) {
        context.recentFilesDataStore.edit { prefs ->
            prefs[KEY] = encode(decode(prefs[KEY]).filterNot { it.uri == uri })
        }
    }

    private fun decode(json: String?): List<RecentFile> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                RecentFile(
                    uri = obj.getString("uri"),
                    displayName = obj.getString("displayName"),
                    mimeType = obj.optString("mimeType").takeIf { it.isNotEmpty() },
                    openedAt = obj.getLong("openedAt"),
                )
            }
        } catch (e: org.json.JSONException) {
            emptyList()
        }
    }

    private fun encode(files: List<RecentFile>): String {
        val array = JSONArray()
        files.forEach { file ->
            array.put(
                JSONObject().apply {
                    put("uri", file.uri)
                    put("displayName", file.displayName)
                    put("mimeType", file.mimeType ?: "")
                    put("openedAt", file.openedAt)
                },
            )
        }
        return array.toString()
    }
}
