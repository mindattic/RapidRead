package com.mindattic.rapidread.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mindattic.rapidread.data.SettingsRepository
import com.mindattic.rapidread.ui.theme.RapidReadTheme

private object Routes {
    const val HOME = "home"
    const val READER = "reader"
    const val SETTINGS = "settings"
}

@Composable
fun RapidReadApp(settingsRepository: SettingsRepository) {
    val viewModel: ReaderViewModel = viewModel(factory = ReaderViewModelFactory(settingsRepository))
    val state by viewModel.uiState.collectAsState()
    val navController: NavHostController = rememberNavController()

    RapidReadTheme(theme = state.settings.theme) {
        NavHost(navController = navController, startDestination = Routes.HOME) {
            composable(Routes.HOME) {
                HomeScreen(
                    onStartReading = { text ->
                        viewModel.loadText(text)
                        navController.navigate(Routes.READER)
                    },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }
            composable(Routes.READER) {
                ReaderScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
        }
    }
}
