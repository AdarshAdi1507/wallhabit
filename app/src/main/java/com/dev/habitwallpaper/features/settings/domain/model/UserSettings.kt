package com.dev.habitwallpaper.features.settings.domain.model

enum class AppTheme {
    LIGHT, DARK, SYSTEM
}

enum class StartOfWeek {
    MONDAY, SUNDAY
}

data class UserSettings(
    val userName: String = "",
    val startOfWeek: StartOfWeek = StartOfWeek.MONDAY,
    val defaultHabitDuration: Int = 21,
    val notificationsEnabled: Boolean = true,
    val reminderTime: String = "09:00",
    val quotesEnabled: Boolean = true,
    val wallpaperAutoUpdate: Boolean = true,
    val appTheme: AppTheme = AppTheme.SYSTEM
)
