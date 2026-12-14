package com.mindattic.rapidread.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

private val Context.libraryDataStore by preferencesDataStore(name = "rapidread_library")

/** One saved text in the reader's library. Its body lives in a private file; this is its index entry. */
data class LibraryItem(
    val id: String,
    val title: String,
    /** The file URI or web URL it came from, or null for pasted/shared text. */
    val source: String?,
    val contentHash: String,
    val wordCount: Int,
    /** Index of the first word to show on reopen. */
    val wordPosition: Int,
    val createdAt: Long,
    val lastReadAt: Long,
) {
    val progress: Float get() = if (wordCount <= 0) 0f else (wordPosition.toFloat() / wordCount).coerceIn(0f, 1f)
    val isFinished: Boolean get() = wordCount > 0 && wordPosition >= wordCount - 1
}

/** Lifetime reading totals, shown on the Stats card. */
data class ReadingStats(val wordsRead: Long = 0, val millisRead: Long = 0, val sessions: Long = 0) {
    val averageWpm: Int get() = if (millisRead < 1000) 0 else (wordsRead * 60_000 / millisRead).toInt()
}

/**
 * Saves every text the reader opens (pasted, imported, shared or downloaded) with its reading
 * position, so it can be resumed from the library at the same word. Stored only on the device.
 */
class LibraryRepository(private val context: Context) {

    companion object {
        private val KEY_ITEMS = stringPreferencesKey("library_json")
        private val KEY_WORDS = longPreferencesKey("stats_words")
        private val KEY_MILLIS = longPreferencesKey("stats_millis")
        private val KEY_SESSIONS = longPreferencesKey("stats_sessions")
        const val MAX_ITEMS = 200
    }

    private val dir: File get() = File(context.filesDir, "library").apply { mkdirs() }

    val items: Flow<List<LibraryItem>> = context.libraryDataStore.data.map { prefs ->
        decode(prefs[KEY_ITEMS]).sortedByDescending { it.lastReadAt }
    }

    val stats: Flow<ReadingStats> = context.libraryDataStore.data.map { prefs ->
        ReadingStats(prefs[KEY_WORDS] ?: 0, prefs[KEY_MILLIS] ?: 0, prefs[KEY_SESSIONS] ?: 0)
    }

    /**
     * Saves [text] (or finds it already saved by its source or content) and returns its entry,
     * keeping any earlier reading position.
     */
    suspend fun save(text: String, title: String, source: String?, wordCount: Int): LibraryItem = withContext(Dispatchers.IO) {
        val hash = sha1(text)
        val now = System.currentTimeMillis()
        var result: LibraryItem? = null
        context.libraryDataStore.edit { prefs ->
            val list = decode(prefs[KEY_ITEMS]).toMutableList()
            val existing = list.firstOrNull { it.contentHash == hash }
                ?: list.firstOrNull { source != null && it.source == source }
            val item = if (existing != null) {
                list.remove(existing)
                val sameContent = existing.contentHash == hash
                existing.copy(
                    title = title.ifBlank { existing.title },
                    contentHash = hash,
                    wordCount = wordCount,
                    wordPosition = if (sameContent) existing.wordPosition.coerceIn(0, (wordCount - 1).coerceAtLeast(0)) else 0,
                    lastReadAt = now,
                )
            } else {
                LibraryItem(UUID.randomUUID().toString(), title.ifBlank { "Untitled" }, source, hash, wordCount, 0, now, now)
            }
            File(dir, "${item.id}.txt").writeText(text)
            list.add(0, item)
            // Trim the oldest entries past the cap, deleting their bodies too.
            val sorted = list.sortedByDescending { it.lastReadAt }
            sorted.drop(MAX_ITEMS).forEach { File(dir, "${it.id}.txt").delete() }
            prefs[KEY_ITEMS] = encode(sorted.take(MAX_ITEMS))
            result = item
        }
        result!!
    }

    suspend fun load(id: String): String? = withContext(Dispatchers.IO) {
        File(dir, "$id.txt").takeIf { it.exists() }?.readText()
    }

    suspend fun get(id: String): LibraryItem? = items.first().firstOrNull { it.id == id }

    suspend fun updatePosition(id: String, wordPosition: Int) {
        context.libraryDataStore.edit { prefs ->
            val list = decode(prefs[KEY_ITEMS])
            prefs[KEY_ITEMS] = encode(list.map { if (it.id == id) it.copy(wordPosition = wordPosition, lastReadAt = System.currentTimeMillis()) else it })
        }
    }

    suspend fun rename(id: String, title: String) {
        if (title.isBlank()) return
        context.libraryDataStore.edit { prefs ->
            prefs[KEY_ITEMS] = encode(decode(prefs[KEY_ITEMS]).map { if (it.id == id) it.copy(title = title.trim()) else it })
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        File(dir, "$id.txt").delete()
        context.libraryDataStore.edit { prefs ->
            prefs[KEY_ITEMS] = encode(decode(prefs[KEY_ITEMS]).filterNot { it.id == id })
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        dir.listFiles()?.forEach { it.delete() }
        context.libraryDataStore.edit { it.remove(KEY_ITEMS) }
    }

    suspend fun recordSession(words: Long, millis: Long) {
        if (words <= 0 || millis <= 0) return
        context.libraryDataStore.edit { prefs ->
            prefs[KEY_WORDS] = (prefs[KEY_WORDS] ?: 0) + words
            prefs[KEY_MILLIS] = (prefs[KEY_MILLIS] ?: 0) + millis
            prefs[KEY_SESSIONS] = (prefs[KEY_SESSIONS] ?: 0) + 1
        }
    }

    suspend fun resetStats() {
        context.libraryDataStore.edit { prefs ->
            prefs.remove(KEY_WORDS); prefs.remove(KEY_MILLIS); prefs.remove(KEY_SESSIONS)
        }
    }

    private fun sha1(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun decode(json: String?): List<LibraryItem> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                LibraryItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    source = o.optString("source").takeIf { it.isNotEmpty() },
                    contentHash = o.optString("hash"),
                    wordCount = o.optInt("words"),
                    wordPosition = o.optInt("pos"),
                    createdAt = o.optLong("created"),
                    lastReadAt = o.optLong("lastRead"),
                )
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    private fun encode(items: List<LibraryItem>): String {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id).put("title", it.title).put("source", it.source ?: "")
                    .put("hash", it.contentHash).put("words", it.wordCount).put("pos", it.wordPosition)
                    .put("created", it.createdAt).put("lastRead", it.lastReadAt),
            )
        }
        return array.toString()
    }
}
