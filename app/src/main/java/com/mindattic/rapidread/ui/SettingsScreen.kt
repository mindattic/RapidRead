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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: ReaderViewModel, onBack: () -> Unit, onOpenAbout: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val s = state.settings
    val stats by viewModel.library.stats.collectAsState(initial = null)
    var confirmReset by remember { mutableStateOf(false) }
    fun set(transform: (ReaderSettings) -> ReaderSettings) = viewModel.updateSettings(transform)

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
                // Live preview of the current look.
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 24.dp)) {
                        RsvpWordDisplay(text = "Recognition", settings = s)
                    }
                }

                Section("Speed")
                LabeledSlider("Words per minute: ${s.wpm}", s.wpm.toFloat(), ReaderSettings.MIN_WPM.toFloat()..ReaderSettings.MAX_WPM.toFloat()) {
                    v -> set { it.copy(wpm = Math.round(v / ReaderSettings.WPM_STEP) * ReaderSettings.WPM_STEP) }
                }
                LabeledSlider("Words at a time: ${s.chunkSize}", s.chunkSize.toFloat(), 1f..5f, steps = 3) { v -> set { it.copy(chunkSize = v.toInt()) } }
                ToggleRow("Smart pacing", "Hold longer on long words, commas and sentence ends", s.smartPacing) { v -> set { it.copy(smartPacing = v) } }
                ToggleRow("Pause between paragraphs", "A short rest at the end of each paragraph", s.paragraphPause) { v -> set { it.copy(paragraphPause = v) } }
                ToggleRow("Quicker small words", "Flash common short words ('the', 'of', 'and') faster", s.stopwordQuickening) { v -> set { it.copy(stopwordQuickening = v) } }
                ToggleRow("Ramp up", "Start at 60% speed and ease up to full speed", s.rampUp) { v -> set { it.copy(rampUp = v) } }
                LabeledSlider(
                    if (s.countdownSeconds == 0) "Countdown before reading: off" else "Countdown before reading: ${s.countdownSeconds}s",
                    s.countdownSeconds.toFloat(), 0f..5f, steps = 4,
                ) { v -> set { it.copy(countdownSeconds = v.toInt()) } }
                LabeledSlider(
                    if (s.rewindOnResume == 0) "Rewind when resuming: off" else "Rewind when resuming: ${s.rewindOnResume} words",
                    s.rewindOnResume.toFloat(), 0f..20f,
                ) { v -> set { it.copy(rewindOnResume = v.toInt()) } }
                LabeledSlider("Skip buttons jump: ${s.skipStep} words", s.skipStep.toFloat(), 1f..50f) { v -> set { it.copy(skipStep = v.toInt()) } }

                Section("Theme")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReaderTheme.entries.forEach { t ->
                        FilterChip(selected = s.theme == t, onClick = { set { it.copy(theme = t) } }, label = { Text(t.label) })
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ToggleRow("Wallpaper colours", "Use your device's colours with the System, Light and Dark themes", s.dynamicColor) { v -> set { it.copy(dynamicColor = v) } }
                }

                Section("Text style")
                Text("Font", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderFont.entries.forEach { f ->
                        FilterChip(selected = s.font == f, onClick = { set { it.copy(font = f) } }, label = { Text(f.label) })
                    }
                }
                LabeledSlider("Text size: ${s.fontSizeSp}", s.fontSizeSp.toFloat(), ReaderSettings.MIN_FONT_SP.toFloat()..ReaderSettings.MAX_FONT_SP.toFloat()) { v ->
                    set { it.copy(fontSizeSp = v.toInt()) }
                }
                LabeledSlider("Letter spacing: ${s.letterSpacingPercent}%", s.letterSpacingPercent.toFloat(), 0f..40f, steps = 7) { v ->
                    set { it.copy(letterSpacingPercent = v.toInt()) }
                }
                ToggleRow("Bold words", null, s.boldWord) { v -> set { it.copy(boldWord = v) } }

                Section("Focus letter")
                Text("Placement", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordAlignment.entries.forEach { a ->
                        FilterChip(selected = s.alignment == a, onClick = { set { it.copy(alignment = a) } }, label = { Text(a.label) })
                    }
                }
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
                ToggleRow("Guide marks", "Small ticks above and below the focus point", s.guideMarks) { v -> set { it.copy(guideMarks = v) } }
                ToggleRow("Peripheral words", "Fade the previous and next word in at the sides, so you stay oriented without losing flow", s.peripheralWords) { v -> set { it.copy(peripheralWords = v) } }

                Section("Reading screen")
                ToggleRow("Reading snippet", "A line of upcoming words below the flashed word, with the one you're on highlighted", s.showUpcomingSnippet) { v -> set { it.copy(showUpcomingSnippet = v) } }
                ToggleRow("Show sentence when paused", "See the words around where you stopped", s.showContext) { v -> set { it.copy(showContext = v) } }
                ToggleRow("Progress bar", null, s.showProgress) { v -> set { it.copy(showProgress = v) } }
                ToggleRow("Time remaining", null, s.showTimeRemaining) { v -> set { it.copy(showTimeRemaining = v) } }
                ToggleRow("Focus mode", "Hide everything but the words while reading", s.focusMode) { v -> set { it.copy(focusMode = v) } }
                ToggleRow("Tap to pause", "Tap anywhere on the words to play or pause", s.tapToPause) { v -> set { it.copy(tapToPause = v) } }
                ToggleRow("Keep screen on", "While reading", s.keepScreenOn) { v -> set { it.copy(keepScreenOn = v) } }

                Section("Accessibility")
                ToggleRow("Reduce motion", "Turn off fades and animations", s.reduceMotion) { v -> set { it.copy(reduceMotion = v) } }
                ToggleRow("Vibrate on play and pause", null, s.haptics) { v -> set { it.copy(haptics = v) } }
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

                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                TextButton(onClick = onOpenAbout) { Text("About RapidRead & privacy") }
            }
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

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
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
