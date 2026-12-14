package com.mindattic.rapidread.importer

import java.nio.charset.Charset

/** Basic RTF to plain text: strips control words and non-text destinations, keeps paragraphs. */
internal object RtfText {

    private val SKIPPED_DESTINATIONS = setOf(
        "fonttbl", "colortbl", "stylesheet", "info", "pict", "object", "themedata", "colorschememapping",
        "latentstyles", "datastore", "xmlnstbl", "listtable", "listoverridetable", "rsidtbl", "generator",
        "filetbl", "revtbl", "fldinst", "nonshppict", "header", "headerl", "headerr", "headerf",
        "footer", "footerl", "footerr", "footerf", "footnote", "bkmkstart", "bkmkend", "pgdsctbl",
    )
    private val SYMBOLS = mapOf(
        "emdash" to "—", "endash" to "–", "lquote" to "‘", "rquote" to "’",
        "ldblquote" to "“", "rdblquote" to "”", "bullet" to "•",
        "emspace" to " ", "enspace" to " ", "qmspace" to " ",
    )

    private class Group(val skip: Boolean, val unicodeSkip: Int)

    private fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'

    fun toText(rtf: String): String {
        val out = StringBuilder()
        var charset: Charset = charsetOrNull("windows-1252") ?: Charsets.ISO_8859_1
        val stack = ArrayDeque<Group>()
        var skip = false
        var unicodeSkip = 1
        var pendingSkip = 0
        var i = 0
        val n = rtf.length

        fun emit(text: String) {
            if (pendingSkip > 0) pendingSkip-- else if (!skip) out.append(text)
        }

        while (i < n) {
            val c = rtf[i]
            when (c) {
                '{' -> { stack.addLast(Group(skip, unicodeSkip)); i++ }
                '}' -> {
                    stack.removeLastOrNull()?.let { skip = it.skip; unicodeSkip = it.unicodeSkip }
                    pendingSkip = 0
                    i++
                }
                '\r', '\n' -> i++
                '\\' -> {
                    i++
                    if (i >= n) break
                    val d = rtf[i]
                    when {
                        d == '\'' -> {
                            val code = rtf.substring(i + 1, minOf(i + 3, n)).toIntOrNull(16)
                            i += 3
                            if (code != null) emit(String(byteArrayOf(code.toByte()), charset))
                        }
                        d.isAsciiLetter() -> {
                            val start = i
                            while (i < n && rtf[i].isAsciiLetter()) i++
                            val word = rtf.substring(start, i)
                            val paramStart = i
                            if (i < n && (rtf[i] == '-' || rtf[i].isDigit())) {
                                i++
                                while (i < n && rtf[i].isDigit()) i++
                            }
                            val param = rtf.substring(paramStart, i).toIntOrNull()
                            if (i < n && rtf[i] == ' ') i++
                            when {
                                word in SKIPPED_DESTINATIONS -> skip = true
                                word == "ansicpg" -> param?.let { charsetOrNull("windows-$it") ?: charsetOrNull("cp$it") }?.let { charset = it }
                                word == "uc" -> unicodeSkip = param ?: 1
                                skip -> {}
                                word == "u" && param != null -> {
                                    out.append((if (param < 0) param + 65536 else param).toChar())
                                    pendingSkip = unicodeSkip
                                }
                                word == "par" -> out.append("\n\n")
                                word == "line" || word == "row" || word == "page" || word == "sect" -> out.append('\n')
                                word == "tab" || word == "cell" -> out.append(' ')
                                else -> SYMBOLS[word]?.let(out::append)
                            }
                        }
                        d == '*' -> { skip = true; i++ }
                        d == '\r' || d == '\n' -> { if (!skip) out.append("\n\n"); i++ }
                        d == '~' -> { emit(" "); i++ }
                        d == '_' -> { emit("-"); i++ }
                        d == '-' -> i++
                        else -> { emit(d.toString()); i++ }
                    }
                }
                else -> { emit(c.toString()); i++ }
            }
        }
        return out.toString()
    }
}
