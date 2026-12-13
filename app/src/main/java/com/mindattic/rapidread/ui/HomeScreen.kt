package com.mindattic.rapidread.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val result = TextImporter.import(context, uri)) {
                is ImportResult.Success -> {
                    text = result.text
                    importMessage = null
                }
                is ImportResult.Unsupported ->
                    importMessage = "That file type (${result.mimeType ?: "unknown"}) isn't supported yet."
                is ImportResult.Failure -> importMessage = result.message
            }
        }
    }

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
            importMessage?.let { Text(it) }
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
}
