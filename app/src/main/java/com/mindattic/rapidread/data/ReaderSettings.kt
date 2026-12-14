package com.mindattic.rapidread.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rapidread_settings")

/** Colour schemes. SYSTEM follows the device's light/dark setting. */
enum class ReaderTheme(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    BLACK("Black (AMOLED)"),
    SEPIA("Sepia"),
    PAPER("Paper"),
    HIGH_CONTRAST_DARK("High contrast dark"),
    HIGH_CONTRAST_LIGHT("High contrast light"),
    SOLARIZED_LIGHT("Solarized light"),
    SOLARIZED_DARK("Solarized dark"),
    MIDNIGHT("Midnight blue"),
    FOREST("Forest"),
}

/** Typeface for the flashed word. Uses the device's own font families: nothing to license or download. */
enum class ReaderFont(val label: String) {
    SANS("Sans serif"),
    SERIF("Serif"),
    MONO("Monospace"),
    CONDENSED("Condensed"),
    ROUNDED("Light"),
}

/** Colour of the Optimal Recognition Point letter. THEME uses the theme's accent; NONE turns highlighting off. */
enum class OrpColor(val label: String, val argb: Long?) {
    THEME("Theme accent", null),
    RED("Red", 0xFFE53935),
    ORANGE("Orange", 0xFFFB8C00),
    YELLOW("Yellow", 0xFFFDD835),
    GREEN("Green", 0xFF43A047),
    BLUE("Blue", 0xFF1E88E5),
    PURPLE("Purple", 0xFF8E24AA),
    CUSTOM("Custom", null),
    NONE("No highlight", null),
}

/** Where the flashed text sits: pinned on its ORP letter (no eye movement) or simply centred. */
enum class WordAlignment(val label: String) { ORP("Pin the focus letter"), CENTER("Centre the word") }

// Ids of things the user can pin onto the reader screen for quick access are plain strings: a
// single control's id (e.g. "wpm", "smart_pacing") or a whole section's id ("section:Speed") to
// keep its category and every one of its controls together. The registry that resolves an id to
// what it renders lives in the UI layer (ui/SettingsScreen.kt), next to the controls themselves.

data class ReaderSettings(
    // Speed & pacing
    val wpm: Int = 200,
    val chunkSize: Int = 1,
    val smartPacing: Boolean = true,
    val stopwordQuickening: Boolean = false,
    val paragraphPause: Boolean = true,
    val rampUp: Boolean = true,
    val countdownSeconds: Int = 0,
    val rewindOnResume: Int = 0,
    val skipStep: Int = 10,
    // Look
    val theme: ReaderTheme = ReaderTheme.SYSTEM,
    val dynamicColor: Boolean = false,
    val font: ReaderFont = ReaderFont.SANS,
    val fontSizeSp: Int = 44,
    val boldWord: Boolean = false,
    val letterSpacingPercent: Int = 0,
    val orpColor: OrpColor = OrpColor.THEME,
    /** The colour dialled in via sliders/hex when [orpColor] is CUSTOM. ARGB, e.g. 0xFFE53935. */
    val customOrpColorArgb: Long = 0xFFE53935,
    val alignment: WordAlignment = WordAlignment.ORP,
    val vowelFocus: Boolean = true,
    val guideMarks: Boolean = true,
    val peripheralWords: Boolean = false,
    val scrollTransition: Boolean = false,
    val showUpcomingSnippet: Boolean = true,
    val showContext: Boolean = true,
    val showProgress: Boolean = true,
    val showTimeRemaining: Boolean = true,
    // Behaviour & accessibility
    val focusMode: Boolean = false,
    val keepScreenOn: Boolean = true,
    val tapToPause: Boolean = true,
    val haptics: Boolean = true,
    val reduceMotion: Boolean = false,
    /** Ids (see [PinnableSetting]) of the quick toggles the user has pinned onto the reader screen, in display order. */
    val pinnedSettings: List<String> = emptyList(),
) {
    companion object {
        /** Matches the widest range among the RSVP readers RapidRead is measured against. */
        const val MIN_WPM = 100
        const val MAX_WPM = 1000
        const val WPM_STEP = 25
        const val MIN_CHUNK_SIZE = 1
        const val MAX_CHUNK_SIZE = 5
        const val MIN_FONT_SP = 20
        const val MAX_FONT_SP = 96
        val WPM_PRESETS = listOf(100, 200, 300, 400, 500, 600)
    }
}

