package com.dev.habitwallpaper.features.settings.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.dev.habitwallpaper.core.notification.AlarmScheduler
import com.dev.habitwallpaper.core.wallpaper.WallpaperManager
import com.dev.habitwallpaper.data.local.dao.HabitDao
import com.dev.habitwallpaper.domain.model.WallpaperCustomization
import com.dev.habitwallpaper.domain.repository.HabitRepository
import com.dev.habitwallpaper.domain.repository.UserPreferencesRepository
import com.dev.habitwallpaper.features.settings.domain.model.AppTheme
import com.dev.habitwallpaper.features.settings.domain.model.StartOfWeek
import com.dev.habitwallpaper.features.settings.domain.model.UserSettings
import com.dev.habitwallpaper.features.settings.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings_prefs")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val habitDao: HabitDao,
    private val habitRepository: HabitRepository,
    private val alarmScheduler: AlarmScheduler,
    private val wallpaperManager: WallpaperManager
) : SettingsRepository {

    private object PreferencesKeys {
        val START_OF_WEEK = stringPreferencesKey("start_of_week")
        val DEFAULT_HABIT_DURATION = intPreferencesKey("default_habit_duration")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_TIME = stringPreferencesKey("reminder_time")
        val QUOTES_ENABLED = booleanPreferencesKey("quotes_enabled")
        val WALLPAPER_AUTO_UPDATE = booleanPreferencesKey("wallpaper_auto_update")
        val APP_THEME = stringPreferencesKey("app_theme")
    }

    override fun getUserSettings(): Flow<UserSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val userName = userPreferencesRepository.userName.first() ?: ""
            UserSettings(
                userName = userName,
                startOfWeek = StartOfWeek.valueOf(
                    preferences[PreferencesKeys.START_OF_WEEK] ?: StartOfWeek.MONDAY.name
                ),
                defaultHabitDuration = preferences[PreferencesKeys.DEFAULT_HABIT_DURATION] ?: 21,
                notificationsEnabled = preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true,
                reminderTime = preferences[PreferencesKeys.REMINDER_TIME] ?: "09:00",
                quotesEnabled = preferences[PreferencesKeys.QUOTES_ENABLED] ?: true,
                wallpaperAutoUpdate = preferences[PreferencesKeys.WALLPAPER_AUTO_UPDATE] ?: true,
                appTheme = AppTheme.valueOf(
                    preferences[PreferencesKeys.APP_THEME] ?: AppTheme.SYSTEM.name
                )
            )
        }

    override suspend fun updateUserName(name: String) {
        userPreferencesRepository.saveUserName(name)
    }

    override suspend fun updateStartOfWeek(startOfWeek: StartOfWeek) {
        context.settingsDataStore.edit { it[PreferencesKeys.START_OF_WEEK] = startOfWeek.name }
    }

    override suspend fun updateDefaultHabitDuration(duration: Int) {
        context.settingsDataStore.edit { it[PreferencesKeys.DEFAULT_HABIT_DURATION] = duration }
    }

    override suspend fun toggleNotifications(enabled: Boolean) {
        context.settingsDataStore.edit { it[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled }
        // Reschedule or cancel all habit alarms based on the new state
        try {
            val habits = habitRepository.getAllHabits().first()
            habits.forEach { habit ->
                if (enabled && !habit.isPaused && habit.reminderTime != null) {
                    alarmScheduler.scheduleHabitReminders(habit)
                    Log.d("SettingsRepo", "Rescheduled alarm for habit: ${habit.name}")
                } else if (!enabled) {
                    alarmScheduler.cancelHabitReminders(habit)
                    Log.d("SettingsRepo", "Cancelled alarm for habit: ${habit.name}")
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsRepo", "Error toggling notifications", e)
        }
    }

    override suspend fun updateReminderTime(time: String) {
        context.settingsDataStore.edit { it[PreferencesKeys.REMINDER_TIME] = time }
        // Reschedule all active habit alarms with updated time
        try {
            val notificationsEnabled = context.settingsDataStore.data.first()[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true
            if (notificationsEnabled) {
                val habits = habitRepository.getAllHabits().first()
                habits.forEach { habit ->
                    if (!habit.isPaused && habit.reminderTime != null) {
                        alarmScheduler.scheduleHabitReminders(habit)
                        Log.d("SettingsRepo", "Rescheduled alarm for habit: ${habit.name} at $time")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SettingsRepo", "Error updating reminder time", e)
        }
    }

    override suspend fun toggleQuotes(enabled: Boolean) {
        context.settingsDataStore.edit { it[PreferencesKeys.QUOTES_ENABLED] = enabled }
    }

    override suspend fun toggleWallpaperAutoUpdate(enabled: Boolean) {
        context.settingsDataStore.edit { it[PreferencesKeys.WALLPAPER_AUTO_UPDATE] = enabled }
    }

    override suspend fun refreshWallpaper() {
        Log.d("SettingsRepo", "Manual wallpaper refresh triggered")
        wallpaperManager.triggerUpdate()
    }

    override suspend fun resetWallpaperCustomization() {
        Log.d("SettingsRepo", "Resetting wallpaper customization to defaults")
        userPreferencesRepository.updateWallpaperCustomization(WallpaperCustomization.Default)
        wallpaperManager.triggerUpdate()
    }

    override suspend fun updateAppTheme(theme: AppTheme) {
        context.settingsDataStore.edit { it[PreferencesKeys.APP_THEME] = theme.name }
    }

    override suspend fun resetAllData() {
        context.settingsDataStore.edit { it.clear() }
        userPreferencesRepository.updateWallpaperCustomization(WallpaperCustomization.Default)
        habitDao.deleteAllHabits()
        habitDao.deleteAllCompletions()
        wallpaperManager.triggerUpdate()
        Log.d("SettingsRepo", "All data reset")
    }

}
