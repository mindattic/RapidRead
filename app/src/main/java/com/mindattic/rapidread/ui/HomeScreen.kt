package com.mindattic.rapidread.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mindattic.rapidread.data.RecentFile
import com.mindattic.rapidread.data.RecentFilesRepository
import com.mindattic.rapidread.importer.ImportResult
import com.mindattic.rapidread.importer.TextImporter
import kotlinx.coroutines.launch

/** Sample text used until file import (PDF/EPUB/DOCX - tracked separately) lands. */
private const val SAMPLE_TEXT =
    "RapidRead flashes your text one chunk at a time so your eyes stay still and your inner " +
        "voice stops narrating every word. Paste any article, note, or book excerpt below, pick a " +
        "speed, and press play to see how many words per minute you can really read."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onStartReading: (String) -> Unit, onOpenSettings: () -> Unit) {
    var text by remember { mutableStateOf(SAMPLE_TEXT) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recentFilesRepository = remember { RecentFilesRepository(context) }
    val recentFiles by recentFilesRepository.recentFiles.collectAsState(initial = emptyList())

    suspend fun handleResult(result: ImportResult, onSuccess: suspend () -> Unit) {
        when (result) {
            is ImportResult.Success -> {
                text = result.text
                importMessage = null
                onSuccess()
            }
            is ImportResult.Unsupported ->
                importMessage = "That file type (${result.mimeType ?: "unknown"}) isn't supported yet."
            is ImportResult.Failure -> importMessage = result.message
        }
    }

    fun importFromFile(uri: Uri) {
        scope.launch {
            handleResult(TextImporter.import(context, uri)) {
                val name = TextImporter.displayName(context, uri)
                val mimeType = context.contentResolver.getType(uri)
                recentFilesRepository.addRecent(uri.toString(), name, mimeType)
            }
        }
    }

    fun importFromUrl(urlString: String) {
        scope.launch {
            handleResult(TextImporter.importFromUrl(context, urlString)) {
                recentFilesRepository.addRecent(urlString, urlString, null)
            }
        }
    }

    fun reopenRecent(file: RecentFile) {
        if (file.uri.startsWith("http://") || file.uri.startsWith("https://")) importFromUrl(file.uri) else importFromFile(Uri.parse(file.uri))
    }

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Without this, the read grant from ACTION_OPEN_DOCUMENT can be revoked once this process
        // ends, so a "recent" entry would fail to reopen later.
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        importFromFile(uri)
    }

    var showUrlDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RapidRead") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Paste text, or import a file, to speed-read it with RSVP (Rapid Serial Visual Presentation).")
            OutlinedButton(
                onClick = { openDocument.launch(TextImporter.SUPPORTED_MIME_TYPES) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.FileOpen, contentDescription = null)
                Text(" Import a file (.txt, .pdf, .epub, .docx)")
            }
            OutlinedButton(
                onClick = { showUrlDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Link, contentDescription = null)
                Text(" Import from a URL")
            }
            importMessage?.let { Text(it) }
            if (recentFiles.isNotEmpty()) {
                RecentFilesSection(
                    files = recentFiles,
                    onOpen = { reopenRecent(it) },
                    onRemove = { scope.launch { recentFilesRepository.remove(it.uri) } },
                )
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
                label = { Text("Text") },
            )
            Button(
                onClick = { onStartReading(text) },
                modifier = Modifier.fillMaxWidth(),
                enabled = text.isNotBlank(),
            ) {
                Text("Start reading")
            }
        }
    }

    if (showUrlDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Import from a URL") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("https://...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        importFromUrl(urlInput)
                        showUrlDialog = false
                    },
                    enabled = urlInput.startsWith("http://") || urlInput.startsWith("https://"),
                ) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") } },
        )
    }
}

/** One-tap reopen for the last-opened files, so finding a document again never means hunting
 * through the system file picker a second time. */
@Composable
private fun RecentFilesSection(files: List<RecentFile>, onOpen: (RecentFile) -> Unit, onRemove: (RecentFile) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
            Text("Recent files")
        }
        files.forEach { file ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = file.displayName,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpen(file) },
                    )
                    IconButton(onClick = { onRemove(file) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove from recent")
                    }
                }
            }
        }
    }
}
