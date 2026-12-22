package com.mindattic.rapidread.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mindattic.rapidread.data.LibraryItem
import com.mindattic.rapidread.data.LibraryRepository
import com.mindattic.rapidread.data.ReaderSettings
import com.mindattic.rapidread.data.RecentFilesRepository
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.engine.Chapter
import com.mindattic.rapidread.engine.Chapters
import com.mindattic.rapidread.engine.Chunk
import com.mindattic.rapidread.engine.Chunker
import com.mindattic.rapidread.engine.PacingOptions
import com.mindattic.rapidread.importer.ImportResult
import com.mindattic.rapidread.importer.TextImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUiState(
    val words: List<String> = emptyList(),
    val paragraphEnds: Set<Int> = emptySet(),
    val chunks: List<Chunk> = emptyList(),
    /** The document's chapters, or empty when it has no headings to split it by. */
    val chapters: List<Chapter> = emptyList(),
    val position: Int = 0,
    val isPlaying: Boolean = false,
    /** Seconds left in the pre-play countdown, or 0 when none is running. */
    val countdown: Int = 0,
    val settings: ReaderSettings = ReaderSettings(),
    val title: String = "",
    val libraryId: String? = null,
    /** True while a file or link is being read in. */
    val importing: Boolean = false,
    /** Words actually read and time spent in this reading session, for the finish summary. */
    val sessionWords: Int = 0,
    val sessionMillis: Long = 0,
) {
    val currentChunk: Chunk? get() = chunks.getOrNull(position)
    val currentWordIndex: Int get() = currentChunk?.startWord ?: 0
    val progress: Float get() = if (chunks.isEmpty()) 0f else (position + 1).toFloat() / chunks.size
    val isFinished: Boolean get() = chunks.isNotEmpty() && position >= chunks.size - 1
    val secondsRemaining: Int get() = secondsUntil(words.size)

    /** Index into [chapters] of the chapter being read, or -1 when there are none. */
    val chapterIndex: Int get() = Chapters.indexAt(chapters, currentWordIndex)
    val currentChapter: Chapter? get() = chapters.getOrNull(chapterIndex)

    /** Reading time from the current word to [endWord] at the current speed. */
    fun secondsUntil(endWord: Int): Int {
        val remainingWords = (endWord - currentWordIndex - (currentChunk?.words?.size ?: 0)).coerceAtLeast(0)
        return (remainingWords * 60f / settings.wpm).toInt()
    }
    val sessionWpm: Int get() = if (sessionMillis < 1000) 0 else (sessionWords * 60_000L / sessionMillis).toInt()
}

/**
 * Owns everything the reader does: opening texts (pasted, imported, shared, from the library),
 * RSVP playback with countdown/ramp-up/pacing, navigation, and saving position and stats.
 */
