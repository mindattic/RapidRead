package com.mindattic.rapidread.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindattic.rapidread.data.ReaderSettings

/** Phone-portrait vs. tablet/unfolded-foldable width at which controls move beside the reader
 * instead of below it - the same breakpoint Compose's own WindowSizeClass uses for "medium". */
private val WIDE_LAYOUT_BREAKPOINT = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(viewModel: ReaderViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reading") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (maxWidth >= WIDE_LAYOUT_BREAKPOINT) {
                Row(modifier = Modifier.fillMaxSize()) {
                    ReaderStage(state, modifier = Modifier.weight(1f))
                    ReaderControls(viewModel, state, modifier = Modifier.weight(1f).padding(16.dp))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ReaderStage(state, modifier = Modifier.weight(1f))
                    ReaderControls(viewModel, state, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ReaderStage(state: ReaderUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        RsvpWordDisplay(text = state.currentChunk?.displayText ?: "")
        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
        Text("${state.secondsRemaining}s remaining", modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ReaderControls(viewModel: ReaderViewModel, state: ReaderUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.rewindWords(10) }) {
                Icon(Icons.Filled.FastRewind, contentDescription = "Rewind 10 words")
            }
            IconButton(onClick = { viewModel.togglePlayPause() }) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                )
            }
            IconButton(onClick = { viewModel.skipForwardWords(10) }) {
                Icon(Icons.Filled.FastForward, contentDescription = "Skip 10 words")
            }
        }

        Text("Speed: ${state.settings.wpm} WPM")
        Slider(
            value = state.settings.wpm.toFloat(),
            onValueChange = { viewModel.setWpm(it.toInt()) },
            valueRange = ReaderSettings.MIN_WPM.toFloat()..ReaderSettings.MAX_WPM.toFloat(),
        )

        Text("Chunk size: ${state.settings.chunkSize} word(s)")
        Slider(
            value = state.settings.chunkSize.toFloat(),
            onValueChange = { viewModel.setChunkSize(it.toInt()) },
            valueRange = ReaderSettings.MIN_CHUNK_SIZE.toFloat()..ReaderSettings.MAX_CHUNK_SIZE.toFloat(),
            steps = ReaderSettings.MAX_CHUNK_SIZE - ReaderSettings.MIN_CHUNK_SIZE - 1,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Smart pacing (slow down for long/complex words)")
            Switch(
                checked = state.settings.smartPacing,
                onCheckedChange = { viewModel.setSmartPacing(it) },
            )
        }
    }
}
