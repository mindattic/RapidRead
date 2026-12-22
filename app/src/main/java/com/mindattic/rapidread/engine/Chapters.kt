package com.mindattic.rapidread.engine

/** One chapter (or section) of a document: its words are [startWord] until [endWord]. */
data class Chapter(val title: String, val startWord: Int, val endWord: Int) {
    val wordCount: Int get() = endWord - startWord
}

/**
 * Finds the chapters of a document from its heading lines, so a whole book can be navigated a
 * chapter at a time. It works on the plain text every importer produces, so it needs no format
 * support and also covers texts already saved in the library.
 *
 * Numbered headings ("CHAPTER IV", "Part Two: The Sea", or a bare "I", "II", "III" sequence) win. A
 * document without them falls back to standalone lines that look like headings, as in an article.
 * Tables of contents and page headers repeated by a PDF are not mistaken for chapters.
 */
object Chapters {

    /** The chapters of [text] in order, covering every word, or an empty list when it has fewer than two headings. */
    fun detect(text: String): List<Chapter> {
        val lines = readLines(text)
        if (lines.isEmpty()) return emptyList()
        val totalWords = lines.last().let { it.startWord + it.wordCount }

        val numbered = lines.indices.filter { isNumberedHeading(lines, it) }
        val roman = romanSequence(lines)
        val named = lines.indices.filter { isNamedHeading(lines[it]) }
        val primary = (numbered + roman).distinct()
        val headingLines =
            if (primary.size >= 2) primary + named
            else primary + named + lines.indices.filter { isPlainHeading(lines, it) }

        val headings = headingLines.distinct().sorted().map { toHeading(lines, it) }
        return toChapters(mergeShortSections(dropRepeats(headings), totalWords), totalWords)
    }

    /** Index of the chapter holding [wordIndex], or -1 when there are no chapters. */
    fun indexAt(chapters: List<Chapter>, wordIndex: Int): Int {
        if (chapters.isEmpty()) return -1
        return chapters.indexOfLast { it.startWord <= wordIndex }.coerceAtLeast(0)
    }

    // ---- Lines -----------------------------------------------------------------------------

    /** A line with words on it. [startWord] counts words exactly as [Chunker.tokenizeDocument] does. */
    private class Line(val words: List<String>, val startWord: Int, val blankBefore: Boolean) {
        val text = words.joinToString(" ")
        val wordCount get() = words.size
        var blankAfter = true
    }

    private fun readLines(text: String): List<Line> {
        val lines = ArrayList<Line>()
        var wordIndex = 0
        var blankBefore = true
        for (raw in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            val words = Chunker.tokenize(raw)
            if (words.isEmpty()) {
                blankBefore = true
                continue
            }
            if (!blankBefore) lines.last().blankAfter = false
            lines.add(Line(words, wordIndex, blankBefore))
            wordIndex += words.size
            blankBefore = false
        }
        return lines
    }

    private fun Line.isShort() = wordCount <= MAX_HEADING_WORDS && text.length <= MAX_HEADING_CHARS
    private fun Line.isAllCaps() = text.any { it.isLetter() } && text.none { it.isLowerCase() }

    // ---- What counts as a heading ------------------------------------------------------------

    /** "Chapter 3", "PART TWO", "Book IV: The Return". PDFs have no blank lines, so one isn't required. */
    private fun isNumberedHeading(lines: List<Line>, index: Int): Boolean {
        val line = lines[index]
        if (!line.isShort() || line.wordCount < 2) return false
        if (line.words[0].lowercase() !in DIVISIONS) return false
        if (!isNumber(line.words[1])) return false
        // "Part I played in it" and "Chapter 3 of the report" are prose, not headings.
        val next = line.words.getOrNull(2)
        val numberCloses = !line.words[1].last().isLetterOrDigit()
        if (next != null && !numberCloses && next.first().isLowerCase()) return false
        if (line.blankBefore || line.isAllCaps()) return true
        // Otherwise it may be the wrapped tail of a sentence: "...as we saw in / Chapter 3.", which
        // follows a full line. A heading follows a finished sentence, a page number or a short line.
        val previous = lines[index - 1]
        return Chunker.isSentenceEnd(previous.words.last()) || previous.text.length < MIN_WRAPPED_LINE_CHARS
    }