class ReaderViewModel(
    application: Application,
    private val settingsRepository: SettingsRepository,
) : AndroidViewModel(application) {

    val library = LibraryRepository(application)
    val recentFiles = RecentFilesRepository(application)

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** One-off messages for a snackbar (import errors and the like). */
    val messages: SharedFlow<String> = _messages

    private val _opened = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Fires when a document has been opened and the reader should be shown. */
    val opened: SharedFlow<Unit> = _opened

    private var playbackJob: Job? = null
    private var playStartedAt = 0L
    private var playStartWord = 0
    private var hasPlayedSinceLoad = false

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                val previous = _uiState.value.settings
                _uiState.update { it.copy(settings = settings) }
                if (settings.chunkSize != previous.chunkSize) rechunk(settings.chunkSize)
            }
        }
    }

    // ---- Opening texts ---------------------------------------------------------------------

    /** Opens [text], saving it in the library (resuming its old position if it was read before). */
    fun openText(text: String, title: String? = null, source: String? = null) {
        if (text.isBlank()) {
            _messages.tryEmit("There's no text to read.")
            return
        }
        viewModelScope.launch {
            val doc = withContext(Dispatchers.Default) { Chunker.tokenizeDocument(text) }
            val name = title?.takeIf { it.isNotBlank() } ?: defaultTitle(doc.words)
            val item = library.save(text, name, source, doc.words.size)
            load(text, item)
        }
    }

    fun openLibraryItem(item: LibraryItem) {
        viewModelScope.launch {
            val text = library.load(item.id)
            if (text == null) {
                _messages.tryEmit("That saved text could not be found.")
                library.delete(item.id)
                return@launch
            }
            library.updatePosition(item.id, item.wordPosition)
            load(text, item)
        }
    }

    fun importFile(uri: Uri, persistPermission: Boolean = true) {
        val context = getApplication<Application>()
        if (persistPermission) {
            // Keeps the read grant across restarts, so the file can be reopened from Recent files.
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        runImport {
            val result = TextImporter.import(context, uri)
            if (result is ImportResult.Success) {
                val name = TextImporter.displayName(context, uri)
                recentFiles.addRecent(uri.toString(), name, context.contentResolver.getType(uri))
                openText(result.text, result.title?.takeIf { it.isNotBlank() } ?: name.substringBeforeLast('.'), uri.toString())
            }
            result
        }
    }

    fun importUrl(url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
            _messages.tryEmit("Links must start with http:// or https://")
            return
        }
        runImport {
            val result = TextImporter.importFromUrl(getApplication(), trimmed)
            if (result is ImportResult.Success) {
                // Untitled downloads are named after their file ("report" for .../report.pdf), else the site.
                val parsed = Uri.parse(trimmed)
                val fileName = parsed.lastPathSegment?.takeIf { it.contains('.') }?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                val name = result.title?.takeIf { it.isNotBlank() } ?: fileName ?: parsed.host ?: trimmed
                recentFiles.addRecent(trimmed, name, null)
                openText(result.text, name, trimmed)
            }
            result
        }
    }

    /** Text shared or selected in another app: a bare link is downloaded, anything else is read as-is. */
    fun openSharedText(text: String, subject: String?) {
        val trimmed = text.trim()
        val singleLink = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
        if (singleLink.matches(trimmed)) {
            importUrl(trimmed)
        } else {
            openText(trimmed, subject)
        }
    }

    private fun runImport(block: suspend () -> ImportResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(importing = true) }
            val result = try {
                block()
            } catch (e: Exception) {
                ImportResult.Failure(e.message ?: "Could not open that.")
            }
            _uiState.update { it.copy(importing = false) }
            when (result) {
                is ImportResult.Success -> Unit
                is ImportResult.Unsupported -> _messages.tryEmit("That file type (${result.mimeType ?: "unknown"}) isn't supported.")
                is ImportResult.Failure -> _messages.tryEmit(result.message)
            }
        }
    }

    private suspend fun load(text: String, item: LibraryItem) {
        pause()
        val chunkSize = _uiState.value.settings.chunkSize
        // A whole book takes long enough to split up that it must stay off the main thread.
        val (doc, chunks, chapters) = withContext(Dispatchers.Default) {
            val doc = Chunker.tokenizeDocument(text)
            val chapters = Chapters.detect(text)
            // A chunk never runs into the next chapter, so moving to a chapter always lands inside it.
            val ends = doc.paragraphEnds + chapters.map { it.startWord - 1 }
            Triple(doc.copy(paragraphEnds = ends), Chunker.chunk(doc.words, chunkSize, ends), chapters)
        }
        pause()
        val resumeAt = if (item.isFinished) 0 else item.wordPosition
        _uiState.update {
            it.copy(
                words = doc.words,
                paragraphEnds = doc.paragraphEnds,
                chunks = chunks,
                chapters = chapters,
                position = chunkIndexForWord(chunks, resumeAt),
                title = item.title,
                libraryId = item.id,
                sessionWords = 0,
                sessionMillis = 0,
            )
        }
        hasPlayedSinceLoad = false
        // The chunk size may have changed while the text was being split up.
        _uiState.value.settings.chunkSize.let { if (it != chunkSize) rechunk(it) }
        _opened.tryEmit(Unit)
    }

    /** Kept for callers that pass raw text without a library entry (and for previews). */
    fun loadText(text: String) = openText(text)

    // ---- Playback --------------------------------------------------------------------------

    fun play() {
        val start = _uiState.value
        if (start.chunks.isEmpty() || start.isPlaying || start.countdown > 0) return
        if (start.isFinished) {
            _uiState.update { it.copy(position = 0) }
        } else if (hasPlayedSinceLoad && start.settings.rewindOnResume > 0) {
            seekToWord(start.currentWordIndex - start.settings.rewindOnResume)
        }
        hasPlayedSinceLoad = true
        playbackJob = viewModelScope.launch {
            val countdown = _uiState.value.settings.countdownSeconds
            for (s in countdown downTo 1) {
                _uiState.update { it.copy(countdown = s) }
                delay(1000)
            }
            _uiState.update { it.copy(countdown = 0, isPlaying = true) }
            playStartedAt = System.currentTimeMillis()
            playStartWord = _uiState.value.currentWordIndex
            var wordsSinceStart = 0
            while (true) {
                val state = _uiState.value
                val chunk = state.currentChunk ?: break
                val s = state.settings
                val ramp = if (s.rampUp) Chunker.rampFactor(wordsSinceStart) else 1.0
                val effectiveWpm = (s.wpm * ramp).toInt().coerceAtLeast(ReaderSettings.MIN_WPM / 2)
                val options = PacingOptions(s.smartPacing, s.stopwordQuickening, s.paragraphPause)
                delay(Chunker.holdTimeMs(chunk, effectiveWpm, options))
                wordsSinceStart += chunk.words.size
                val next = _uiState.value
                if (!next.isPlaying) break
                if (next.isFinished) {
                    finishSession(endWord = next.words.size)
                    _uiState.update { it.copy(isPlaying = false) }
                    savePosition(next.words.size - 1)
                    break
                }
                _uiState.update { it.copy(position = it.position + 1) }
            }
        }
    }

    fun pause() {
        val wasPlaying = _uiState.value.isPlaying
        playbackJob?.cancel()
        playbackJob = null
        _uiState.update { it.copy(isPlaying = false, countdown = 0) }
        if (wasPlaying) {
            finishSession(endWord = _uiState.value.currentWordIndex)
            savePosition(_uiState.value.currentWordIndex)
        }
    }

    fun togglePlayPause() = if (_uiState.value.isPlaying || _uiState.value.countdown > 0) pause() else play()

    /** Called when the reader screen leaves the foreground. */
    fun onReaderHidden() {
        pause()
        savePosition(_uiState.value.currentWordIndex)
    }

    private fun finishSession(endWord: Int) {
        val words = (endWord - playStartWord).coerceAtLeast(0)
        val millis = (System.currentTimeMillis() - playStartedAt).coerceAtLeast(0)
        if (words <= 0 || playStartedAt == 0L) return
        playStartedAt = 0L
        _uiState.update { it.copy(sessionWords = it.sessionWords + words, sessionMillis = it.sessionMillis + millis) }
        viewModelScope.launch { library.recordSession(words.toLong(), millis) }
    }

    private fun savePosition(wordIndex: Int) {
        val id = _uiState.value.libraryId ?: return
        viewModelScope.launch { library.updatePosition(id, wordIndex.coerceAtLeast(0)) }
    }

    // ---- Navigation ------------------------------------------------------------------------

    fun seekTo(position: Int) {
        val clamped = position.coerceIn(0, (_uiState.value.chunks.size - 1).coerceAtLeast(0))
        _uiState.update { it.copy(position = clamped) }
        if (!_uiState.value.isPlaying) savePosition(_uiState.value.currentWordIndex)
    }

    fun seekToWord(wordIndex: Int) {
        val chunks = _uiState.value.chunks
        if (chunks.isEmpty()) return
        seekTo(chunkIndexForWord(chunks, wordIndex))
    }

    /** Moves to the start of chapter [index]. */
    fun seekToChapter(index: Int) {
        val chapter = _uiState.value.chapters.getOrNull(index) ?: return
        seekToWord(chapter.startWord)
    }

    /** Back to the start of this chapter, or to the previous one when already at its start. */
    fun previousChapter() {
        val s = _uiState.value
        val chapter = s.currentChapter ?: return
        val nearStart = s.currentWordIndex - chapter.startWord <= CHAPTER_START_WORDS
        seekToChapter(if (nearStart) (s.chapterIndex - 1).coerceAtLeast(0) else s.chapterIndex)
    }

    fun nextChapter() = seekToChapter(_uiState.value.chapterIndex + 1)

    fun rewindWords(count: Int) = seekToWord(_uiState.value.currentWordIndex - count)
    fun skipForwardWords(count: Int) = seekToWord(_uiState.value.currentWordIndex + count)
    fun stepBack() = seekTo(_uiState.value.position - 1)
    fun stepForward() = seekTo(_uiState.value.position + 1)

    fun previousSentence() {
        val s = _uiState.value
        seekToWord(Chunker.previousSentenceStart(s.words, s.currentWordIndex))
    }

    fun nextSentence() {
        val s = _uiState.value
        seekToWord(Chunker.nextSentenceStart(s.words, s.currentWordIndex))
    }

    fun restart() = seekTo(0)

    // ---- Settings --------------------------------------------------------------------------

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun resetSettings() = viewModelScope.launch { settingsRepository.reset() }

    fun setWpm(wpm: Int) = updateSettings { it.copy(wpm = wpm.coerceIn(ReaderSettings.MIN_WPM, ReaderSettings.MAX_WPM)) }
    fun changeWpm(delta: Int) = setWpm(_uiState.value.settings.wpm + delta)
    fun setChunkSize(size: Int) = updateSettings {
        it.copy(chunkSize = size.coerceIn(ReaderSettings.MIN_CHUNK_SIZE, ReaderSettings.MAX_CHUNK_SIZE))
    }
    fun setSmartPacing(enabled: Boolean) = updateSettings { it.copy(smartPacing = enabled) }

    /** Re-chunk the already-loaded text at a new size, keeping the same word on screen. */
    private fun rechunk(size: Int) {
        val state = _uiState.value
        if (state.words.isEmpty()) return
        val word = state.currentWordIndex
        val newChunks = Chunker.chunk(state.words, size, state.paragraphEnds)
        _uiState.update { it.copy(chunks = newChunks, position = chunkIndexForWord(newChunks, word)) }
    }

    // ---- Library / stats -------------------------------------------------------------------

    fun deleteLibraryItem(id: String) = viewModelScope.launch {
        library.delete(id)
        if (_uiState.value.libraryId == id) _uiState.update { it.copy(libraryId = null) }
    }

    fun renameLibraryItem(id: String, title: String) = viewModelScope.launch {
        library.rename(id, title)
        if (_uiState.value.libraryId == id) _uiState.update { it.copy(title = title.trim()) }
    }

    fun clearLibrary() = viewModelScope.launch {
        library.clear()
        _uiState.update { it.copy(libraryId = null) }
    }

    fun resetStats() = viewModelScope.launch { library.resetStats() }

    fun removeRecent(uri: String) = viewModelScope.launch { recentFiles.remove(uri) }

    /** Reopens a recent file or link. */
    fun reopenRecent(uri: String) {
        if (uri.startsWith("http://", true) || uri.startsWith("https://", true)) {
            importUrl(uri)
            return
        }
        viewModelScope.launch {
            // Prefer the library copy (works even if the original file moved or its grant expired).
            val saved = library.items.first().firstOrNull { it.source == uri }
            if (saved != null && library.load(saved.id) != null) openLibraryItem(saved) else importFile(Uri.parse(uri), persistPermission = false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
    }

    private fun chunkIndexForWord(chunks: List<Chunk>, wordIndex: Int): Int {
        if (chunks.isEmpty()) return 0
        val w = wordIndex.coerceAtLeast(0)
        // Binary search for the last chunk starting at or before the word.
        var lo = 0
        var hi = chunks.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (chunks[mid].startWord <= w) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun defaultTitle(words: List<String>): String =
        words.take(6).joinToString(" ").let { if (words.size > 6) "$it…" else it }.ifBlank { "Untitled" }

    private companion object {
        /** Within this many words of a chapter's start, "previous chapter" goes to the one before. */
        const val CHAPTER_START_WORDS = 10
    }
}
