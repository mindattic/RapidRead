package com.mindattic.rapidread.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindattic.rapidread.data.ReaderSettings
import com.mindattic.rapidread.data.ReaderTheme
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.engine.Chunk
import com.mindattic.rapidread.engine.Chunker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val chunks: List<Chunk> = emptyList(),
    val position: Int = 0,
    val isPlaying: Boolean = false,
    val settings: ReaderSettings = ReaderSettings(),
) {
    val currentChunk: Chunk? get() = chunks.getOrNull(position)
    val progress: Float get() = if (chunks.isEmpty()) 0f else (position + 1).toFloat() / chunks.size
    val isFinished: Boolean get() = chunks.isNotEmpty() && position >= chunks.size - 1
    val secondsRemaining: Int
        get() {
            if (chunks.isEmpty()) return 0
            val remainingWords = chunks.drop(position + 1).sumOf { it.words.size }
            return (remainingWords * 60f / settings.wpm).toInt()
        }
}

/** Drives RSVP playback: owns the chunk list, the play/pause loop, and WPM/chunk-size/pacing. */
class ReaderViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState

    private var playbackJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    fun loadText(text: String) {
        pause()
        val words = Chunker.tokenize(text)
        val chunks = Chunker.chunk(words, _uiState.value.settings.chunkSize)
        _uiState.update { it.copy(chunks = chunks, position = 0) }
    }

    fun play() {
        if (_uiState.value.chunks.isEmpty() || _uiState.value.isPlaying) return
        if (_uiState.value.isFinished) _uiState.update { it.copy(position = 0) }
        _uiState.update { it.copy(isPlaying = true) }
        playbackJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value
                val chunk = state.currentChunk ?: break
                delay(Chunker.holdTimeMs(chunk, state.settings.wpm, state.settings.smartPacing))
                val next = _uiState.value
                if (!next.isPlaying) break
                if (next.isFinished) {
                    _uiState.update { it.copy(isPlaying = false) }
                    break
                }
                _uiState.update { it.copy(position = it.position + 1) }
            }
        }
    }

    fun pause() {
        playbackJob?.cancel()
        playbackJob = null
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun togglePlayPause() = if (_uiState.value.isPlaying) pause() else play()

    fun seekTo(position: Int) {
        val clamped = position.coerceIn(0, (_uiState.value.chunks.size - 1).coerceAtLeast(0))
        _uiState.update { it.copy(position = clamped) }
    }

    fun rewindWords(count: Int) = seekTo(_uiState.value.position - count)
    fun skipForwardWords(count: Int) = seekTo(_uiState.value.position + count)

    fun setWpm(wpm: Int) = launchSetting { settingsRepository.setWpm(wpm.coerceIn(ReaderSettings.MIN_WPM, ReaderSettings.MAX_WPM)) }

    fun setChunkSize(size: Int) {
        val clamped = size.coerceIn(ReaderSettings.MIN_CHUNK_SIZE, ReaderSettings.MAX_CHUNK_SIZE)
        launchSetting { settingsRepository.setChunkSize(clamped) }
        // Re-chunk the already-loaded text at the new size, keeping roughly the same reading position.
        val state = _uiState.value
        if (state.chunks.isNotEmpty()) {
            val words = state.chunks.flatMap { it.words }
            val wordsRead = state.chunks.take(state.position).sumOf { it.words.size }
            val newChunks = Chunker.chunk(words, clamped)
            val newPosition = (wordsRead / clamped).coerceIn(0, (newChunks.size - 1).coerceAtLeast(0))
            _uiState.update { it.copy(chunks = newChunks, position = newPosition) }
        }
    }

    fun setSmartPacing(enabled: Boolean) = launchSetting { settingsRepository.setSmartPacing(enabled) }

    fun setTheme(theme: ReaderTheme) = launchSetting { settingsRepository.setTheme(theme) }

    private fun launchSetting(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
    }
}
