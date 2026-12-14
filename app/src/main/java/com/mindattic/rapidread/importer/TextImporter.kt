package com.mindattic.rapidread.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.util.zip.ZipException

/** What importing a file produced, so the UI can show a real reason instead of failing silently. */
sealed interface ImportResult {
    /** [title] is the document's own title (EPUB/DOCX/ODT metadata, HTML `<title>`), when it has one. */
    data class Success(val text: String, val title: String? = null) : ImportResult
    data class Unsupported(val mimeType: String?) : ImportResult
    data class Failure(val message: String) : ImportResult
}

/**
 * Reads a file the user picked (via `ActivityResultContracts.OpenDocument`), a shared stream, or a
 * URL they pasted into plain text for the RSVP reader: plain text, Markdown, HTML articles, PDF,
 * EPUB, DOCX, ODT and RTF. Anything else is [ImportResult.Unsupported].
 */
object TextImporter {

    const val MIME_TXT = "text/plain"
    const val MIME_MARKDOWN = "text/markdown"
    const val MIME_HTML = "text/html"
    const val MIME_RTF = "application/rtf"
    const val MIME_PDF = "application/pdf"
    const val MIME_EPUB = "application/epub+zip"
    const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val MIME_ODT = "application/vnd.oasis.opendocument.text"

    /** The MIME types the file picker offers. Generic types are included because providers often
     * report .md/.epub/.docx as octet-stream; [import] then resolves them by file extension. */
    val SUPPORTED_MIME_TYPES = arrayOf(
        "text/*", MIME_PDF, MIME_EPUB, MIME_DOCX, MIME_ODT, MIME_RTF,
        "application/xhtml+xml", "application/x-markdown", "application/octet-stream",
    )

    private val MIME_BY_EXTENSION = mapOf(
        "txt" to MIME_TXT, "text" to MIME_TXT, "md" to MIME_MARKDOWN, "markdown" to MIME_MARKDOWN,
        "html" to MIME_HTML, "htm" to MIME_HTML, "xhtml" to MIME_HTML, "pdf" to MIME_PDF, "epub" to MIME_EPUB,
        "docx" to MIME_DOCX, "odt" to MIME_ODT, "rtf" to MIME_RTF,
    )
    private val MIME_ALIASES = mapOf(
        "text/x-markdown" to MIME_MARKDOWN, "application/x-markdown" to MIME_MARKDOWN,
        "application/xhtml+xml" to MIME_HTML, "text/rtf" to MIME_RTF, "application/x-rtf" to MIME_RTF,
    )
    /** Types that say nothing about the content, so the file name decides. */
    private val GENERIC_MIME_TYPES = setOf(
        "application/octet-stream", "binary/octet-stream", "application/zip", "application/x-zip-compressed",
        "application/download", "application/force-download", "application/x-download", "application/unknown",
    )

    private const val MAX_DOWNLOAD_BYTES = 25L * 1024 * 1024 // 25 MB: generous for an article/ebook, not unbounded.
    private const val MAX_FILE_BYTES = 100L * 1024 * 1024

