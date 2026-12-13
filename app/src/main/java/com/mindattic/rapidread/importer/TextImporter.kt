package com.mindattic.rapidread.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/** What importing a file produced, so the UI can show a real reason instead of failing silently. */
sealed interface ImportResult {
    data class Success(val text: String) : ImportResult
    data class Unsupported(val mimeType: String?) : ImportResult
    data class Failure(val message: String) : ImportResult
}

/**
 * Reads a file the user picked (via `ActivityResultContracts.OpenDocument`) or a URL they pasted
 * into plain text for the RSVP reader. One format per ticket (RR-T10..RR-T13): only plain text and
 * PDF are implemented today; EPUB and DOCX report [ImportResult.Unsupported] until their own
 * tickets land, rather than a half-working extraction.
 */
object TextImporter {

    const val MIME_TXT = "text/plain"
    const val MIME_PDF = "application/pdf"
    const val MIME_EPUB = "application/epub+zip"
    const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    /** The MIME types the file picker offers; only [MIME_TXT]/[MIME_PDF] are actually readable so far. */
    val SUPPORTED_MIME_TYPES = arrayOf(MIME_TXT, MIME_PDF, MIME_EPUB, MIME_DOCX)

    private const val MAX_DOWNLOAD_BYTES = 25L * 1024 * 1024 // 25 MB: generous for an article/ebook, not unbounded.

    /** The file's display name (e.g. "notes.pdf"), falling back to the URI itself if unknown. */
    fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) return cursor.getString(nameIndex) ?: uri.toString()
        }
        return uri.lastPathSegment ?: uri.toString()
    }

    suspend fun import(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val mimeType = context.contentResolver.getType(uri)
        try {
            context.contentResolver.openInputStream(uri)?.use { stream -> parse(context, stream, mimeType) }
                ?: ImportResult.Failure("Could not open the file.")
        } catch (e: IOException) {
            ImportResult.Failure(e.message ?: "Could not read the file.")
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
            val mimeType = (connection.contentType ?: mimeTypeFromUrl(urlString))?.substringBefore(';')?.trim()
            connection.inputStream.use { stream -> parse(context, BoundedInputStream(stream, MAX_DOWNLOAD_BYTES), mimeType) }
        } catch (e: IOException) {
            ImportResult.Failure(e.message ?: "Could not download that link.")
        } finally {
            connection?.disconnect()
        }
    }

    /** `Content-Type` header is sometimes missing/generic (e.g. S3 defaults to octet-stream); fall
     * back to the URL's file extension so a plain .txt/.pdf link still resolves correctly. */
    private fun mimeTypeFromUrl(urlString: String): String? = when {
        urlString.endsWith(".pdf", ignoreCase = true) -> MIME_PDF
        urlString.endsWith(".epub", ignoreCase = true) -> MIME_EPUB
        urlString.endsWith(".docx", ignoreCase = true) -> MIME_DOCX
        urlString.endsWith(".txt", ignoreCase = true) -> MIME_TXT
        else -> null
    }

    private fun parse(context: Context, stream: InputStream, mimeType: String?): ImportResult = when (mimeType) {
        MIME_TXT -> readPlainText(stream)
        MIME_PDF -> readPdf(context, stream)
        else -> ImportResult.Unsupported(mimeType)
    }

    private fun readPlainText(stream: InputStream): ImportResult {
        val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        return if (text.isBlank()) ImportResult.Failure("The file is empty.") else ImportResult.Success(text)
    }

    private fun readPdf(context: Context, stream: InputStream): ImportResult {
        // PDFBoxResourceLoader.init loads the library's bundled fonts/resources from assets; it is
        // safe (and cheap) to call again on every import, since PDDocument.load needs it done first.
        PDFBoxResourceLoader.init(context.applicationContext)
        return try {
            PDDocument.load(stream).use { document ->
                val text = PDFTextStripper().getText(document)
                if (text.isBlank()) ImportResult.Failure("No extractable text found in this PDF.")
                else ImportResult.Success(text)
            }
        } catch (e: Exception) {
            // PDFBox surfaces both java.io.IOException and its own unchecked parsing exceptions for
            // a malformed/encrypted PDF; either way the file just can't be read, so report it the
            // same way rather than crash the import.
            ImportResult.Failure(e.message ?: "Could not read the PDF.")
        }
    }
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
