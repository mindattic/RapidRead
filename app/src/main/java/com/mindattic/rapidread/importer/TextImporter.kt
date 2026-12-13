package com.mindattic.rapidread.importer

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/** What importing a file produced, so the UI can show a real reason instead of failing silently. */
sealed interface ImportResult {
    data class Success(val text: String) : ImportResult
    data class Unsupported(val mimeType: String?) : ImportResult
    data class Failure(val message: String) : ImportResult
}

/**
 * Reads a file the user picked (via `ActivityResultContracts.OpenDocument`) into plain text for the
 * RSVP reader. One format per ticket (RR-T10..RR-T13): only plain text is implemented today; PDF,
 * EPUB and DOCX report [ImportResult.Unsupported] until their own tickets land, rather than a
 * half-working extraction.
 */
object TextImporter {

    const val MIME_TXT = "text/plain"
    const val MIME_PDF = "application/pdf"
    const val MIME_EPUB = "application/epub+zip"
    const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    /** The MIME types the file picker offers; only [MIME_TXT] is actually readable so far. */
    val SUPPORTED_MIME_TYPES = arrayOf(MIME_TXT, MIME_PDF, MIME_EPUB, MIME_DOCX)

    suspend fun import(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val mimeType = context.contentResolver.getType(uri)
        when (mimeType) {
            MIME_TXT -> readPlainText(context, uri)
            MIME_PDF -> readPdf(context, uri)
            else -> ImportResult.Unsupported(mimeType)
        }
    }

    private fun readPlainText(context: Context, uri: Uri): ImportResult {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } ?: return ImportResult.Failure("Could not open the file.")
            if (text.isBlank()) ImportResult.Failure("The file is empty.") else ImportResult.Success(text)
        } catch (e: java.io.IOException) {
            ImportResult.Failure(e.message ?: "Could not read the file.")
        }
    }

    private fun readPdf(context: Context, uri: Uri): ImportResult {
        // PDFBoxResourceLoader.init loads the library's bundled fonts/resources from assets; it is
        // safe (and cheap) to call again on every import, since PDDocument.load needs it done first.
        PDFBoxResourceLoader.init(context.applicationContext)
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { document ->
                    val text = PDFTextStripper().getText(document)
                    if (text.isBlank()) ImportResult.Failure("No extractable text found in this PDF.")
                    else ImportResult.Success(text)
                }
            } ?: ImportResult.Failure("Could not open the file.")
        } catch (e: Exception) {
            // PDFBox surfaces both java.io.IOException and its own unchecked parsing exceptions for
            // a malformed/encrypted PDF; either way the file just can't be read, so report it the
            // same way rather than crash the import.
            ImportResult.Failure(e.message ?: "Could not read the PDF.")
        }
    }
}
