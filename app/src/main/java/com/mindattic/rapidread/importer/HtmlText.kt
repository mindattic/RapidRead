package com.mindattic.rapidread.importer

import android.text.Html
import java.util.concurrent.ConcurrentHashMap

/**
 * Regex-based HTML/XHTML to plain text, for web articles and EPUB chapters. Real-world markup is too
 * often malformed for a strict XML parser, and a DOM library would be a new dependency; what a
 * speed reader needs is only the words in order with paragraph boundaries, which this gives.
 */
internal object HtmlText {

    private val DOT_ALL_IGNORE_CASE = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)

    private const val ALWAYS_DROPPED = "script|style|noscript|head|template|svg|math|iframe|object|canvas"
    private const val NON_ARTICLE = "nav|header|footer|aside|form|button|select"

    private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
    private val CDATA = Regex("<!\\[CDATA\\[(.*?)]]>", RegexOption.DOT_MATCHES_ALL)
    private val DECLARATION = Regex("<[!?][^>]*>")
    private val WHITESPACE = Regex("\\s+")
    private val BR = Regex("<br\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val BLOCK = Regex(
        "</?(?:p|div|h[1-6]|blockquote|section|article|main|pre|ul|ol|dl|table|figure|figcaption|hr|address|center|body)\\b[^>]*>",
        RegexOption.IGNORE_CASE,
    )
    private val LINE = Regex("</?(?:li|tr|dt|dd|caption)\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val CELL = Regex("</?(?:td|th)\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val TAG = Regex("<[^>]*>")
    private val ENTITY = Regex("&(#[xX][0-9a-fA-F]+|#[0-9]+|[a-zA-Z][a-zA-Z0-9]*);")

    private val TITLE = Regex("<title\\b[^>]*>(.*?)</title\\s*>", DOT_ALL_IGNORE_CASE)
    private val OG_TITLE = Regex("<meta\\b[^>]*?\\b(?:property|name)\\s*=\\s*[\"']og:title[\"'][^>]*>", RegexOption.IGNORE_CASE)
    private val CONTENT_ATTR = Regex("\\bcontent\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)
    private val META_CHARSET = Regex("<meta\\b[^>]*?charset\\s*=\\s*[\"']?\\s*([A-Za-z0-9._:-]+)", RegexOption.IGNORE_CASE)
    private val XML_ENCODING = Regex("<\\?xml\\b[^>]*?encoding\\s*=\\s*[\"']([A-Za-z0-9._:-]+)", RegexOption.IGNORE_CASE)

    private val NAMED_ENTITIES = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "nbsp" to " ", "ensp" to " ", "emsp" to " ", "thinsp" to " ", "shy" to "", "zwnj" to "", "zwj" to "",
        "mdash" to "\u2014", "ndash" to "\u2013", "hellip" to "\u2026", "minus" to "\u2212",
        "lsquo" to "\u2018", "rsquo" to "\u2019", "sbquo" to "\u201A", "ldquo" to "\u201C", "rdquo" to "\u201D", "bdquo" to "\u201E",
        "laquo" to "\u00AB", "raquo" to "\u00BB", "bull" to "\u2022", "middot" to "\u00B7",
        "copy" to "\u00A9", "reg" to "\u00AE", "trade" to "\u2122", "deg" to "\u00B0", "times" to "\u00D7", "divide" to "\u00F7",
        "euro" to "\u20AC", "pound" to "\u00A3", "cent" to "\u00A2", "yen" to "\u00A5", "sect" to "\u00A7", "para" to "\u00B6",
        "frac12" to "\u00BD", "frac14" to "\u00BC", "frac34" to "\u00BE", "iexcl" to "\u00A1", "iquest" to "\u00BF",
    )
    private val otherEntities = ConcurrentHashMap<String, String>()

    private fun dropElements(tags: String, html: String): String {
        val selfClosing = Regex("<(?:$tags)\\b[^>]*/>", RegexOption.IGNORE_CASE)
        val element = Regex("<($tags)\\b[^>]*>.*?</\\1\\s*>", DOT_ALL_IGNORE_CASE)
        return element.replace(selfClosing.replace(html, " "), " ")
    }

    /** The content between the first `<tag ...>` and the last `</tag>`, or null if there is no such element. */
    private fun innerOf(html: String, tag: String): String? {
        val open = Regex("<$tag\\b[^>]*>", RegexOption.IGNORE_CASE).find(html) ?: return null
        val close = html.lastIndexOf("</$tag", ignoreCase = true)
        return if (close > open.range.last) html.substring(open.range.last + 1, close) else html.substring(open.range.last + 1)
    }

    /**
     * Plain text of [html]. With [article], page chrome (nav, header, footer, aside, forms) is dropped
     * and the `<article>` or `<main>` element is preferred over the whole body when it holds a real
     * share of the page's text, so a small teaser `<article>` card doesn't replace the story.
     */
    fun toText(html: String, article: Boolean): String {
        var s = CDATA.replace(COMMENT.replace(html, " "), "$1")
        s = dropElements(ALWAYS_DROPPED, s)
        s = DECLARATION.replace(s, " ")
        if (!article) return blocksToText(innerOf(s, "body") ?: s)

        s = dropElements(NON_ARTICLE, s)
        val body = innerOf(s, "body") ?: s
        val bodyText = blocksToText(body)
        for (tag in listOf("article", "main")) {
            val candidate = innerOf(body, tag)?.let(::blocksToText) ?: continue
            if (candidate.isNotBlank() && candidate.length * 5 >= bodyText.length) return candidate
        }
        return bodyText
    }

    private fun blocksToText(html: String): String {
        var s = WHITESPACE.replace(html, " ")
        s = BR.replace(s, "\n")
        s = BLOCK.replace(s, "\n\n")
        s = LINE.replace(s, "\n")
        s = CELL.replace(s, " ")
        s = TAG.replace(s, "")
        return normalizeText(decodeEntities(s))
    }

    /** og:title when present (usually without the " | Site name" suffix), else `<title>`. */
    fun title(html: String): String? {
        val og = OG_TITLE.find(html)?.value?.let { CONTENT_ATTR.find(it) }?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
        val raw = og?.takeIf { it.isNotBlank() } ?: TITLE.find(html)?.groupValues?.get(1) ?: return null
        return WHITESPACE.replace(decodeEntities(TAG.replace(raw, "")), " ").trim().takeIf { it.isNotEmpty() }
    }

    /** The charset a document declares in a `<meta charset>`/`http-equiv` tag or an XML declaration. */
    fun declaredCharset(bytes: ByteArray): String? {
        val head = String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1)
        return (XML_ENCODING.find(head) ?: META_CHARSET.find(head))?.groupValues?.get(1)
    }

    fun decodeEntities(s: String): String = if ('&' !in s) s else ENTITY.replace(s) { match ->
        val entity = match.groupValues[1]
        if (entity[0] == '#') {
            val codePoint = if (entity.length > 1 && (entity[1] == 'x' || entity[1] == 'X')) entity.substring(2).toIntOrNull(16)
            else entity.substring(1).toIntOrNull()
            if (codePoint != null && codePoint != 0 && Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint)) else match.value
        } else {
            NAMED_ENTITIES[entity] ?: otherEntities.getOrPut(match.value) {
                runCatching { Html.fromHtml(match.value, Html.FROM_HTML_MODE_LEGACY).toString() }.getOrNull()
                    ?.takeIf { it.isNotEmpty() } ?: match.value
            }
        }
    }
}
