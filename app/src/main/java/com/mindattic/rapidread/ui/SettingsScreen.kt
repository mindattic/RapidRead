package com.mindattic.rapidread.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindattic.rapidread.data.OrpColor
import com.mindattic.rapidread.data.ReaderFont
import com.mindattic.rapidread.data.ReaderSettings
import com.mindattic.rapidread.data.ReaderTheme
import com.mindattic.rapidread.data.WordAlignment

internal typealias Setter = ((ReaderSettings) -> ReaderSettings) -> Unit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: ReaderViewModel, onBack: () -> Unit, onOpenAbout: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsBody(viewModel)
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                TextButton(onClick = onOpenAbout) { Text("About RapidRead & privacy") }
            }
        }
    }
}

/**
 * Every tunable option. Each row carries a star to pin it onto the reader screen for quick access
 * while reading (see [PIN_REGISTRY] and [com.mindattic.rapidread.ui.QuickSettingsPanel]); a
 * section's own star pins the whole section — its header and every one of its controls — as one
 * card, kept together in the order the user arranges their pinned cards in.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBody(viewModel: ReaderViewModel) {
    val state by viewModel.uiState.collectAsState()
    val s = state.settings
    val stats by viewModel.library.stats.collectAsState(initial = null)
    var confirmReset by remember { mutableStateOf(false) }
    val set: Setter = { transform -> viewModel.updateSettings(transform) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Live preview of the current look.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 24.dp)) {
                RsvpWordDisplay(text = "Recognition", settings = s)
            }
        }

        Section("Speed", s, set)
        PinnableRow("wpm", s, set) { EntryWpm(s, set) }
        PinnableRow("chunk_size", s, set) { EntryChunkSize(s, set) }
        PinnableRow("smart_pacing", s, set) { EntrySmartPacing(s, set) }
        PinnableRow("paragraph_pause", s, set) { EntryParagraphPause(s, set) }
        PinnableRow("stopword_quickening", s, set) { EntryStopwordQuickening(s, set) }
        PinnableRow("ramp_up", s, set) { EntryRampUp(s, set) }
        PinnableRow("countdown_seconds", s, set) { EntryCountdown(s, set) }
        PinnableRow("rewind_on_resume", s, set) { EntryRewind(s, set) }
        PinnableRow("skip_step", s, set) { EntrySkipStep(s, set) }

        Section("Theme", s, set)
        ThemeChips(s, set)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PinnableRow("dynamic_color", s, set) { EntryDynamicColor(s, set) }
        }

        Section("Text style", s, set)
        FontChips(s, set)
        PinnableRow("font_size_sp", s, set) { EntryFontSize(s, set) }
        PinnableRow("letter_spacing_percent", s, set) { EntryLetterSpacing(s, set) }
        PinnableRow("bold_word", s, set) { EntryBoldWord(s, set) }

        Section("Focus letter", s, set)
        AlignmentChips(s, set)
        PinnableRow("vowel_focus", s, set) { EntryVowelFocus(s, set) }
        HighlightColourPicker(s, set)
        PinnableRow("guide_marks", s, set) { EntryGuideMarks(s, set) }
        PinnableRow("peripheral_words", s, set) { EntryPeripheralWords(s, set) }
        PinnableRow("scroll_transition", s, set) { EntryScrollTransition(s, set) }

        Section("Reading screen", s, set)
        PinnableRow("show_upcoming_snippet", s, set) { EntryReadingSnippet(s, set) }
        PinnableRow("show_context", s, set) { EntryShowContext(s, set) }
        PinnableRow("show_progress", s, set) { EntryProgress(s, set) }
        PinnableRow("show_time_remaining", s, set) { EntryTimeRemaining(s, set) }
        PinnableRow("focus_mode", s, set) { EntryFocusMode(s, set) }
        PinnableRow("tap_to_pause", s, set) { EntryTapToPause(s, set) }
        PinnableRow("keep_screen_on", s, set) { EntryKeepScreenOn(s, set) }

        Section("Accessibility", s, set)
        PinnableRow("reduce_motion", s, set) { EntryReduceMotion(s, set) }
        PinnableRow("haptics", s, set) { EntryHaptics(s, set) }
        Text(
            "For the highest contrast, choose a High contrast theme. The app follows your device's font size and TalkBack. On a keyboard: Space plays and pauses, the arrow keys step and change speed, [ and ] jump by sentence, F toggles focus mode.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("Your reading")
        stats?.let { st ->
            Text("${st.wordsRead} words read in ${formatDuration((st.millisRead / 1000).toInt())} over ${st.sessions} sessions" + if (st.averageWpm > 0) " · average ${st.averageWpm} WPM" else "")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.resetStats() }) { Text("Reset stats") }
            OutlinedButton(onClick = { confirmReset = true }) { Text("Reset all settings") }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all settings?") },
            text = { Text("Speed, theme and every other option go back to their defaults. Your library is kept.") },
            confirmButton = { TextButton(onClick = { viewModel.resetSettings(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

private fun togglePin(current: List<String>, id: String): List<String> = if (id in current) current - id else current + id

/** A section header with a star that pins the whole section — its title plus every control under it — onto the reader screen. */
@Composable
private fun Section(title: String, s: ReaderSettings, set: Setter) {
    val id = "section:$title"
    val pinned = id in s.pinnedSettings
    Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        IconButton(onClick = { set { it.copy(pinnedSettings = togglePin(it.pinnedSettings, id)) } }) {
            Icon(
                if (pinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (pinned) "Unpin \"$title\" from the reader screen" else "Pin all of \"$title\" to the reader screen",
                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A section header with no pin star — for the "Your reading" stats, which aren't a live reading control. */
@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
}

/** Wraps one control with a star that pins just that single entry onto the reader screen, labelled with its section. */
@Composable
private fun PinnableRow(id: String, s: ReaderSettings, set: Setter, content: @Composable () -> Unit) {
    val pinned = id in s.pinnedSettings
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(Modifier.weight(1f)) { content() }
        IconButton(onClick = { set { it.copy(pinnedSettings = togglePin(it.pinnedSettings, id)) } }, modifier = Modifier.padding(top = 4.dp)) {
            Icon(
                if (pinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (pinned) "Unpin from the reader screen" else "Pin to the reader screen",
                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { onChange(Math.round(it).toFloat()) },
            valueRange = range,
            steps = steps,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

// --- Individually pinnable entries: one bare control each, reused by SettingsBody (wrapped in a
// PinnableRow) and by the quick-settings card on the reader screen (bare, inside its own card). ---

@Composable private fun EntryWpm(s: ReaderSettings, set: Setter) =
    LabeledSlider("Words per minute: ${s.wpm}", s.wpm.toFloat(), ReaderSettings.MIN_WPM.toFloat()..ReaderSettings.MAX_WPM.toFloat()) { v ->
        set { it.copy(wpm = Math.round(v / ReaderSettings.WPM_STEP) * ReaderSettings.WPM_STEP) }
    }

@Composable private fun EntryChunkSize(s: ReaderSettings, set: Setter) =
    LabeledSlider("Words at a time: ${s.chunkSize}", s.chunkSize.toFloat(), 1f..5f, steps = 3) { v -> set { it.copy(chunkSize = v.toInt()) } }

@Composable private fun EntrySmartPacing(s: ReaderSettings, set: Setter) =
    ToggleRow("Smart pacing", "Hold longer on long words, commas and sentence ends", s.smartPacing) { v -> set { it.copy(smartPacing = v) } }

@Composable private fun EntryParagraphPause(s: ReaderSettings, set: Setter) =
    ToggleRow("Pause between paragraphs", "A short rest at the end of each paragraph", s.paragraphPause) { v -> set { it.copy(paragraphPause = v) } }

@Composable private fun EntryStopwordQuickening(s: ReaderSettings, set: Setter) =
    ToggleRow("Quicker small words", "Flash common short words ('the', 'of', 'and') faster", s.stopwordQuickening) { v -> set { it.copy(stopwordQuickening = v) } }

@Composable private fun EntryRampUp(s: ReaderSettings, set: Setter) =
    ToggleRow("Ramp up", "Start at 60% speed and ease up to full speed", s.rampUp) { v -> set { it.copy(rampUp = v) } }

@Composable private fun EntryCountdown(s: ReaderSettings, set: Setter) =
    LabeledSlider(
        if (s.countdownSeconds == 0) "Countdown before reading: off" else "Countdown before reading: ${s.countdownSeconds}s",
        s.countdownSeconds.toFloat(), 0f..5f, steps = 4,
    ) { v -> set { it.copy(countdownSeconds = v.toInt()) } }

@Composable private fun EntryRewind(s: ReaderSettings, set: Setter) =
    LabeledSlider(
        if (s.rewindOnResume == 0) "Rewind when resuming: off" else "Rewind when resuming: ${s.rewindOnResume} words",
        s.rewindOnResume.toFloat(), 0f..20f,
    ) { v -> set { it.copy(rewindOnResume = v.toInt()) } }

@Composable private fun EntrySkipStep(s: ReaderSettings, set: Setter) =
    LabeledSlider("Skip buttons jump: ${s.skipStep} words", s.skipStep.toFloat(), 1f..50f) { v -> set { it.copy(skipStep = v.toInt()) } }

@Composable private fun EntryDynamicColor(s: ReaderSettings, set: Setter) =
    ToggleRow("Wallpaper colours", "Use your device's colours with the System, Light and Dark themes", s.dynamicColor) { v -> set { it.copy(dynamicColor = v) } }

@Composable private fun EntryFontSize(s: ReaderSettings, set: Setter) =
    LabeledSlider("Text size: ${s.fontSizeSp}", s.fontSizeSp.toFloat(), ReaderSettings.MIN_FONT_SP.toFloat()..ReaderSettings.MAX_FONT_SP.toFloat()) { v ->
        set { it.copy(fontSizeSp = v.toInt()) }
    }

@Composable private fun EntryLetterSpacing(s: ReaderSettings, set: Setter) =
    LabeledSlider("Letter spacing: ${s.letterSpacingPercent}%", s.letterSpacingPercent.toFloat(), 0f..40f, steps = 7) { v ->
        set { it.copy(letterSpacingPercent = v.toInt()) }
    }

@Composable private fun EntryBoldWord(s: ReaderSettings, set: Setter) = ToggleRow("Bold words", null, s.boldWord) { v -> set { it.copy(boldWord = v) } }

@Composable private fun EntryVowelFocus(s: ReaderSettings, set: Setter) =
    ToggleRow("Highlight nearest vowel", "Snaps the focus letter to the nearest vowel — easier for the eye to catch", s.vowelFocus) { v -> set { it.copy(vowelFocus = v) } }

@Composable private fun EntryGuideMarks(s: ReaderSettings, set: Setter) =
    ToggleRow("Guide marks", "Small ticks above and below the focus point", s.guideMarks) { v -> set { it.copy(guideMarks = v) } }

@Composable private fun EntryPeripheralWords(s: ReaderSettings, set: Setter) =
    ToggleRow("Peripheral words", "Fade the previous and next word in at the sides, so you stay oriented without losing flow", s.peripheralWords) { v -> set { it.copy(peripheralWords = v) } }

@Composable private fun EntryScrollTransition(s: ReaderSettings, set: Setter) =
    ToggleRow("Scroll transition", "Words scroll upward and fade between flashes, instead of simply cutting", s.scrollTransition) { v -> set { it.copy(scrollTransition = v) } }

@Composable private fun EntryReadingSnippet(s: ReaderSettings, set: Setter) =
    ToggleRow("Reading snippet", "A line of upcoming words below the flashed word, with the one you're on highlighted", s.showUpcomingSnippet) { v -> set { it.copy(showUpcomingSnippet = v) } }

@Composable private fun EntryShowContext(s: ReaderSettings, set: Setter) =
    ToggleRow("Show sentence when paused", "See the words around where you stopped, if the reading snippet is off", s.showContext) { v -> set { it.copy(showContext = v) } }

@Composable private fun EntryProgress(s: ReaderSettings, set: Setter) = ToggleRow("Progress bar", null, s.showProgress) { v -> set { it.copy(showProgress = v) } }

@Composable private fun EntryTimeRemaining(s: ReaderSettings, set: Setter) =
    ToggleRow("Time remaining", null, s.showTimeRemaining) { v -> set { it.copy(showTimeRemaining = v) } }

@Composable private fun EntryFocusMode(s: ReaderSettings, set: Setter) =
    ToggleRow("Focus mode", "Hide everything but the words while reading", s.focusMode) { v -> set { it.copy(focusMode = v) } }

@Composable private fun EntryTapToPause(s: ReaderSettings, set: Setter) =
    ToggleRow("Tap to pause", "Tap anywhere on the words to play or pause", s.tapToPause) { v -> set { it.copy(tapToPause = v) } }

@Composable private fun EntryKeepScreenOn(s: ReaderSettings, set: Setter) =
    ToggleRow("Keep screen on", "While reading", s.keepScreenOn) { v -> set { it.copy(keepScreenOn = v) } }

@Composable private fun EntryReduceMotion(s: ReaderSettings, set: Setter) =
    ToggleRow("Reduce motion", "Turn off fades and animations", s.reduceMotion) { v -> set { it.copy(reduceMotion = v) } }

@Composable private fun EntryHaptics(s: ReaderSettings, set: Setter) = ToggleRow("Vibrate on play and pause", null, s.haptics) { v -> set { it.copy(haptics = v) } }

// --- Chip/swatch groups: whole-section pinnable only (no single "entry" to point at). ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeChips(s: ReaderSettings, set: Setter) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderTheme.entries.forEach { t ->
            FilterChip(selected = s.theme == t, onClick = { set { it.copy(theme = t) } }, label = { Text(t.label) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FontChips(s: ReaderSettings, set: Setter) {
    Text("Font", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReaderFont.entries.forEach { f ->
            FilterChip(selected = s.font == f, onClick = { set { it.copy(font = f) } }, label = { Text(f.label) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlignmentChips(s: ReaderSettings, set: Setter) {
    Text("Placement", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WordAlignment.entries.forEach { a ->
            FilterChip(selected = s.alignment == a, onClick = { set { it.copy(alignment = a) } }, label = { Text(a.label) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HighlightColourPicker(s: ReaderSettings, set: Setter) {
    Text("Highlight colour", style = MaterialTheme.typography.labelLarge)
    Text(
        "The focus letter's own colour — separate from the Theme above, which sets the background and overall look",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OrpColor.entries.forEach { c ->
            val swatch = when (c) {
                OrpColor.THEME -> MaterialTheme.colorScheme.primary
                OrpColor.NONE -> MaterialTheme.colorScheme.onSurface
                OrpColor.CUSTOM -> Color(s.customOrpColorArgb)
                else -> Color(c.argb!!)
            }
            val selected = s.orpColor == c
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatch)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { set { it.copy(orpColor = c) } }
                    .semantics { contentDescription = c.label },
            )
        }
    }
    if (s.orpColor == OrpColor.CUSTOM) {
        CustomColorEditor(s.customOrpColorArgb) { argb -> set { it.copy(customOrpColorArgb = argb) } }
    }
}

/** Dials in the custom highlight colour by RGB sliders or a hex field, each kept in sync with the other, updating live. */
@Composable
private fun CustomColorEditor(argb: Long, onChange: (Long) -> Unit) {
    val r = ((argb shr 16) and 0xFF).toInt()
    val g = ((argb shr 8) and 0xFF).toInt()
    val b = (argb and 0xFF).toInt()
    var hexText by remember(argb) { mutableStateOf("%06X".format(argb and 0xFFFFFF)) }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Color(argb)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)))
            OutlinedTextField(
                value = hexText,
                onValueChange = { input ->
                    val cleaned = input.trim().removePrefix("#").uppercase().filter { it.isDigit() || it in 'A'..'F' }.take(6)
                    hexText = cleaned
                    cleaned.toLongOrNull(16)?.takeIf { cleaned.length == 6 }?.let { onChange(0xFF000000L or it) }
                },
                label = { Text("Hex") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        ColorChannelSlider("R", r) { onChange(0xFF000000L or (it.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()) }
        ColorChannelSlider("G", g) { onChange(0xFF000000L or (r.toLong() shl 16) or (it.toLong() shl 8) or b.toLong()) }
        ColorChannelSlider("B", b) { onChange(0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or it.toLong()) }
    }
}

@Composable
private fun ColorChannelSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.size(20.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f).semantics { contentDescription = "$label colour channel" },
        )
        Text("$value", modifier = Modifier.widthIn(min = 32.dp), textAlign = TextAlign.End)
    }
}

// --- Whole-section bodies: every control of a section, in order (chips included), for a section
// pinned as one card on the reader screen. ---

@Composable private fun SpeedSectionBody(s: ReaderSettings, set: Setter) {
    EntryWpm(s, set); EntryChunkSize(s, set); EntrySmartPacing(s, set); EntryParagraphPause(s, set)
    EntryStopwordQuickening(s, set); EntryRampUp(s, set); EntryCountdown(s, set); EntryRewind(s, set); EntrySkipStep(s, set)
}

@Composable private fun ThemeSectionBody(s: ReaderSettings, set: Setter) {
    ThemeChips(s, set)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) EntryDynamicColor(s, set)
}

@Composable private fun TextStyleSectionBody(s: ReaderSettings, set: Setter) {
    FontChips(s, set); EntryFontSize(s, set); EntryLetterSpacing(s, set); EntryBoldWord(s, set)
}

@Composable private fun FocusLetterSectionBody(s: ReaderSettings, set: Setter) {
    AlignmentChips(s, set); EntryVowelFocus(s, set); HighlightColourPicker(s, set)
    EntryGuideMarks(s, set); EntryPeripheralWords(s, set); EntryScrollTransition(s, set)
}

@Composable private fun ReadingScreenSectionBody(s: ReaderSettings, set: Setter) {
    EntryReadingSnippet(s, set); EntryShowContext(s, set); EntryProgress(s, set); EntryTimeRemaining(s, set)
    EntryFocusMode(s, set); EntryTapToPause(s, set); EntryKeepScreenOn(s, set)
}

@Composable private fun AccessibilitySectionBody(s: ReaderSettings, set: Setter) {
    EntryReduceMotion(s, set); EntryHaptics(s, set)
}

/** One thing the user can pin onto the reader screen: a single control's id, or a whole section's ("section:Title"). */
internal data class PinEntry(val id: String, val category: String, val render: @Composable (ReaderSettings, Setter) -> Unit)

internal val PIN_REGISTRY: List<PinEntry> = listOf(
    PinEntry("wpm", "Speed") { s, set -> EntryWpm(s, set) },
    PinEntry("chunk_size", "Speed") { s, set -> EntryChunkSize(s, set) },
    PinEntry("smart_pacing", "Speed") { s, set -> EntrySmartPacing(s, set) },
    PinEntry("paragraph_pause", "Speed") { s, set -> EntryParagraphPause(s, set) },
    PinEntry("stopword_quickening", "Speed") { s, set -> EntryStopwordQuickening(s, set) },
    PinEntry("ramp_up", "Speed") { s, set -> EntryRampUp(s, set) },
    PinEntry("countdown_seconds", "Speed") { s, set -> EntryCountdown(s, set) },
    PinEntry("rewind_on_resume", "Speed") { s, set -> EntryRewind(s, set) },
    PinEntry("skip_step", "Speed") { s, set -> EntrySkipStep(s, set) },
    PinEntry("dynamic_color", "Theme") { s, set -> EntryDynamicColor(s, set) },
    PinEntry("font_size_sp", "Text style") { s, set -> EntryFontSize(s, set) },
    PinEntry("letter_spacing_percent", "Text style") { s, set -> EntryLetterSpacing(s, set) },
    PinEntry("bold_word", "Text style") { s, set -> EntryBoldWord(s, set) },
    PinEntry("vowel_focus", "Focus letter") { s, set -> EntryVowelFocus(s, set) },
    PinEntry("guide_marks", "Focus letter") { s, set -> EntryGuideMarks(s, set) },
    PinEntry("peripheral_words", "Focus letter") { s, set -> EntryPeripheralWords(s, set) },
    PinEntry("scroll_transition", "Focus letter") { s, set -> EntryScrollTransition(s, set) },
    PinEntry("show_upcoming_snippet", "Reading screen") { s, set -> EntryReadingSnippet(s, set) },
    PinEntry("show_context", "Reading screen") { s, set -> EntryShowContext(s, set) },
    PinEntry("show_progress", "Reading screen") { s, set -> EntryProgress(s, set) },
    PinEntry("show_time_remaining", "Reading screen") { s, set -> EntryTimeRemaining(s, set) },
    PinEntry("focus_mode", "Reading screen") { s, set -> EntryFocusMode(s, set) },
    PinEntry("tap_to_pause", "Reading screen") { s, set -> EntryTapToPause(s, set) },
    PinEntry("keep_screen_on", "Reading screen") { s, set -> EntryKeepScreenOn(s, set) },
    PinEntry("reduce_motion", "Accessibility") { s, set -> EntryReduceMotion(s, set) },
    PinEntry("haptics", "Accessibility") { s, set -> EntryHaptics(s, set) },
    PinEntry("section:Speed", "Speed") { s, set -> SpeedSectionBody(s, set) },
    PinEntry("section:Theme", "Theme") { s, set -> ThemeSectionBody(s, set) },
    PinEntry("section:Text style", "Text style") { s, set -> TextStyleSectionBody(s, set) },
    PinEntry("section:Focus letter", "Focus letter") { s, set -> FocusLetterSectionBody(s, set) },
    PinEntry("section:Reading screen", "Reading screen") { s, set -> ReadingScreenSectionBody(s, set) },
    PinEntry("section:Accessibility", "Accessibility") { s, set -> AccessibilitySectionBody(s, set) },
)

internal fun pinEntryFor(id: String): PinEntry? = PIN_REGISTRY.firstOrNull { it.id == id }
