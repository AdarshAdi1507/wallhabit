package com.dev.habitwallpaper.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.habitwallpaper.features.settings.domain.model.AppTheme
import com.dev.habitwallpaper.features.settings.domain.model.StartOfWeek
import com.dev.habitwallpaper.features.settings.domain.model.UserSettings
import com.dev.habitwallpaper.features.settings.domain.repository.SettingsRepository
import com.dev.habitwallpaper.features.settings.domain.usecase.SettingsUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val useCases: SettingsUseCases
) : ViewModel() {

    val uiState: StateFlow<UserSettings> = repository.getUserSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    /** Derived StateFlow for root-level theme observation — no extra collection needed. */
    val appTheme: StateFlow<AppTheme> = uiState
        .map { it.appTheme }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppTheme.SYSTEM
        )

    /** One-shot event emitted after a manual wallpaper refresh succeeds. */
    private val _wallpaperRefreshed = MutableSharedFlow<Unit>()
    val wallpaperRefreshed: SharedFlow<Unit> = _wallpaperRefreshed.asSharedFlow()

    fun updateUserName(name: String) {
        viewModelScope.launch { useCases.updateUserName(name) }
    }

    fun updateStartOfWeek(startOfWeek: StartOfWeek) {
        viewModelScope.launch { useCases.updateStartOfWeek(startOfWeek) }
    }

    fun updateDefaultHabitDuration(duration: Int) {
        viewModelScope.launch { useCases.updateDefaultHabitDuration(duration) }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch { useCases.toggleNotifications(enabled) }
    }

    fun updateReminderTime(time: String) {
        viewModelScope.launch { useCases.updateReminderTime(time) }
    }

    fun toggleQuotes(enabled: Boolean) {
        viewModelScope.launch { useCases.toggleQuotes(enabled) }
    }

    fun toggleWallpaperAutoUpdate(enabled: Boolean) {
        viewModelScope.launch { useCases.toggleWallpaperAutoUpdate(enabled) }
    }

    fun refreshWallpaper() {
        viewModelScope.launch {
            useCases.refreshWallpaper()
            _wallpaperRefreshed.emit(Unit)
        }
    }

    fun resetWallpaperCustomization() {
        viewModelScope.launch { useCases.resetWallpaperCustomization() }
    }

    fun updateAppTheme(theme: AppTheme) {
        viewModelScope.launch { useCases.updateAppTheme(theme) }
    }

    fun resetAllData() {
        viewModelScope.launch { useCases.resetAllData() }
    }
}