    private fun isNumber(word: String): Boolean {
        val w = word.trimEnd('.', ':', ',', ';', '-', '—', '–').lowercase()
        return w.isNotEmpty() && (w.all { it.isDigit() } || romanValue(w) != null || w in NUMBER_WORDS)
    }

    private fun isNamedHeading(line: Line): Boolean =
        line.blankBefore && line.blankAfter && line.text.trimEnd('.', ':').lowercase() in NAMED_SECTIONS

    /**
     * Bare roman headings ("II", "III. The Storm") are only trusted as a run that counts up from
     * one. Bare arabic numbers are left out: in a PDF they are page numbers.
     */
    private fun romanSequence(lines: List<Line>): List<Int> {
        val accepted = ArrayList<Int>()
        var run = ArrayList<Int>()
        fun endRun() {
            if (run.size >= 2) accepted.addAll(run)
            run = ArrayList()
        }
        for (i in lines.indices) {
            val line = lines[i]
            if (!line.isShort() || !line.blankBefore || !line.blankAfter) continue
            val first = line.words[0]
            if (line.wordCount > 1 && !first.endsWith('.')) continue
            val numeral = first.trimEnd('.')
            if (numeral.any { it.isLowerCase() }) continue
            val value = romanValue(numeral.lowercase()) ?: continue
            if (value == 1) endRun()
            if (value == run.size + 1) run.add(i)
        }
        endRun()
        return accepted
    }

    /** A standalone line that reads as a heading: capitals, or an unpunctuated line above a real paragraph. */
    private fun isPlainHeading(lines: List<Line>, index: Int): Boolean {
        val line = lines[index]
        if (!line.isShort() || !line.blankBefore || !line.blankAfter) return false
        if (line.text.count { it.isLetter() } < 3) return false
        if (line.isAllCaps()) return true
        if (!line.text.first().isUpperCase() && !line.text.first().isDigit()) return false
        if (line.text.last() in SENTENCE_PUNCTUATION) return false
        return paragraphWords(lines, index + 1) >= MIN_PARAGRAPH_WORDS
    }

    private fun paragraphWords(lines: List<Line>, start: Int): Int {
        var words = 0
        for (i in start until lines.size) {
            words += lines[i].wordCount
            if (lines[i].blankAfter) break
        }
        return words
    }

    // ---- Headings to chapters ----------------------------------------------------------------

    private class Heading(val title: String, val startWord: Int, val wordCount: Int)

    /** A heading that is only a number takes the short line below it as its name. */
    private fun toHeading(lines: List<Line>, index: Int): Heading {
        val line = lines[index]
        val isBareNumber = line.wordCount == 1 && romanValue(line.text.trimEnd('.').lowercase()) != null ||
            line.wordCount == 2 && line.words[0].lowercase() in DIVISIONS && isNumber(line.words[1])
        val name = lines.getOrNull(index + 1)?.takeIf {
            isBareNumber && it.isShort() && it.blankAfter && it.words[0].lowercase() !in DIVISIONS &&
                (it.isAllCaps() || it.text.first().isUpperCase() && it.text.last() !in NOT_A_NAME_END)
        } ?: return Heading(line.text, line.startWord, line.wordCount)
        val separator = if (line.text.last().isLetterOrDigit()) ": " else " "
        return Heading(line.text + separator + name.text, line.startWord, line.wordCount + name.wordCount)
    }

