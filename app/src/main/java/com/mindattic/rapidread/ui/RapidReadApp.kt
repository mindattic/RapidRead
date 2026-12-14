package com.mindattic.rapidread.ui

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.ui.theme.RapidReadTheme
import kotlinx.coroutines.flow.Flow

private object Routes {
    const val HOME = "home"
    const val READER = "reader"
    const val SETTINGS = "settings"
    const val LIBRARY = "library"
    const val ABOUT = "about"
}

/** Something handed to RapidRead by another app (share sheet, "Open with", text selection). */
sealed interface Intake {
    data class Text(val text: String, val subject: String?) : Intake
    data class File(val uri: android.net.Uri) : Intake
}

@Composable
fun RapidReadApp(settingsRepository: SettingsRepository, intake: Flow<Intake>) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: ReaderViewModel = viewModel(factory = ReaderViewModelFactory(application, settingsRepository))
    val state by viewModel.uiState.collectAsState()
    val navController: NavHostController = rememberNavController()

    LaunchedEffect(Unit) {
        viewModel.opened.collect {
            if (navController.currentDestination?.route != Routes.READER) {
                navController.navigate(Routes.READER) { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(Unit) {
        intake.collect { item ->
            when (item) {
                is Intake.Text -> viewModel.openSharedText(item.text, item.subject)
                is Intake.File -> viewModel.importFile(item.uri, persistPermission = true)
            }
        }
    }

    RapidReadTheme(theme = state.settings.theme, dynamicColor = state.settings.dynamicColor) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenLibrary = { navController.navigate(Routes.LIBRARY) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.READER) {
                    ReaderScreen(
                        viewModel = viewModel,
                        onBack = { if (!navController.popBackStack()) navController.navigate(Routes.HOME) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() }, onOpenAbout = { navController.navigate(Routes.ABOUT) })
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
