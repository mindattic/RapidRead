package com.mindattic.rapidread.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindattic.rapidread.data.LibraryItem
import com.mindattic.rapidread.data.RecentFile
import com.mindattic.rapidread.data.SuggestedBook
import com.mindattic.rapidread.data.SuggestedBooks
import com.mindattic.rapidread.importer.TextImporter

private const val SAMPLE_TEXT =
    "RapidRead flashes your text one chunk at a time so your eyes stay still and your inner " +
        "voice stops narrating every word. Paste any article, note, or book excerpt here, pick a " +
        "speed, and press Read to see how many words per minute you can really read."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: ReaderViewModel, onOpenLibrary: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val recentFiles by viewModel.recentFiles.recentFiles.collectAsState(initial = emptyList())
    val library by viewModel.library.items.collectAsState(initial = emptyList())
    var text by rememberSaveable { mutableStateOf("") }
    var showUrlDialog by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFile(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RapidRead") },
                actions = {
                    IconButton(onClick = onOpenLibrary) { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Library") }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.importing) {
                    Column {
                        Text("Opening…")
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                }

                library.firstOrNull { !it.isFinished }?.let { item ->
                    ContinueCard(item, onClick = { viewModel.openLibraryItem(item) })
                }

                Text("Open something to read", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SourceButton("File", Icons.Filled.FileOpen, Modifier.weight(1f)) { openDocument.launch(TextImporter.SUPPORTED_MIME_TYPES) }
                    SourceButton("Web link", Icons.Filled.Language, Modifier.weight(1f)) { showUrlDialog = true }
                    SourceButton("Clipboard", Icons.Filled.ContentPaste, Modifier.weight(1f)) {
                        val clip = clipboardText(context)
                        if (clip.isNullOrBlank()) viewModel.openSharedText("", null) else viewModel.openSharedText(clip, null)
                    }
                }
                Text(
                    "Files: TXT, Markdown, PDF, EPUB, DOCX, ODT, RTF, HTML. You can also share text, links or files to RapidRead from any app, or select text and choose RapidRead.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 280.dp),
                    label = { Text("Or type or paste text") },
                    placeholder = { Text(SAMPLE_TEXT) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.openText(text.ifBlank { SAMPLE_TEXT }, if (text.isBlank()) "Try RapidRead" else null) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text(if (text.isBlank()) " Try a sample" else " Read")
                    }
                    if (text.isNotEmpty()) OutlinedButton(onClick = { text = "" }) { Text("Clear") }
                }

                if (recentFiles.isNotEmpty()) {
                    RecentFilesSection(
                        files = recentFiles,
                        onOpen = { viewModel.reopenRecent(it.uri) },
                        onRemove = { viewModel.removeRecent(it.uri) },
                    )
                }

                if (library.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Library", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = onOpenLibrary) { Text("See all (${library.size})") }
                    }
                    library.take(3).forEach { item -> LibraryRow(item, onOpen = { viewModel.openLibraryItem(item) }) }
                } else {
                    SuggestedBooksSection(books = SuggestedBooks.TOP_GUTENBERG, onOpen = { viewModel.importUrl(it.url) })
                }
            }
        }
    }

    if (showUrlDialog) {
        var urlInput by remember { mutableStateOf(clipboardText(context)?.trim()?.takeIf { it.startsWith("http", true) && !it.contains(' ') } ?: "") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Read a web page or file link") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("https://…") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.importUrl(urlInput); showUrlDialog = false },
                    enabled = urlInput.trim().startsWith("http://", true) || urlInput.trim().startsWith("https://", true),
                ) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") } },
        )
    }
}

private fun clipboardText(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}

@Composable
private fun SourceButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 56.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ContinueCard(item: LibraryItem, onClick: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "Continue reading", onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Continue reading", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
            Text("${(item.progress * 100).toInt()}% of ${item.wordCount} words", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun LibraryRow(item: LibraryItem, onOpen: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "Open", onClick = onOpen).padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
                Text(
                    if (item.isFinished) "Finished · ${item.wordCount} words" else "${(item.progress * 100).toInt()}% · ${item.wordCount} words",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            trailing?.invoke()
        }
    }
}

/** One-tap starter reads for a new, empty library: a curated top 10 from Project Gutenberg. */
@Composable
private fun SuggestedBooksSection(books: List<SuggestedBook>, onOpen: (SuggestedBook) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Suggested books", style = MaterialTheme.typography.titleMedium)
        books.forEach { book ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "Open", onClick = { onOpen(book) }).padding(16.dp),
                ) {
                    Text(book.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** One-tap reopen for the last-opened files and links. */
@Composable
private fun RecentFilesSection(files: List<RecentFile>, onOpen: (RecentFile) -> Unit, onRemove: (RecentFile) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
            Text("Recent files and links", style = MaterialTheme.typography.titleMedium)
        }
        files.forEach { file ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = file.displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable(onClickLabel = "Open") { onOpen(file) }.padding(vertical = 12.dp),
                    )
                    IconButton(onClick = { onRemove(file) }) { Icon(Icons.Filled.Close, contentDescription = "Remove ${file.displayName} from recent") }
                }
            }
        }
    }
}
