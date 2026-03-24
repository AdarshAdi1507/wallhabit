package com.dev.habitwallpaper.features.settings.domain.repository

import com.dev.habitwallpaper.features.settings.domain.model.AppTheme
import com.dev.habitwallpaper.features.settings.domain.model.StartOfWeek
import com.dev.habitwallpaper.features.settings.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getUserSettings(): Flow<UserSettings>
    suspend fun updateUserName(name: String)
    suspend fun updateStartOfWeek(startOfWeek: StartOfWeek)
    suspend fun updateDefaultHabitDuration(duration: Int)
    suspend fun toggleNotifications(enabled: Boolean)
    suspend fun updateReminderTime(time: String)
    suspend fun toggleQuotes(enabled: Boolean)
    suspend fun toggleWallpaperAutoUpdate(enabled: Boolean)
    suspend fun refreshWallpaper()
    suspend fun resetWallpaperCustomization()
    suspend fun updateAppTheme(theme: AppTheme)
    suspend fun resetAllData()
}
