package com.mindattic.rapidread.importer

import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** EPUB, DOCX and ODT: zip containers of XML. */
internal object ZipDocuments {

    /** Total uncompressed bytes read from one archive, kept or skipped: the zip-bomb guard. */
    private const val MAX_UNCOMPRESSED_BYTES = 100L * 1024 * 1024

    private val BINARY_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "tif", "tiff", "ico", "svg",
        "ttf", "otf", "woff", "woff2", "mp3", "mp4", "m4a", "ogg", "wav", "css", "js",
    )
    private val FONT_EXTENSIONS = setOf("ttf", "otf", "woff", "woff2")
    private val FONT_OBFUSCATION = setOf("http://www.idpf.org/2008/embedding", "http://ns.adobe.com/pdf/enc#RC")

    fun readEpub(stream: InputStream): ImportResult {
        val entries = readEntries(stream) { it.substringAfterLast('.', "").lowercase() !in BINARY_EXTENSIONS }
        entries.lookup("META-INF/encryption.xml")?.let {
            if (isDrmProtected(it)) return ImportResult.Failure("This EPUB is DRM-protected.")
        }
        val container = entries.lookup("META-INF/container.xml")
            ?: return ImportResult.Failure("This EPUB is malformed (META-INF/container.xml is missing).")
        val opfPath = rootfilePath(container)
            ?: return ImportResult.Failure("This EPUB is malformed (no package document is listed).")
        val opf = entries.lookup(opfPath)
            ?: return ImportResult.Failure("This EPUB is malformed (its package document is missing).")
        val pkg = parseOpf(opf)
        val baseDir = opfPath.substringBeforeLast('/', "")
        val itemIds = pkg.spine.ifEmpty { pkg.manifest.filterValues { it.mediaType.contains("html") }.keys.toList() }
        val chapters = itemIds.mapNotNull { pkg.manifest[it] }
            .mapNotNull { entries.lookup(resolvePath(baseDir, it.href)) }
            .map { HtmlText.toText(decodeText(it, null, HtmlText.declaredCharset(it)), article = false) }
            .filter { it.isNotBlank() }
        return textResult(chapters.joinToString("\n\n"), pkg.title, "No readable text found in this EPUB.")
    }

    fun readDocx(stream: InputStream): ImportResult {
        val entries = readEntries(stream) { it == "word/document.xml" || it == "docProps/core.xml" }
        val document = entries["word/document.xml"]
            ?: return ImportResult.Failure("This is not a readable DOCX file (it may be password-protected or damaged).")
        val text = StringBuilder()
        var runDepth = 0
        var inText = false
        parseXml(document) { parser, event ->
            when (event) {
                XmlPullParser.START_TAG -> if (parser.namespace?.contains("wordprocessingml") == true) when (parser.name) {
                    "r" -> runDepth++
                    "t" -> inText = true
                    "tab" -> if (runDepth > 0) text.append(' ')
                    "br", "cr" -> text.append('\n')
                }
                XmlPullParser.END_TAG -> if (parser.namespace?.contains("wordprocessingml") == true) when (parser.name) {
                    "r" -> runDepth--
                    "t" -> inText = false
                    "p" -> text.append("\n\n")
                }
                XmlPullParser.TEXT -> if (inText) text.append(parser.text)
            }
        }
        return textResult(text.toString(), entries["docProps/core.xml"]?.let(::dublinCoreTitle), "No readable text found in this DOCX.")
    }

    fun readOdt(stream: InputStream): ImportResult {
        val entries = readEntries(stream) { it == "content.xml" || it == "meta.xml" || it == "META-INF/manifest.xml" }
        if (entries["META-INF/manifest.xml"]?.let { String(it, Charsets.UTF_8).contains("encryption-data") } == true) {
            return ImportResult.Failure("This document is password-protected.")
        }
        val content = entries["content.xml"]
            ?: return ImportResult.Failure("This is not a readable ODT file (it may be damaged).")
        val text = StringBuilder()
        var inBody = false
        var noteDepth = 0
        parseXml(content) { parser, event ->
            val isText = parser.namespace?.startsWith("urn:oasis:names:tc:opendocument:xmlns:text") == true
            when (event) {
                XmlPullParser.START_TAG -> when {
                    parser.name == "body" -> inBody = true
                    !isText -> {}
                    parser.name == "note" -> noteDepth++
                    noteDepth > 0 -> {}
                    parser.name == "s" -> text.append(" ".repeat(parser.getAttributeValue(null, "c")?.toIntOrNull()?.coerceIn(1, 100) ?: 1))
                    parser.name == "tab" -> text.append(' ')
                    parser.name == "line-break" -> text.append('\n')
                }
                XmlPullParser.END_TAG -> when {
                    parser.name == "body" -> inBody = false
                    !isText -> {}
                    parser.name == "note" -> noteDepth--
                    noteDepth == 0 && (parser.name == "p" || parser.name == "h") -> text.append("\n\n")
                }
                XmlPullParser.TEXT -> if (inBody && noteDepth == 0) text.append(parser.text)
            }
        }
        return textResult(text.toString(), entries["meta.xml"]?.let(::dublinCoreTitle), "No readable text found in this document.")
    }

    /** Reads every entry [keep] accepts into memory, counting every uncompressed byte against [MAX_UNCOMPRESSED_BYTES]. */
    private fun readEntries(stream: InputStream, keep: (String) -> Boolean): Map<String, ByteArray> {
        val entries = HashMap<String, ByteArray>()
        val zip = ZipInputStream(stream)
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory) continue
            val name = entry.name.trimStart('/')
            val out = if (keep(name)) ByteArrayOutputStream() else null
            while (true) {
                val n = zip.read(buffer)
                if (n < 0) break
                total += n
                if (total > MAX_UNCOMPRESSED_BYTES) throw IOException("This archive expands to more than 100 MB; it was not imported.")
                out?.write(buffer, 0, n)
            }
            if (out != null) entries[name] = out.toByteArray()
        }
        return entries
    }

    /** Zip names are case-sensitive, but EPUB manifests are not always consistent about case. */
    private fun Map<String, ByteArray>.lookup(path: String): ByteArray? =
        this[path] ?: entries.firstOrNull { it.key.equals(path, ignoreCase = true) }?.value

    private inline fun parseXml(bytes: ByteArray, onEvent: (XmlPullParser, Int) -> Unit) {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(ByteArrayInputStream(bytes), null)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            onEvent(parser, event)
            event = parser.next()
        }
    }

    private fun dublinCoreTitle(xml: ByteArray): String? {
        var title: String? = null
        parseXml(xml) { parser, event ->
            if (title == null && event == XmlPullParser.START_TAG && parser.name == "title" &&
                parser.namespace?.startsWith("http://purl.org/dc/") == true
            ) {
                title = parser.nextText().trim().takeIf { it.isNotEmpty() }
            }
        }
        return title
    }

    private fun rootfilePath(container: ByteArray): String? {
        var path: String? = null
        parseXml(container) { parser, event ->
            if (path == null && event == XmlPullParser.START_TAG && parser.name == "rootfile") {
                path = parser.getAttributeValue(null, "full-path")?.trimStart('/')
            }
        }
        return path
    }

    private class ManifestItem(val href: String, val mediaType: String)
    private class Package(val title: String?, val manifest: Map<String, ManifestItem>, val spine: List<String>)

    private fun parseOpf(opf: ByteArray): Package {
        var title: String? = null
        val manifest = LinkedHashMap<String, ManifestItem>()
        val spine = ArrayList<String>()
        parseXml(opf) { parser, event ->
            if (event != XmlPullParser.START_TAG) return@parseXml
            when (parser.name) {
                "title" -> if (title == null && parser.namespace?.startsWith("http://purl.org/dc/") == true) {
                    title = parser.nextText().trim().takeIf { it.isNotEmpty() }
                }
                "item" -> {
                    val id = parser.getAttributeValue(null, "id")
                    val href = parser.getAttributeValue(null, "href")
                    if (id != null && href != null) manifest[id] = ManifestItem(href, parser.getAttributeValue(null, "media-type").orEmpty())
                }
                "itemref" -> if (parser.getAttributeValue(null, "linear") != "no") {
                    parser.getAttributeValue(null, "idref")?.let(spine::add)
                }
            }
        }
        return Package(title, manifest, spine)
    }

    /** An OPF-relative, URL-encoded href resolved to the zip entry name it points at. */
    private fun resolvePath(baseDir: String, href: String): String {
        val segments = ArrayList<String>()
        val joined = if (baseDir.isEmpty()) Uri.decode(href.substringBefore('#')) else "$baseDir/${Uri.decode(href.substringBefore('#'))}"
        for (segment in joined.split('/')) {
            when (segment) {
                "", "." -> {}
                ".." -> segments.removeLastOrNull()
                else -> segments.add(segment)
            }
        }
        return segments.joinToString("/")
    }

    /**
     * Font obfuscation also lives in encryption.xml and is harmless; anything else encrypted
     * (Adobe ADEPT, Readium LCP, ...) means the chapters are ciphertext.
     */
    private fun isDrmProtected(encryption: ByteArray): Boolean {
        var realCipher = false
        var contentReference = false
        try {
            parseXml(encryption) { parser, event ->
                if (event != XmlPullParser.START_TAG) return@parseXml
                when (parser.name) {
                    "EncryptionMethod" -> if (parser.getAttributeValue(null, "Algorithm") !in FONT_OBFUSCATION) realCipher = true
                    "CipherReference" -> {
                        val uri = parser.getAttributeValue(null, "URI").orEmpty()
                        if (uri.substringAfterLast('.', "").lowercase() !in FONT_EXTENSIONS) contentReference = true
                    }
                }
            }
        } catch (e: Exception) {
            return true
        }
        return realCipher && contentReference
    }
}
