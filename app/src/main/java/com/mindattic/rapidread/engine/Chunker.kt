package com.mindattic.rapidread.engine

/**
 * Splits raw text into display chunks and times each one.
 *
 * Besides plain fixed-WPM RSVP, every chunk's hold time can be weighted by its own length and
 * trailing punctuation (Smart Pacing), so long words and clause/sentence ends get a beat longer to
 * land; common stopwords can flash quicker; paragraph ends can hold longer; and playback can ramp
 * up to full speed over the first words after a start.
 */
object Chunker {

    /** Splits on whitespace, dropping empty tokens; punctuation stays attached to its word. */
    fun tokenize(text: String): List<String> =
        text.trim().split(WHITESPACE).filter { it.isNotEmpty() }

    /**
     * Tokenizes [text] and also records which word indices end a paragraph (a blank line, or a
     * single line break after sentence-ending punctuation), so chunks never straddle two paragraphs
     * and paragraph ends can get a longer pause.
     */
    fun tokenizeDocument(text: String): Document {
        val words = ArrayList<String>()
        val paragraphEnds = HashSet<Int>()
        val paragraphs = text.replace("\r\n", "\n").replace('\r', '\n').split(PARAGRAPH_BREAK)
        for (paragraph in paragraphs) {
            val lines = paragraph.split('\n')
            for (line in lines) {
                val lineWords = tokenize(line)
                if (lineWords.isEmpty()) continue
                words.addAll(lineWords)
                // A short line that ends a sentence (heading, list item, dialogue) reads as its own paragraph.
                if (lines.size > 1 && lineWords.last().endsWithAny(".", "!", "?", ":", "…")) {
                    paragraphEnds.add(words.size - 1)
                }
            }
            if (words.isNotEmpty()) paragraphEnds.add(words.size - 1)
        }
        return Document(words, paragraphEnds)
    }

    /** Groups words into chunks of [chunkSize] words each (the last chunk may be shorter). */
    fun chunk(words: List<String>, chunkSize: Int): List<Chunk> = chunk(words, chunkSize, emptySet())

    /**
     * Groups words into chunks of up to [chunkSize] words, never letting a chunk run past a
     * paragraph end or a sentence end when [chunkSize] > 1, so each flash is one coherent phrase.
     */
    fun chunk(words: List<String>, chunkSize: Int, paragraphEnds: Set<Int>): List<Chunk> {
        require(chunkSize >= 1) { "chunkSize must be >= 1" }
        if (words.isEmpty()) return emptyList()
        if (chunkSize == 1) return words.mapIndexed { i, w -> Chunk(listOf(w), startWord = i, endsParagraph = i in paragraphEnds) }
        if (paragraphEnds.isEmpty()) {
            return words.chunked(chunkSize).mapIndexed { i, ws -> Chunk(ws, startWord = i * chunkSize) }
        }
        val chunks = ArrayList<Chunk>()
        var start = 0
        while (start < words.size) {
            var end = start
            while (end < words.size - 1 && end - start + 1 < chunkSize && end !in paragraphEnds &&
                !words[end].endsWithAny(".", "!", "?", "…")
            ) {
                end++
            }
            chunks.add(Chunk(words.subList(start, end + 1).toList(), startWord = start, endsParagraph = end in paragraphEnds))
            start = end + 1
        }
        return chunks
    }

    /**
     * How long [chunk] should stay on screen at [wpm], in milliseconds.
     *
     * Base time is the standard RSVP formula (60_000 / wpm * wordsInChunk). With Smart Pacing:
     * - each word over 6 letters adds 8% of the base, up to +40% for a very long word
     * - a comma/semicolon/colon on the chunk's last word adds 20%
     * - a sentence-ending mark (. ! ? or an ellipsis) adds 45%, giving the eye a real beat to rest
     */
    fun holdTimeMs(chunk: Chunk, wpm: Int, smartPacing: Boolean): Long =
        holdTimeMs(chunk, wpm, PacingOptions(smartPacing = smartPacing))

    fun holdTimeMs(chunk: Chunk, wpm: Int, options: PacingOptions): Long {
        require(wpm > 0) { "wpm must be > 0" }
        val base = 60_000.0 / wpm * chunk.words.size

        var multiplier = 1.0
        if (options.smartPacing) {
            val longestWord = chunk.words.maxOf { it.trimEnd(*TRAILING_PUNCTUATION).length }
            if (longestWord > 6) {
                val extraLetters = (longestWord - 6).coerceAtMost(5)
                multiplier += extraLetters * 0.08
            }
            val lastWord = chunk.words.last()
            when {
                lastWord.endsWithAny(".", "!", "?", "...", "…") -> multiplier += 0.45
                lastWord.endsWithAny(",", ";", ":", "—", "-") -> multiplier += 0.20
            }
        }
        if (options.stopwordQuickening && chunk.words.all { isStopword(it) }) {
            // Short function words are recognised almost instantly; flash them at 60% of their slot.
            multiplier *= 0.6
        }
        if (options.paragraphPause && chunk.endsParagraph) multiplier += 0.8
        return (base * multiplier).toLong().coerceAtLeast(1)
    }

    /**
     * Speed multiplier for ramp-up: starts at [RAMP_START_FRACTION] of the target speed and reaches
     * full speed after [rampWords] words since playback started, so the first words aren't a shock.
     */
    fun rampFactor(wordsSinceStart: Int, rampWords: Int = DEFAULT_RAMP_WORDS): Double {
        if (rampWords <= 0 || wordsSinceStart >= rampWords) return 1.0
        val t = wordsSinceStart.toDouble() / rampWords
        return RAMP_START_FRACTION + (1.0 - RAMP_START_FRACTION) * t
    }

