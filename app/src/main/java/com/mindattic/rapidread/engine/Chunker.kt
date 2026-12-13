package com.mindattic.rapidread.engine

/**
 * Splits raw text into display chunks and times each one.
 *
 * This is where RapidRead earns the "beats the competition" part of the brief: besides plain
 * fixed-WPM RSVP (what Outread/AccelaReader do), every chunk's hold time is weighted by its own
 * length and trailing punctuation, so long words and clause/sentence ends get a beat longer to
 * land - closer to how ReadFast's "smart pacing" and Spreeder's paid tier behave, without a
 * subscription gate.
 */
object Chunker {

    /** Splits on whitespace, dropping empty tokens; punctuation stays attached to its word. */
    fun tokenize(text: String): List<String> =
        text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Groups words into chunks of [chunkSize] words each (the last chunk may be shorter). */
    fun chunk(words: List<String>, chunkSize: Int): List<Chunk> {
        require(chunkSize >= 1) { "chunkSize must be >= 1" }
        if (words.isEmpty()) return emptyList()
        return words.chunked(chunkSize).map { Chunk(it) }
    }

    /**
     * How long [chunk] should stay on screen at [wpm], in milliseconds.
     *
     * Base time is the standard RSVP formula (60_000 / wpm * wordsInChunk). On top of that:
     * - each word over 6 letters adds 8% of the base, up to +40% for a very long word
     * - a comma/semicolon/colon on the chunk's last word adds 20%
     * - a sentence-ending mark (. ! ? or an ellipsis) adds 45%, giving the eye a real beat to rest
     */
    fun holdTimeMs(chunk: Chunk, wpm: Int, smartPacing: Boolean): Long {
        require(wpm > 0) { "wpm must be > 0" }
        val base = 60_000.0 / wpm * chunk.words.size
        if (!smartPacing) return base.toLong().coerceAtLeast(1)

        var multiplier = 1.0
        val longestWord = chunk.words.maxOf { it.trimEnd(*TRAILING_PUNCTUATION).length }
        if (longestWord > 6) {
            val extraLetters = (longestWord - 6).coerceAtMost(5)
            multiplier += extraLetters * 0.08
        }
        val lastWord = chunk.words.last()
        when {
            lastWord.endsWithAny(".", "!", "?", "...", "…") -> multiplier += 0.45
            lastWord.endsWithAny(",", ";", ":") -> multiplier += 0.20
        }
        return (base * multiplier).toLong().coerceAtLeast(1)
    }

    /**
     * The Optimal Recognition Point: the letter index (within the chunk's displayed text) the eye
     * should land on without moving, so a single flashed word can be read with zero saccades - the
     * core Spritz/ReadFast trick. Roughly 35% into the word, biased slightly left for long words.
     */
    fun orpIndex(displayText: String): Int {
        val len = displayText.length
        if (len <= 1) return 0
        val fraction = when {
            len <= 5 -> 0.30
            len <= 9 -> 0.35
            else -> 0.40
        }
        return (len * fraction).toInt().coerceIn(0, len - 1)
    }

    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ';', ':', '!', '?', '…', '"', '\'', ')', ']')

    private fun String.endsWithAny(vararg suffixes: String) = suffixes.any { endsWith(it) }
}

/** One screenful of the reader: 1..chunkSize words shown together, joined with a single space. */
data class Chunk(val words: List<String>) {
    val displayText: String get() = words.joinToString(" ")
}