/** Persists reader preferences with DataStore, so every option survives a restart. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val WPM = intPreferencesKey("wpm")
        val CHUNK_SIZE = intPreferencesKey("chunk_size")
        val SMART_PACING = booleanPreferencesKey("smart_pacing")
        val STOPWORDS = booleanPreferencesKey("stopword_quickening")
        val PARAGRAPH_PAUSE = booleanPreferencesKey("paragraph_pause")
        val RAMP_UP = booleanPreferencesKey("ramp_up")
        val COUNTDOWN = intPreferencesKey("countdown_seconds")
        val REWIND_ON_RESUME = intPreferencesKey("rewind_on_resume")
        val SKIP_STEP = intPreferencesKey("skip_step")
        val THEME = stringPreferencesKey("theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FONT = stringPreferencesKey("font")
        val FONT_SIZE = intPreferencesKey("font_size_sp")
        val BOLD = booleanPreferencesKey("bold_word")
        val LETTER_SPACING = intPreferencesKey("letter_spacing_percent")
        val ORP_COLOR = stringPreferencesKey("orp_color")
        val CUSTOM_ORP_COLOR = longPreferencesKey("custom_orp_color")
        val ALIGNMENT = stringPreferencesKey("alignment")
        val VOWEL_FOCUS = booleanPreferencesKey("vowel_focus")
        val GUIDES = booleanPreferencesKey("guide_marks")
        val PERIPHERAL_WORDS = booleanPreferencesKey("peripheral_words")
        val SCROLL_TRANSITION = booleanPreferencesKey("scroll_transition")
        val UPCOMING_SNIPPET = booleanPreferencesKey("show_upcoming_snippet")
        val CONTEXT = booleanPreferencesKey("show_context")
        val PROGRESS = booleanPreferencesKey("show_progress")
        val TIME_REMAINING = booleanPreferencesKey("show_time_remaining")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val TAP_TO_PAUSE = booleanPreferencesKey("tap_to_pause")
        val HAPTICS = booleanPreferencesKey("haptics")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val PINNED_SETTINGS = stringPreferencesKey("pinned_settings")
    }

    val settings: Flow<ReaderSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (ReaderSettings) -> ReaderSettings) {
        context.dataStore.edit { prefs ->
            val s = transform(prefs.toSettings())
            prefs[Keys.WPM] = s.wpm.coerceIn(ReaderSettings.MIN_WPM, ReaderSettings.MAX_WPM)
            prefs[Keys.CHUNK_SIZE] = s.chunkSize.coerceIn(ReaderSettings.MIN_CHUNK_SIZE, ReaderSettings.MAX_CHUNK_SIZE)
            prefs[Keys.SMART_PACING] = s.smartPacing
            prefs[Keys.STOPWORDS] = s.stopwordQuickening
            prefs[Keys.PARAGRAPH_PAUSE] = s.paragraphPause
            prefs[Keys.RAMP_UP] = s.rampUp
            prefs[Keys.COUNTDOWN] = s.countdownSeconds.coerceIn(0, 5)
            prefs[Keys.REWIND_ON_RESUME] = s.rewindOnResume.coerceIn(0, 20)
            prefs[Keys.SKIP_STEP] = s.skipStep.coerceIn(1, 50)
            prefs[Keys.THEME] = s.theme.name
            prefs[Keys.DYNAMIC_COLOR] = s.dynamicColor
            prefs[Keys.FONT] = s.font.name
            prefs[Keys.FONT_SIZE] = s.fontSizeSp.coerceIn(ReaderSettings.MIN_FONT_SP, ReaderSettings.MAX_FONT_SP)
            prefs[Keys.BOLD] = s.boldWord
            prefs[Keys.LETTER_SPACING] = s.letterSpacingPercent.coerceIn(0, 40)
            prefs[Keys.ORP_COLOR] = s.orpColor.name
            prefs[Keys.CUSTOM_ORP_COLOR] = s.customOrpColorArgb
            prefs[Keys.ALIGNMENT] = s.alignment.name
            prefs[Keys.VOWEL_FOCUS] = s.vowelFocus
            prefs[Keys.GUIDES] = s.guideMarks
            prefs[Keys.PERIPHERAL_WORDS] = s.peripheralWords
            prefs[Keys.SCROLL_TRANSITION] = s.scrollTransition
            prefs[Keys.UPCOMING_SNIPPET] = s.showUpcomingSnippet
            prefs[Keys.CONTEXT] = s.showContext
            prefs[Keys.PROGRESS] = s.showProgress
            prefs[Keys.TIME_REMAINING] = s.showTimeRemaining
            prefs[Keys.FOCUS_MODE] = s.focusMode
            prefs[Keys.KEEP_SCREEN_ON] = s.keepScreenOn
            prefs[Keys.TAP_TO_PAUSE] = s.tapToPause
            prefs[Keys.HAPTICS] = s.haptics
            prefs[Keys.REDUCE_MOTION] = s.reduceMotion
            prefs[Keys.PINNED_SETTINGS] = s.pinnedSettings.joinToString(",")
        }
    }

    /** Puts every option back to its default. */
    suspend fun reset() = update { ReaderSettings() }

    suspend fun setWpm(wpm: Int) = update { it.copy(wpm = wpm) }
    suspend fun setChunkSize(size: Int) = update { it.copy(chunkSize = size) }
    suspend fun setSmartPacing(enabled: Boolean) = update { it.copy(smartPacing = enabled) }
    suspend fun setTheme(theme: ReaderTheme) = update { it.copy(theme = theme) }

    private fun Preferences.toSettings(): ReaderSettings {
        val d = ReaderSettings()
        return ReaderSettings(
            wpm = this[Keys.WPM] ?: d.wpm,
            chunkSize = this[Keys.CHUNK_SIZE] ?: d.chunkSize,
            smartPacing = this[Keys.SMART_PACING] ?: d.smartPacing,
            stopwordQuickening = this[Keys.STOPWORDS] ?: d.stopwordQuickening,
            paragraphPause = this[Keys.PARAGRAPH_PAUSE] ?: d.paragraphPause,
            rampUp = this[Keys.RAMP_UP] ?: d.rampUp,
            countdownSeconds = this[Keys.COUNTDOWN] ?: d.countdownSeconds,
            rewindOnResume = this[Keys.REWIND_ON_RESUME] ?: d.rewindOnResume,
            skipStep = this[Keys.SKIP_STEP] ?: d.skipStep,
            theme = enumOr(this[Keys.THEME], d.theme),
            dynamicColor = this[Keys.DYNAMIC_COLOR] ?: d.dynamicColor,
            font = enumOr(this[Keys.FONT], d.font),
            fontSizeSp = this[Keys.FONT_SIZE] ?: d.fontSizeSp,
            boldWord = this[Keys.BOLD] ?: d.boldWord,
            letterSpacingPercent = this[Keys.LETTER_SPACING] ?: d.letterSpacingPercent,
            orpColor = enumOr(this[Keys.ORP_COLOR], d.orpColor),
            customOrpColorArgb = this[Keys.CUSTOM_ORP_COLOR] ?: d.customOrpColorArgb,
            alignment = enumOr(this[Keys.ALIGNMENT], d.alignment),
            vowelFocus = this[Keys.VOWEL_FOCUS] ?: d.vowelFocus,
            guideMarks = this[Keys.GUIDES] ?: d.guideMarks,
            peripheralWords = this[Keys.PERIPHERAL_WORDS] ?: d.peripheralWords,
            scrollTransition = this[Keys.SCROLL_TRANSITION] ?: d.scrollTransition,
            showUpcomingSnippet = this[Keys.UPCOMING_SNIPPET] ?: d.showUpcomingSnippet,
            showContext = this[Keys.CONTEXT] ?: d.showContext,
            showProgress = this[Keys.PROGRESS] ?: d.showProgress,
            showTimeRemaining = this[Keys.TIME_REMAINING] ?: d.showTimeRemaining,
            focusMode = this[Keys.FOCUS_MODE] ?: d.focusMode,
            keepScreenOn = this[Keys.KEEP_SCREEN_ON] ?: d.keepScreenOn,
            tapToPause = this[Keys.TAP_TO_PAUSE] ?: d.tapToPause,
            haptics = this[Keys.HAPTICS] ?: d.haptics,
            reduceMotion = this[Keys.REDUCE_MOTION] ?: d.reduceMotion,
            pinnedSettings = this[Keys.PINNED_SETTINGS]?.takeIf { it.isNotBlank() }?.split(",") ?: d.pinnedSettings,
        )
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: default
}
