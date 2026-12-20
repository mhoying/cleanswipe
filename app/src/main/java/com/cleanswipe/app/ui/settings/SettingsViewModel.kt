package com.cleanswipe.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cleanswipe.app.data.local.UserPreferencesStore
import com.cleanswipe.app.domain.model.ThemeMode
import com.cleanswipe.app.domain.model.UserPreferences
import com.cleanswipe.app.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesStore: UserPreferencesStore,
    private val photoRepository: PhotoRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesStore.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesStore.setThemeMode(mode)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setDynamicColorEnabled(enabled)
        }
    }

    fun resetAllReviewedHistory() {
        viewModelScope.launch {
            photoRepository.clearAllHistory()
        }
    }

    companion object {
        fun factory(
            preferencesStore: UserPreferencesStore,
            photoRepository: PhotoRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(preferencesStore, photoRepository) as T
            }
        }
    }
}
