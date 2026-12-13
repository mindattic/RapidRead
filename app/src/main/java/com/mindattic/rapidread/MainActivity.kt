package com.mindattic.rapidread

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.ui.RapidReadApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsRepository = SettingsRepository(applicationContext)
        setContent {
            RapidReadApp(settingsRepository = settingsRepository)
        }
    }
}
