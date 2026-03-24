package com.dev.habitwallpaper.features.habit.presentation.state

import com.dev.habitwallpaper.domain.model.HabitCategory
import com.dev.habitwallpaper.domain.model.TrackingType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** All states the GitHub username field can be in while the dialog is open. */
enum class GitHubValidationStatus {
    IDLE,          // Nothing typed yet / just opened
    VALIDATING,    // API call in progress — show spinner, disable confirm
    VALID,         // HTTP 200 — show success message, enable confirm
    INVALID,       // HTTP 404 — show error message, block confirm
    ERROR          // Network / server error — show retry message
}

data class HabitUIState(
    val habitName: String = "",
    val description: String = "",
    val category: HabitCategory = HabitCategory.GENERAL,
    val durationDays: Int = 30,
    val startDate: LocalDate = LocalDate.now(),
    val reminderTime: LocalTime? = null,
    val reminderDays: List<DayOfWeek> = emptyList(),
    val isReminderEnabled: Boolean = false,
    val isDaily: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false,
    val trackingType: TrackingType = TrackingType.BINARY,
    val goalValue: Float = 1f,
    val color: Int? = null,
    val icon: String? = null,
    val isWallpaperSelected: Boolean = false,

    // ── GitHub tracking ────────────────────────────────────────────────────
    /** Whether to show the "Do you want to track GitHub?" prompt. */
    val showGitHubDialog: Boolean = false,
    /** Whether to show the username-input dialog (step 2). */
    val showGitHubUsernamePrompt: Boolean = false,
    /** The text currently typed in the username field. */
    val githubUsername: String = "",
    /** Validation state of the username currently in the dialog. */
    val githubValidationStatus: GitHubValidationStatus = GitHubValidationStatus.IDLE,
    /** True once a username has been validated and confirmed by the user. */
    val isGitHubTrackingEnabled: Boolean = false
)