    /**
     * A PDF prints the chapter's name at the top of every page, so only its first appearance counts.
     * A line already used as the name of the heading above it isn't a heading of its own either.
     */
    private fun dropRepeats(headings: List<Heading>): List<Heading> {
        val kept = ArrayList<Heading>()
        for (heading in headings) {
            val last = kept.lastOrNull()
            if (last != null && heading.startWord < last.startWord + last.wordCount) continue
            if (last != null && heading.title.equals(last.title, ignoreCase = true)) continue
            kept.add(heading)
        }
        return kept
    }

    /**
     * Resolves headings with almost nothing under them. One directly above another is a part title,
     * so the two are joined ("BOOK ONE · CHAPTER I"). A longer run is a table of contents, so only
     * the heading that finally has text is kept. Any left at the very end ("THE END") are dropped.
     */
    private fun mergeShortSections(headings: List<Heading>, totalWords: Int): List<Heading> {
        val kept = ArrayList<Heading>()
        val pending = ArrayList<Heading>()
        headings.forEachIndexed { i, heading ->
            val end = headings.getOrNull(i + 1)?.startWord ?: totalWords
            if (end - heading.startWord - heading.wordCount < MIN_SECTION_WORDS) {
                pending.add(heading)
                return@forEachIndexed
            }
            val above = pending.singleOrNull()
            kept.add(if (above == null) heading else Heading("${above.title} · ${heading.title}", above.startWord, heading.wordCount))
            pending.clear()
        }
        return kept
    }

    private fun toChapters(headings: List<Heading>, totalWords: Int): List<Chapter> {
        if (headings.size < 2) return emptyList()
        val chapters = ArrayList<Chapter>()
        headings.forEachIndexed { i, heading ->
            var start = heading.startWord
            if (i == 0 && start > 0) {
                // A line or two before the first heading joins it; real front matter gets its own entry.
                if (start < MIN_SECTION_WORDS) start = 0 else chapters.add(Chapter(FRONT_MATTER_TITLE, 0, start))
            }
            chapters.add(Chapter(heading.title, start, headings.getOrNull(i + 1)?.startWord ?: totalWords))
        }
        return chapters
    }

    // ---- Numbers ---------------------------------------------------------------------------

    /** The value of a lowercase roman numeral in standard form, or null if [numeral] isn't one. */
    private fun romanValue(numeral: String): Int? {
        if (numeral.isEmpty() || !ROMAN.matches(numeral)) return null
        var total = 0
        for (i in numeral.indices) {
            val value = ROMAN_DIGITS.getValue(numeral[i])
            val next = numeral.getOrNull(i + 1)?.let(ROMAN_DIGITS::getValue) ?: 0
            total += if (value < next) -value else value
        }
        return total
    }

    const val FRONT_MATTER_TITLE = "Beginning"

    private const val MAX_HEADING_WORDS = 12
    private const val MAX_HEADING_CHARS = 90
    private const val MIN_WRAPPED_LINE_CHARS = 40
    private const val MIN_SECTION_WORDS = 20
    private const val MIN_PARAGRAPH_WORDS = 25

    // A chapter's name may ask or exclaim ("Who Stole the Tarts?"); a sentence of prose ends otherwise.
    private const val NOT_A_NAME_END = ".,;:…\"”’"
    private const val SENTENCE_PUNCTUATION = ".,;:!?…\"”’"

    private val ROMAN = Regex("(c{0,3})(xc|xl|l?x{0,3})(ix|iv|v?i{0,3})")
    private val ROMAN_DIGITS = mapOf('i' to 1, 'v' to 5, 'x' to 10, 'l' to 50, 'c' to 100)

    private val DIVISIONS = setOf(
        "chapter", "part", "book", "volume", "section", "act", "scene", "canto", "stave", "letter", "adventure", "appendix",
    )
    private val NAMED_SECTIONS = setOf(
        "prologue", "epilogue", "preface", "introduction", "foreword", "afterword", "conclusion", "appendix",
    )
    private val NUMBER_WORDS = setOf(
        "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
        "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty", "thirty",
        "forty", "fifty", "first", "second", "third", "fourth", "fifth", "the",
    )
}