    /**
     * The Optimal Recognition Point: the letter index (within the chunk's displayed text) the eye
     * should land on without moving, so a single flashed word can be read with zero saccades.
     * Roughly 30-40% into the word, ignoring leading quotes/brackets.
     */
    fun orpIndex(displayText: String, vowelFocus: Boolean = false): Int {
        val len = displayText.length
        if (len <= 1) return 0
        val lead = displayText.indexOfFirst { it.isLetterOrDigit() }.let { if (it < 0) 0 else it }
        val core = displayText.trimEnd(*TRAILING_PUNCTUATION).length - lead
        val coreLen = if (core <= 0) len else core
        val fraction = when {
            coreLen <= 1 -> 0.0
            coreLen <= 5 -> 0.30
            coreLen <= 9 -> 0.35
            else -> 0.40
        }
        val base = (lead + (coreLen * fraction).toInt()).coerceIn(0, len - 1)
        if (!vowelFocus) return base
        return nearestVowel(displayText, base, lead, (lead + coreLen - 1).coerceAtMost(len - 1)) ?: base
    }

    /**
     * The vowel closest to [base] within [rangeStart]..[rangeEnd], searching outward so ties favour
     * the letter just after [base] (the reading direction). A vowel is an easier, more natural spot
     * for the eye to fix on than an arbitrary letter index.
     */
    private fun nearestVowel(text: String, base: Int, rangeStart: Int, rangeEnd: Int): Int? {
        if (rangeStart > rangeEnd) return null
        val maxDistance = maxOf(base - rangeStart, rangeEnd - base)
        for (distance in 0..maxDistance) {
            val right = base + distance
            if (right in rangeStart..rangeEnd && text[right].lowercaseChar() in VOWELS) return right
            val left = base - distance
            if (distance != 0 && left in rangeStart..rangeEnd && text[left].lowercaseChar() in VOWELS) return left
        }
        return null
    }

    /** Index of the first word of the sentence containing [wordIndex] (or the previous one if already at its start). */
    fun previousSentenceStart(words: List<String>, wordIndex: Int): Int {
        if (words.isEmpty()) return 0
        val w = wordIndex.coerceIn(0, words.size - 1)
        var start = w
        while (start > 0 && !isSentenceEnd(words[start - 1])) start--
        if (start < w || start == 0) return start
        // Already at a sentence start: go back to the start of the previous sentence.
        var i = start - 1
        while (i > 0 && !isSentenceEnd(words[i - 1])) i--
        return i
    }

    /** Index of the first word of the sentence after the one containing [wordIndex]. */
    fun nextSentenceStart(words: List<String>, wordIndex: Int): Int {
        if (words.isEmpty()) return 0
        var i = wordIndex.coerceIn(0, words.size - 1)
        while (i < words.size - 1 && !isSentenceEnd(words[i])) i++
        return (i + 1).coerceAtMost(words.size - 1)
    }

    /** The words of the sentence around [wordIndex], and the index of [wordIndex] within it. */
    fun sentenceAround(words: List<String>, wordIndex: Int, maxWords: Int = 40): Pair<List<String>, Int> {
        if (words.isEmpty()) return emptyList<String>() to 0
        val idx = wordIndex.coerceIn(0, words.size - 1)
        var start = idx
        while (start > 0 && !isSentenceEnd(words[start - 1]) && idx - start < maxWords / 2) start--
        var end = idx
        while (end < words.size - 1 && !isSentenceEnd(words[end]) && end - idx < maxWords / 2) end++
        return words.subList(start, end + 1) to (idx - start)
    }

    fun isSentenceEnd(word: String): Boolean =
        word.trimEnd('"', '\'', ')', ']', '”', '’').endsWithAny(".", "!", "?", "…")

    fun isStopword(word: String): Boolean =
        word.trim(*TRAILING_PUNCTUATION, '"', '(', '[', '“', '‘').lowercase() in STOPWORDS

    const val DEFAULT_RAMP_WORDS = 30
    private const val RAMP_START_FRACTION = 0.6

    private val WHITESPACE = Regex("\\s+")
    private val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

    private val TRAILING_PUNCTUATION =
        charArrayOf('.', ',', ';', ':', '!', '?', '…', '"', '\'', ')', ']', '”', '’')

    private val VOWELS = charArrayOf('a', 'e', 'i', 'o', 'u')

    private val STOPWORDS = setOf(
        "a", "an", "the", "and", "or", "but", "nor", "so", "of", "to", "in", "on", "at", "by", "for",
        "with", "as", "is", "it", "its", "be", "was", "are", "were", "am", "i", "if", "do", "did",
        "has", "had", "have", "he", "she", "we", "you", "they", "me", "him", "her", "us", "them",
        "my", "our", "your", "his", "their", "this", "that", "these", "those", "from", "up", "not",
        "no", "than", "then", "there", "into", "out", "over", "just", "too", "very", "can", "will",
    )

    private fun String.endsWithAny(vararg suffixes: String) = suffixes.any { endsWith(it) }
}

/** A tokenized document: its words in order and the indices of the words that end a paragraph. */
data class Document(val words: List<String>, val paragraphEnds: Set<Int>)

/** Optional timing adjustments on top of the plain RSVP formula. */
data class PacingOptions(
    val smartPacing: Boolean = true,
    val stopwordQuickening: Boolean = false,
    val paragraphPause: Boolean = false,
)

/** One screenful of the reader: 1..chunkSize words shown together, joined with a single space. */
data class Chunk(
    val words: List<String>,
    /** Index of this chunk's first word in the whole document. */
    val startWord: Int = 0,
    val endsParagraph: Boolean = false,
) {
    val displayText: String get() = words.joinToString(" ")
}