    /** The file's display name (e.g. "notes.pdf"), falling back to the URI itself if unknown. */
    fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) return cursor.getString(nameIndex) ?: uri.toString()
        }
        return uri.lastPathSegment ?: uri.toString()
    }

    suspend fun import(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri)
            val name = runCatching { displayName(context, uri) }.getOrNull()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parse(context, BoundedInputStream(stream, MAX_FILE_BYTES), mimeType, name, charset = null)
            } ?: ImportResult.Failure("Could not open the file.")
        } catch (e: IOException) {
            ImportResult.Failure(e.message ?: "Could not read the file.")
        } catch (e: SecurityException) {
            ImportResult.Failure("RapidRead isn't allowed to read that file.")
        }
    }

    /** Imports a stream whose type and name are already known (e.g. one shared from another app). */
    suspend fun importStream(context: Context, stream: InputStream, mimeType: String?, name: String?): ImportResult =
        withContext(Dispatchers.IO) {
            try {
                parse(context, BoundedInputStream(stream, MAX_FILE_BYTES), mimeType?.substringBefore(';'), name, charsetParameter(mimeType))
            } catch (e: IOException) {
                ImportResult.Failure(e.message ?: "Could not read the shared file.")
            }
        }

    /** Downloads [urlString] and imports it the same way a picked file would be. */
    suspend fun importFromUrl(context: Context, urlString: String): ImportResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            if (url.protocol != "http" && url.protocol != "https") {
                return@withContext ImportResult.Failure("Only http:// and https:// links are supported.")
            }
            connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            if (connection.responseCode !in 200..299) {
                return@withContext ImportResult.Failure("The link returned HTTP ${connection.responseCode}.")
            }
            if (connection.contentLengthLong > MAX_DOWNLOAD_BYTES) {
                return@withContext ImportResult.Failure("That file is too large to import (over 25 MB).")
            }
            val contentType = connection.contentType
            // After redirects, the final URL's path names the file better than the one pasted.
            val name = (connection.url ?: url).path.substringAfterLast('/').ifEmpty { url.path.substringAfterLast('/') }
            connection.inputStream.use { stream ->
                parse(
                    context, BoundedInputStream(stream, MAX_DOWNLOAD_BYTES),
                    contentType?.substringBefore(';'), name, charsetParameter(contentType), defaultMimeType = MIME_HTML,
                )
            }
        } catch (e: IOException) {
            ImportResult.Failure(e.message ?: "Could not download that link.")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * The format to read [mimeType]/[name] as. Content resolvers and servers often report nothing,
     * octet-stream or zip, and .md files commonly come through as text/plain, so the file extension
     * decides in those cases.
     */
    private fun resolveMimeType(mimeType: String?, name: String?, defaultMimeType: String?): String? {
        val declared = mimeType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.let { MIME_ALIASES[it] ?: it }
        val byExtension = name?.substringBefore('?')?.substringAfterLast('.', "")?.lowercase()?.let(MIME_BY_EXTENSION::get)
        return when {
            declared == null || declared in GENERIC_MIME_TYPES -> byExtension ?: declared ?: defaultMimeType
            declared == MIME_TXT && byExtension != null && byExtension.startsWith("text/") -> byExtension
            declared == MIME_TXT && byExtension == MIME_RTF -> byExtension
            else -> declared
        }
    }

    private fun parse(
        context: Context,
        stream: InputStream,
        mimeType: String?,
        name: String?,
        charset: String?,
        defaultMimeType: String? = null,
    ): ImportResult {
        val resolved = resolveMimeType(mimeType, name, defaultMimeType)
        return try {
            when {
                resolved == MIME_PDF -> readPdf(context, stream)
                resolved == MIME_EPUB -> ZipDocuments.readEpub(stream)
                resolved == MIME_DOCX -> ZipDocuments.readDocx(stream)
                resolved == MIME_ODT -> ZipDocuments.readOdt(stream)
                resolved == MIME_RTF -> {
                    val rtf = decodeText(stream.readBytes(), charset ?: "windows-1252")
                    textResult(RtfText.toText(rtf), null, "No readable text found in this RTF file.")
                }
                resolved == MIME_HTML -> {
                    val bytes = stream.readBytes()
                    val html = decodeText(bytes, charset, HtmlText.declaredCharset(bytes))
                    textResult(HtmlText.toText(html, article = true), HtmlText.title(html), "No readable text found on this page.")
                }
                resolved == MIME_MARKDOWN ->
                    textResult(MarkdownText.toText(decodeText(stream.readBytes(), charset)), null, "The file is empty.")
                resolved != null && resolved.startsWith("text/") ->
                    textResult(decodeText(stream.readBytes(), charset), null, "The file is empty.")
                else -> ImportResult.Unsupported(mimeType)
            }
        } catch (e: ZipException) {
            ImportResult.Failure("This file is damaged or not a valid ${formatName(resolved)} archive.")
        } catch (e: XmlPullParserException) {
            ImportResult.Failure("This ${formatName(resolved)} file is malformed and could not be read.")
        }
    }

    private fun formatName(mimeType: String?) = when (mimeType) {
        MIME_EPUB -> "EPUB"
        MIME_DOCX -> "DOCX"
        MIME_ODT -> "ODT"
        else -> "document"
    }

    private fun charsetParameter(contentType: String?): String? =
        contentType?.split(';')?.drop(1)?.map { it.trim() }
            ?.firstOrNull { it.startsWith("charset=", ignoreCase = true) }
            ?.substringAfter('=')?.trim()?.trim('"', '\'')?.takeIf { it.isNotEmpty() }

    private fun readPdf(context: Context, stream: InputStream): ImportResult {
        // PDFBoxResourceLoader.init loads the library's bundled fonts/resources from assets; it is
        // safe (and cheap) to call again on every import, since PDDocument.load needs it done first.
        PDFBoxResourceLoader.init(context.applicationContext)
        return try {
            PDDocument.load(stream).use { document ->
                textResult(PDFTextStripper().getText(document), document.documentInformation?.title, "No extractable text found in this PDF.")
            }
        } catch (e: Exception) {
            // PDFBox surfaces both java.io.IOException and its own unchecked parsing exceptions for
            // a malformed/encrypted PDF; either way the file just can't be read, so report it the
            // same way rather than crash the import.
            ImportResult.Failure(e.message ?: "Could not read the PDF.")
        }
    }
}

