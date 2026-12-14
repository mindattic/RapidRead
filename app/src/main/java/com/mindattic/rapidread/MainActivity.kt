package com.mindattic.rapidread

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.ui.Intake
import com.mindattic.rapidread.ui.RapidReadApp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * The only activity. Besides launching normally, it receives text, links and files from other
 * apps: the share sheet (ACTION_SEND), "Open with" (ACTION_VIEW) and the text-selection menu
 * (ACTION_PROCESS_TEXT), and hands each to the reader.
 */
class MainActivity : ComponentActivity() {

    private val intake = Channel<Intake>(Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsRepository = SettingsRepository(applicationContext)
        // Only on a fresh start: after rotation the shared item has already been opened.
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            RapidReadApp(settingsRepository = settingsRepository, intake = intake.receiveAsFlow())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        val item: Intake? = when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val stream = intent.streamExtra()
                when {
                    !text.isNullOrBlank() -> Intake.Text(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
                    stream != null -> Intake.File(stream)
                    else -> null
                }
            }
            Intent.ACTION_VIEW -> intent.data?.let { uri ->
                if (uri.scheme == "http" || uri.scheme == "https") Intake.Text(uri.toString(), null) else Intake.File(uri)
            }
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                ?.takeIf { it.isNotBlank() }?.let { Intake.Text(it, null) }
            else -> null
        }
        if (item != null) intake.trySend(item)
    }

    @Suppress("DEPRECATION")
    private fun Intent.streamExtra(): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else getParcelableExtra(Intent.EXTRA_STREAM)
}
