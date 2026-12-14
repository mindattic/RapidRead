package com.mindattic.rapidread.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

const val PRIVACY_POLICY_URL = "https://mindattic.github.io/RapidRead/privacy.html"
const val SOURCE_URL = "https://github.com/mindattic/RapidRead"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("RapidRead $version", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "RapidRead is a speed reader built on RSVP (Rapid Serial Visual Presentation): it shows your text one word or a few words at a time in the same spot, so your eyes don't have to move along lines.",
                )
                Text("How to read faster", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Start around 250–300 WPM and raise the speed 25 at a time once it feels easy. Keep your eyes on the highlighted letter. Pause any time to see the sentence you're in, and use Previous sentence if you missed something.",
                )
                Text("Privacy", style = MaterialTheme.typography.titleMedium)
                Text(
                    "RapidRead has no account, ads, analytics or tracking. Your texts, library and settings stay on this device. The app only connects to the internet when you open a web link, and then only to that site.",
                )
                TextButton(onClick = { runCatching { uri.openUri(PRIVACY_POLICY_URL) } }) { Text("Read the privacy policy") }
                Text("Credits", style = MaterialTheme.typography.titleMedium)
                Text("Created by GunGreenEyes. Developed and published by MindAttic LLC.")
                TextButton(onClick = { runCatching { uri.openUri(SOURCE_URL) } }) { Text("Project page") }
            }
        }
    }
}