internal fun charsetOrNull(name: String?): Charset? =
    name?.trim()?.trim('"', '\'')?.takeIf { it.isNotEmpty() }?.let { runCatching { Charset.forName(it) }.getOrNull() }

/** Decodes [bytes] by its byte-order mark if it has one, else the first usable of [declared], else UTF-8. */
internal fun decodeText(bytes: ByteArray, vararg declared: String?): String {
    fun startsWith(vararg prefix: Int) = bytes.size >= prefix.size && prefix.indices.all { bytes[it] == prefix[it].toByte() }
    return when {
        startsWith(0xEF, 0xBB, 0xBF) -> String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        startsWith(0xFE, 0xFF) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        startsWith(0xFF, 0xFE) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        else -> String(bytes, declared.firstNotNullOfOrNull(::charsetOrNull) ?: Charsets.UTF_8)
    }
}

private val HORIZONTAL_SPACE = Regex("[ \\t\\u000B\\f\\u00A0\\u2000-\\u200A\\u202F\\u205F\\u3000]+")
private val SPACE_AROUND_NEWLINE = Regex(" *\n *")
private val BLANK_LINES = Regex("\n{3,}")

/** Collapses runs of spaces, keeps single line breaks, makes every paragraph break exactly "\n\n", and trims. */
internal fun normalizeText(text: String): String {
    var s = text.replace("\r\n", "\n").replace('\r', '\n').replace("\u000C", "\n\n")
    s = HORIZONTAL_SPACE.replace(s, " ")
    s = SPACE_AROUND_NEWLINE.replace(s, "\n")
    return BLANK_LINES.replace(s, "\n\n").trim()
}

/** [ImportResult.Success] with normalised text, or [emptyMessage] when nothing readable is left. */
internal fun textResult(text: String, title: String?, emptyMessage: String): ImportResult {
    val normalized = normalizeText(text)
    return if (normalized.isEmpty()) ImportResult.Failure(emptyMessage)
    else ImportResult.Success(normalized, title?.trim()?.takeIf { it.isNotEmpty() })
}

/** Refuses to read past [maxBytes], so a server with no/lying Content-Length can't exhaust memory. */
private class BoundedInputStream(private val delegate: InputStream, private val maxBytes: Long) : InputStream() {
    private var bytesRead = 0L

    override fun read(): Int {
        if (bytesRead >= maxBytes) throw IOException("That file is too large to import (over ${maxBytes / (1024 * 1024)} MB).")
        val b = delegate.read()
        if (b != -1) bytesRead++
        return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (bytesRead >= maxBytes) throw IOException("That file is too large to import (over ${maxBytes / (1024 * 1024)} MB).")
        val toRead = minOf(len.toLong(), maxBytes - bytesRead).toInt()
        val n = delegate.read(b, off, toRead)
        if (n > 0) bytesRead += n
        return n
    }

    override fun close() = delegate.close()
}
