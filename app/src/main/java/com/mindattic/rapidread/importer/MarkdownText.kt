package com.mindattic.rapidread.importer

/** Markdown to plain text: the words without the markup characters a speed reader would flash. */
internal object MarkdownText {

    private val FENCE = Regex("""^\s{0,3}(```|~~~).*$""")
    private val RULE = Regex("""^\s{0,3}([-*_=]\s*){3,}$""")
    private val REFERENCE_DEFINITION = Regex("""^\s{0,3}\[[^\]]+]:\s+\S+.*$""")
    private val HEADING = Regex("""^\s{0,3}#{1,6}(\s+|$)""")
    private val HEADING_CLOSE = Regex("""\s+#+\s*$""")
    private val BLOCKQUOTE = Regex("""^\s*(>\s?)+""")
    private val LIST_MARKER = Regex("""^\s*([-*+]|\d+[.)])\s+(\[[ xX]]\s+)?""")
    private val ESCAPE = Regex("""\\([\\`*_{}\[\]()#+\-.!~|>])""")
    private val IMAGE = Regex("""!\[[^\]]*]\([^)]*\)|!\[[^\]]*]\[[^\]]*]""")
    private val LINK = Regex("""\[([^\]]*)]\([^)]*\)""")
    private val REFERENCE_LINK = Regex("""\[([^\]]+)]\[[^\]]*]""")
    private val AUTOLINK = Regex("""<((?:https?|mailto):[^>\s]+)>""")
    private val CODE = Regex("""`+([^`]*)`+""")
    private val BOLD = Regex("""(\*\*|__)(?=\S)(.+?)(?<=\S)\1""")
    private val STRIKE = Regex("""~~(.+?)~~""")
    private val ITALIC_STAR = Regex("""(?<![\w*])\*(?=\S)(.+?)(?<=\S)\*(?![\w*])""")
    private val ITALIC_UNDERSCORE = Regex("""(?<!\w)_(?=\S)(.+?)(?<=\S)_(?!\w)""")
    private val TABLE_SEPARATOR = Regex("""^\s*\|?\s*:?-+:?\s*(\|\s*:?-+:?\s*)*\|?\s*$""")

    /** Backslash-escaped characters are parked in the private-use area so the passes below leave them alone. */
    private const val PARKED = 0xE000

    fun toText(markdown: String): String {
        var inFence = false
        val lines = markdown.lines().mapNotNull { line ->
            if (FENCE.matches(line)) {
                inFence = !inFence
                return@mapNotNull null
            }
            if (inFence) return@mapNotNull line
            if (RULE.matches(line) || REFERENCE_DEFINITION.matches(line) || TABLE_SEPARATOR.matches(line)) return@mapNotNull ""
            var s = ESCAPE.replace(line) { (PARKED + it.groupValues[1][0].code).toChar().toString() }
            if (HEADING.containsMatchIn(s)) s = HEADING_CLOSE.replace(HEADING.replace(s, ""), "")
            s = BLOCKQUOTE.replace(s, "")
            s = LIST_MARKER.replace(s, "")
            s = IMAGE.replace(s, "")
            s = LINK.replace(s, "$1")
            s = REFERENCE_LINK.replace(s, "$1")
            s = AUTOLINK.replace(s, "$1")
            s = CODE.replace(s, "$1")
            s = BOLD.replace(s, "$2")
            s = STRIKE.replace(s, "$1")
            s = ITALIC_STAR.replace(s, "$1")
            s = ITALIC_UNDERSCORE.replace(s, "$1")
            s = s.replace("*", "").replace("`", "").replace('|', ' ')
            buildString(s.length) {
                for (ch in s) append(if (ch.code in PARKED..PARKED + 0x7F) (ch.code - PARKED).toChar() else ch)
            }
        }
        return lines.joinToString("\n")
    }
}
