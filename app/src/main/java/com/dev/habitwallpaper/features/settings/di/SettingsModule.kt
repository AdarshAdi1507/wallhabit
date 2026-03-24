package com.dev.habitwallpaper.features.settings.di

import com.dev.habitwallpaper.features.settings.data.repository.SettingsRepositoryImpl
import com.dev.habitwallpaper.features.settings.domain.repository.SettingsRepository
import com.dev.habitwallpaper.features.settings.domain.usecase.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        settingsRepositoryImpl: SettingsRepositoryImpl
    ): SettingsRepository

    companion object {
        @Provides
        @Singleton
        fun provideSettingsUseCases(repository: SettingsRepository): SettingsUseCases {
            return SettingsUseCases(
                updateUserName = UpdateUserName(repository),
                updateStartOfWeek = UpdateStartOfWeek(repository),
                updateDefaultHabitDuration = UpdateDefaultHabitDuration(repository),
                toggleNotifications = ToggleNotifications(repository),
                updateReminderTime = UpdateReminderTime(repository),
                toggleQuotes = ToggleQuotes(repository),
                toggleWallpaperAutoUpdate = ToggleWallpaperAutoUpdate(repository),
                refreshWallpaper = RefreshWallpaper(repository),
                resetWallpaperCustomization = ResetWallpaperCustomization(repository),
                updateAppTheme = UpdateAppTheme(repository),
                resetAllData = ResetAllData(repository)
            )
        }
    }
}
