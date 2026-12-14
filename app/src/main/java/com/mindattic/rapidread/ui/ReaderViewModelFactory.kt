package com.mindattic.rapidread.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mindattic.rapidread.data.SettingsRepository

class ReaderViewModelFactory(
    private val application: Application,
    private val settingsRepository: SettingsRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ReaderViewModel::class.java))
        return ReaderViewModel(application, settingsRepository) as T
    }
}
