package com.mindattic.rapidread.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mindattic.rapidread.data.ReaderSettings
import com.mindattic.rapidread.engine.Chapter
import com.mindattic.rapidread.engine.Chunker

/** Phone-portrait vs. tablet/unfolded-foldable width at which controls move beside the reader. */
private val WIDE_LAYOUT_BREAKPOINT = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(viewModel: ReaderViewModel, onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings
    val haptics = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val active = state.isPlaying || state.countdown > 0
    val immersive = settings.focusMode && active

    // Keep the screen awake while reading, if asked.
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn, active) {
        view.keepScreenOn = settings.keepScreenOn && active
        onDispose { view.keepScreenOn = false }
    }
    // Pause and save the position when the app goes to the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) viewModel.onReaderHidden() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onReaderHidden()
        }
    }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    fun toggle() {
        if (settings.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.togglePlayPause()
    }

    val enter = if (settings.reduceMotion) EnterTransition.None else fadeIn()
    val exit = if (settings.reduceMotion) ExitTransition.None else fadeOut()

    Scaffold(
        topBar = {
            AnimatedVisibility(visible = !immersive, enter = enter, exit = exit) {
                TopAppBar(
                    title = { Text(state.title.ifBlank { "Reading" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.updateSettings { it.copy(focusMode = !it.focusMode) } }) {
                            Icon(
                                if (settings.focusMode) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (settings.focusMode) "Turn focus mode off" else "Turn focus mode on",
                            )
                        }
                        IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Reader settings") }
                    },
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Spacebar, Key.K, Key.MediaPlayPause, Key.Enter -> { toggle(); true }
                        Key.DirectionLeft, Key.J -> { if (event.isShiftPressed) viewModel.previousSentence() else viewModel.stepBack(); true }
                        Key.DirectionRight, Key.L -> { if (event.isShiftPressed) viewModel.nextSentence() else viewModel.stepForward(); true }
                        Key.DirectionUp, Key.Equals, Key.Plus -> { viewModel.changeWpm(ReaderSettings.WPM_STEP); true }
                        Key.DirectionDown, Key.Minus -> { viewModel.changeWpm(-ReaderSettings.WPM_STEP); true }
                        Key.LeftBracket, Key.PageUp -> { viewModel.previousSentence(); true }
                        Key.RightBracket, Key.PageDown -> { viewModel.nextSentence(); true }
                        Key.P, Key.MediaPrevious -> { viewModel.previousChapter(); true }
                        Key.N, Key.MediaNext -> { viewModel.nextChapter(); true }
                        Key.MoveHome -> { viewModel.restart(); true }
                        Key.F -> { viewModel.updateSettings { it.copy(focusMode = !it.focusMode) }; true }
                        Key.Escape -> { onBack(); true }
                        else -> false
                    }
                },
        ) {
            val wide = maxWidth >= WIDE_LAYOUT_BREAKPOINT && maxWidth > maxHeight * 0.9f
            val panelMax = maxHeight * 0.45f
            val stage = @Composable { mod: Modifier -> ReaderStage(viewModel, state, ::toggle, mod) }
            val controls = @Composable { mod: Modifier ->
                AnimatedVisibility(visible = !immersive, enter = enter, exit = exit, modifier = mod) {
                    ReaderControls(viewModel, state, ::toggle)
                }
            }
            if (wide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    stage(Modifier.weight(1.3f))
                    controls(Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    stage(Modifier.weight(1f))
                    // Cap the panel so the words and the paused-sentence card always keep at least half the screen.
                    controls(Modifier.fillMaxWidth().heightIn(max = panelMax).heightInMaxScroll().padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
        }
    }
}

/** Lets the phone-portrait control panel scroll when the font scale is large instead of pushing the stage away. */
@Composable
private fun Modifier.heightInMaxScroll(): Modifier = this.verticalScroll(rememberScrollState())

@Composable
private fun ReaderStage(viewModel: ReaderViewModel, state: ReaderUiState, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val settings = state.settings
    val currentText = state.currentChunk?.displayText ?: ""
    val active = state.isPlaying || state.countdown > 0
    val description = when {
        state.countdown > 0 -> "Starting in ${state.countdown}"
        state.isPlaying -> "Reading"
        state.isFinished -> "Finished. ${state.words.size} words"
        else -> "Paused at: $currentText"
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(settings.tapToPause) {
                detectTapGestures(
                    onTap = { if (settings.tapToPause) onToggle() },
                    onDoubleTap = { offset ->
                        when {
                            offset.x < size.width / 3f -> viewModel.previousSentence()
                            offset.x > size.width * 2f / 3f -> viewModel.nextSentence()
                            else -> onToggle()
                        }
                    },
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = "Reader"
                stateDescription = description
                onClick(label = if (active) "Pause" else "Play") { onToggle(); true }
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            // The word and its passage share whatever height the navigation below leaves, and the passage gives way
            // first, so the chapter bar and slider fit on the smallest phone.
            Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.countdown > 0) {
                    Text("${state.countdown}", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                } else if (state.isFinished && !state.isPlaying && state.sessionWords > 0) {
                    FinishedSummary(state, onRestart = { viewModel.restart(); viewModel.play() })
                } else {
                    RsvpWordDisplay(
                        text = currentText,
                        settings = settings,
                        previousText = state.chunks.getOrNull(state.position - 1)?.displayText ?: "",
                        nextText = state.chunks.getOrNull(state.position + 1)?.displayText ?: "",
                    )
                }
                if (state.countdown == 0 && state.words.isNotEmpty() && !(state.isFinished && state.sessionWords > 0)) {
                    // One passage at a time: the snippet already shows the paused sentence.
                    if (settings.showUpcomingSnippet) UpcomingSnippet(state, Modifier.weight(1f, fill = false))
                    else if (settings.showContext && !active) ContextSentence(state, Modifier.weight(1f, fill = false))
                }
            }
            // In a document with chapters the bar and word count cover just the chapter being read: across a
            // whole book the bar would barely move, and a nudge of the slider would skip pages.
            val chapter = state.currentChapter
            val firstWord = chapter?.startWord ?: 0
            val wordCount = chapter?.wordCount ?: state.words.size
            if (chapter != null && !active) ChapterBar(viewModel, state, chapter)
            if (settings.showProgress) {
                if (active) {
                    val progress = if (chapter == null) state.progress else (state.currentWordIndex - firstWord + 1).toFloat() / wordCount
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
                } else if (wordCount > 1) {
                    Slider(
                        value = (state.currentWordIndex - firstWord).toFloat() / (wordCount - 1),
                        onValueChange = { viewModel.seekToWord(firstWord + (it * (wordCount - 1)).toInt()) },
                        modifier = Modifier.fillMaxWidth().padding(top = if (chapter == null) 16.dp else 0.dp)
                            .semantics { contentDescription = if (chapter == null) "Reading position" else "Position in chapter" },
                    )
                }
            }
            if (settings.showTimeRemaining && state.words.isNotEmpty()) {
                val left = formatDuration(state.secondsUntil(firstWord + wordCount))
                val position = "Word ${state.currentWordIndex - firstWord + 1} of $wordCount · $left left"
                Text(
                    if (chapter == null) position
                    else "$position in chapter\n${(state.progress * 100).toInt()}% of the whole text · ${formatDuration(state.secondsRemaining)} left",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** The chapter being read, with the ones either side a tap away; tapping its name lists them all. */
@Composable
private fun ChapterBar(viewModel: ReaderViewModel, state: ReaderUiState, chapter: Chapter) {
    var showList by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { viewModel.previousChapter() }, enabled = state.currentWordIndex > 0) {
            Icon(Icons.Filled.KeyboardDoubleArrowLeft, contentDescription = "Previous chapter")
        }
        TextButton(onClick = { showList = true }, modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(chapter.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${state.chapterIndex + 1} of ${state.chapters.size} · All chapters", style = MaterialTheme.typography.labelSmall)
            }
        }
        IconButton(onClick = { viewModel.nextChapter() }, enabled = state.chapterIndex < state.chapters.lastIndex) {
            Icon(Icons.Filled.KeyboardDoubleArrowRight, contentDescription = "Next chapter")
        }
    }
    if (showList) {
        ChapterListDialog(
            state = state,
            onPick = { viewModel.seekToChapter(it); showList = false },
            onDismiss = { showList = false },
        )
    }
}

@Composable
private fun ChapterListDialog(state: ReaderUiState, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val current = state.chapterIndex
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current - 2).coerceAtLeast(0))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chapters") },
        text = {
            LazyColumn(state = listState) {
                itemsIndexed(state.chapters) { i, chapter ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = "Go to chapter") { onPick(i) }
                            .semantics { selected = i == current }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(
                            chapter.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (i == current) FontWeight.Bold else null,
                            color = if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "${chapter.wordCount} words · ${formatDuration((chapter.wordCount * 60f / state.settings.wpm).toInt())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/**
 * A sliding window of words around the one in focus (highlighted), kept visible while reading: a
 * few words of preview ahead and postview behind, dropping old words off the back as new ones
 * arrive at the front. Steady-width even at the start/end of the document — near either edge it
 * borrows from whichever side still has words, rather than shrinking down to a half-empty line.
 */
@Composable
private fun UpcomingSnippet(state: ReaderUiState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(top = 16.dp)) {
        // With room for only a line or two, start just behind the current word so it is never cut off.
        val style = MaterialTheme.typography.bodyLarge
        val fullHeight = with(LocalDensity.current) { style.lineHeight.toDp() } * SNIPPET_LINES
        SnippetText(state, if (maxHeight < fullHeight) SNIPPET_SHORT_LOOKBEHIND_WORDS else SNIPPET_LOOKBEHIND_WORDS)
    }
}

@Composable
private fun SnippetText(state: ReaderUiState, lookbehind: Int) {
    val total = state.words.size
    val chunkLen = (state.currentChunk?.words?.size ?: 1).coerceAtLeast(1)
    val wordIndex = state.currentWordIndex.coerceIn(0, (total - 1).coerceAtLeast(0))

    val idealStart = wordIndex - lookbehind
    val idealEnd = wordIndex + chunkLen + SNIPPET_LOOKAHEAD_WORDS
    val windowSize = (idealEnd - idealStart).coerceAtMost(total)
    val start = idealStart.coerceIn(0, (total - windowSize).coerceAtLeast(0))
    val end = (start + windowSize).coerceAtMost(total)

    val snippetWords = remember(state.words, start, end) { state.words.subList(start, end) }
    val highlightStart = wordIndex - start
    val highlight = MaterialTheme.colorScheme.primary
    val text = remember(snippetWords, highlightStart, chunkLen, highlight) {
        buildAnnotatedString {
            snippetWords.forEachIndexed { i, w ->
                if (i > 0) append(' ')
                if (i in highlightStart until highlightStart + chunkLen) withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) { append(w) } else append(w)
            }
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Start,
        maxLines = SNIPPET_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
    )
}

private const val SNIPPET_LINES = 4
private const val SNIPPET_LOOKBEHIND_WORDS = 20
private const val SNIPPET_SHORT_LOOKBEHIND_WORDS = 3
private const val SNIPPET_LOOKAHEAD_WORDS = 30

/** The sentence around the current word, shown while paused, so you can check the context. */
@Composable
private fun ContextSentence(state: ReaderUiState, modifier: Modifier = Modifier) {
    val (sentence, index) = remember(state.words, state.currentWordIndex) { Chunker.sentenceAround(state.words, state.currentWordIndex) }
    val chunkLen = state.currentChunk?.words?.size ?: 1
    val highlight = MaterialTheme.colorScheme.primary
    val text = buildAnnotatedString {
        sentence.forEachIndexed { i, w ->
            if (i > 0) append(' ')
            if (i in index until index + chunkLen) withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) { append(w) } else append(w)
        }
    }
    Card(modifier = modifier.fillMaxWidth().padding(top = 24.dp).widthIn(max = 720.dp)) {
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Start, modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp))
    }
}

@Composable
private fun FinishedSummary(state: ReaderUiState, onRestart: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Finished!", style = MaterialTheme.typography.headlineMedium)
        Text("${state.sessionWords} words in ${formatDuration((state.sessionMillis / 1000).toInt())}")
        if (state.sessionWpm > 0) Text("Average ${state.sessionWpm} WPM", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = onRestart) {
            Icon(Icons.Filled.Replay, contentDescription = null)
            Text(" Read again")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReaderControls(viewModel: ReaderViewModel, state: ReaderUiState, onToggle: () -> Unit) {
    val settings = state.settings
    val active = state.isPlaying || state.countdown > 0
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickSettingsPanel(viewModel, settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.previousSentence() }) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous sentence") }
            IconButton(onClick = { viewModel.rewindWords(settings.skipStep) }) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Back ${settings.skipStep} words") }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(64.dp),
                colors = IconButtonDefaults.filledIconButtonColors(),
            ) {
                Icon(
                    if (active) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (active) "Pause" else "Play",
                    modifier = Modifier.size(36.dp),
                )
            }
            IconButton(onClick = { viewModel.skipForwardWords(settings.skipStep) }) { Icon(Icons.Filled.ChevronRight, contentDescription = "Forward ${settings.skipStep} words") }
            IconButton(onClick = { viewModel.nextSentence() }) { Icon(Icons.Filled.SkipNext, contentDescription = "Next sentence") }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { viewModel.changeWpm(-ReaderSettings.WPM_STEP) }) { Icon(Icons.Filled.Remove, contentDescription = "Slower") }
            Text(
                "${settings.wpm} WPM",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { viewModel.changeWpm(ReaderSettings.WPM_STEP) }) { Icon(Icons.Filled.Add, contentDescription = "Faster") }
        }
        Slider(
            value = settings.wpm.toFloat(),
            onValueChange = { viewModel.setWpm((it / ReaderSettings.WPM_STEP).toInt() * ReaderSettings.WPM_STEP) },
            valueRange = ReaderSettings.MIN_WPM.toFloat()..ReaderSettings.MAX_WPM.toFloat(),
            modifier = Modifier.semantics { contentDescription = "Speed, words per minute" },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ReaderSettings.WPM_PRESETS.forEach { preset ->
                FilterChip(selected = settings.wpm == preset, onClick = { viewModel.setWpm(preset) }, label = { Text("$preset") })
            }
            // Lights up on its own whenever the slider above has been dialled to a value off the preset list.
            FilterChip(selected = settings.wpm !in ReaderSettings.WPM_PRESETS, onClick = {}, label = { Text("Custom") })
        }

        Text("Words at a time", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val count = ReaderSettings.MAX_CHUNK_SIZE - ReaderSettings.MIN_CHUNK_SIZE + 1
            (ReaderSettings.MIN_CHUNK_SIZE..ReaderSettings.MAX_CHUNK_SIZE).forEachIndexed { i, size ->
                SegmentedButton(
                    selected = settings.chunkSize == size,
                    onClick = { viewModel.setChunkSize(size) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = count),
                ) { Text("$size") }
            }
        }

        ToggleRow("Smart pacing", "Linger on long words and sentence ends", settings.smartPacing) { viewModel.setSmartPacing(it) }
        ToggleRow("Ramp up", "Ease into full speed after pressing play", settings.rampUp) { v -> viewModel.updateSettings { it.copy(rampUp = v) } }
        ToggleRow("Quicker small words", "Flash 'the', 'of', 'and'... faster", settings.stopwordQuickening) { v -> viewModel.updateSettings { it.copy(stopwordQuickening = v) } }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * The controls the user pinned from the Settings screen, each in its own card labelled with the
 * section it came from, in the order the user arranged them — move-up/down/remove per card, so
 * the whole tray is rearrangeable without leaving the reader.
 */
@Composable
fun QuickSettingsPanel(viewModel: ReaderViewModel, settings: ReaderSettings) {
    if (settings.pinnedSettings.isEmpty()) return
    val set: ((ReaderSettings) -> ReaderSettings) -> Unit = { transform -> viewModel.updateSettings(transform) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        settings.pinnedSettings.forEachIndexed { index, id ->
            val entry = pinEntryFor(id) ?: return@forEachIndexed
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            entry.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                set { it.copy(pinnedSettings = it.pinnedSettings.toMutableList().apply { add(index - 1, removeAt(index)) }) }
                            },
                            enabled = index > 0,
                        ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up") }
                        IconButton(
                            onClick = {
                                set { it.copy(pinnedSettings = it.pinnedSettings.toMutableList().apply { add(index + 1, removeAt(index)) }) }
                            },
                            enabled = index < settings.pinnedSettings.lastIndex,
                        ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down") }
                        IconButton(onClick = { set { it.copy(pinnedSettings = it.pinnedSettings - id) } }) {
                            Icon(Icons.Filled.Close, contentDescription = "Unpin")
                        }
                    }
                    entry.render(settings, set)
                }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

fun formatDuration(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${sec}s"
        else -> "${sec}s"
    }
}
