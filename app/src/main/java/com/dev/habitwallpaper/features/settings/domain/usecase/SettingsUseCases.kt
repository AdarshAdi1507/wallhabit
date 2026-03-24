package com.dev.habitwallpaper.features.settings.domain.usecase

import com.dev.habitwallpaper.features.settings.domain.model.AppTheme
import com.dev.habitwallpaper.features.settings.domain.model.StartOfWeek
import com.dev.habitwallpaper.features.settings.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateUserName @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(name: String) = repository.updateUserName(name)
}

class UpdateStartOfWeek @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(startOfWeek: StartOfWeek) = repository.updateStartOfWeek(startOfWeek)
}

class UpdateDefaultHabitDuration @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(duration: Int) = repository.updateDefaultHabitDuration(duration)
}

class ToggleNotifications @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = repository.toggleNotifications(enabled)
}

class UpdateReminderTime @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(time: String) = repository.updateReminderTime(time)
}

class ToggleQuotes @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = repository.toggleQuotes(enabled)
}

class ToggleWallpaperAutoUpdate @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = repository.toggleWallpaperAutoUpdate(enabled)
}

class RefreshWallpaper @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke() = repository.refreshWallpaper()
}

class ResetWallpaperCustomization @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke() = repository.resetWallpaperCustomization()
}

class UpdateAppTheme @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(theme: AppTheme) = repository.updateAppTheme(theme)
}

class ResetAllData @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke() = repository.resetAllData()
}

data class SettingsUseCases(
    val updateUserName: UpdateUserName,
    val updateStartOfWeek: UpdateStartOfWeek,
    val updateDefaultHabitDuration: UpdateDefaultHabitDuration,
    val toggleNotifications: ToggleNotifications,
    val updateReminderTime: UpdateReminderTime,
    val toggleQuotes: ToggleQuotes,
    val toggleWallpaperAutoUpdate: ToggleWallpaperAutoUpdate,
    val refreshWallpaper: RefreshWallpaper,
    val resetWallpaperCustomization: ResetWallpaperCustomization,
    val updateAppTheme: UpdateAppTheme,
    val resetAllData: ResetAllData
)
