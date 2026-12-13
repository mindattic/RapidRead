package com.mindattic.rapidread.importer

import android.content.Context
import android.net.Uri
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
}
