package com.dev.habitwallpaper.features.habit.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.habitwallpaper.core.notification.AlarmScheduler
import com.dev.habitwallpaper.core.wallpaper.WallpaperManager
import com.dev.habitwallpaper.domain.model.Habit
import com.dev.habitwallpaper.domain.model.HabitCategory
import com.dev.habitwallpaper.domain.model.TrackingType
import com.dev.habitwallpaper.domain.repository.GitHubRepository
import com.dev.habitwallpaper.domain.usecase.CreateHabitUseCase
import com.dev.habitwallpaper.domain.usecase.SyncGitHubContributionsUseCase
import com.dev.habitwallpaper.features.habit.presentation.state.GitHubValidationStatus
import com.dev.habitwallpaper.features.habit.presentation.state.HabitUIState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

private const val TAG = "HabitViewModel"

/** Keywords that trigger the GitHub monitoring prompt when typed in the habit name. */
private val GITHUB_KEYWORDS = listOf("github", "coding", "commit", "code", "git")

@OptIn(FlowPreview::class)
@HiltViewModel
class HabitViewModel @Inject constructor(
    private val createHabitUseCase: CreateHabitUseCase,
    private val gitHubRepository: GitHubRepository,
    private val syncGitHubContributions: SyncGitHubContributionsUseCase,
    private val alarmScheduler: AlarmScheduler,
    private val wallpaperManager: WallpaperManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitUIState())
    val uiState: StateFlow<HabitUIState> = _uiState.asStateFlow()

    private val _customDuration = MutableStateFlow("")
    val customDuration: StateFlow<String> = _customDuration.asStateFlow()

    /** Tracks the current validation coroutine so it can be cancelled if the user types again. */
    private var validationJob: Job? = null

    init {
        observeNameChanges()
    }

    // ── Name change observer ───────────────────────────────────────────────

    private fun observeNameChanges() {
        viewModelScope.launch {
            _uiState
                .map { it.habitName }
                .distinctUntilChanged()
                .debounce(600L)
                .collect { name ->
                    if (name.isNotBlank()) {
                        detectAndSetCategory(name)
                        checkForGitHubKeywords(name)
                    }
                }
        }
    }

    // ── GitHub keyword detection ───────────────────────────────────────────

    private fun checkForGitHubKeywords(name: String) {
        val lower = name.lowercase()
        val containsKeyword = GITHUB_KEYWORDS.any { lower.contains(it) }
        // Show the prompt only once per habit-creation session
        if (containsKeyword &&
            !_uiState.value.isGitHubTrackingEnabled &&
            !_uiState.value.showGitHubDialog &&
            !_uiState.value.showGitHubUsernamePrompt
        ) {
            Log.d(TAG, "GitHub keyword detected in habit name '$name' — showing prompt")
            _uiState.update { it.copy(showGitHubDialog = true) }
        }
    }

    /** User tapped "Yes" on the GitHub monitoring prompt. */
    fun onGitHubDialogConfirm() {
        _uiState.update {
            it.copy(
                showGitHubDialog = false,
                showGitHubUsernamePrompt = true,
                githubUsername = "",
                githubValidationStatus = GitHubValidationStatus.IDLE
            )
        }
    }

    /** User tapped "No Thanks" on the GitHub monitoring prompt. */
    fun onGitHubDialogDismiss() {
        _uiState.update {
            it.copy(
                showGitHubDialog = false,
                isGitHubTrackingEnabled = false,
                githubUsername = ""
            )
        }
    }

    // ── Username input dialog ──────────────────────────────────────────────

    /**
     * Called whenever the text in the username field changes.
     * Resets validation state so the user must re-validate after editing.
     */
    fun onGitHubUsernameChange(username: String) {
        validationJob?.cancel()
        _uiState.update {
            it.copy(
                githubUsername = username,
                githubValidationStatus = GitHubValidationStatus.IDLE
            )
        }
    }

    /**
     * Validates the currently entered username against the GitHub REST API.
     * Transitions through VALIDATING → VALID / INVALID / ERROR.
     */
    fun validateGitHubUsername() {
        val username = _uiState.value.githubUsername.trim()
        if (username.isBlank()) return

        validationJob?.cancel()
        validationJob = viewModelScope.launch {
            Log.d(TAG, "Starting username validation for '$username'")
            _uiState.update { it.copy(githubValidationStatus = GitHubValidationStatus.VALIDATING) }

            val result = gitHubRepository.validateUsername(username)

            result.fold(
                onSuccess = { isValid ->
                    val newStatus = if (isValid) GitHubValidationStatus.VALID else GitHubValidationStatus.INVALID
                    Log.i(TAG, "Validation result for '$username': $newStatus")
                    _uiState.update { it.copy(githubValidationStatus = newStatus) }
                },
                onFailure = { error ->
                    Log.e(TAG, "Validation network error for '$username': ${error.message}")
                    _uiState.update { it.copy(githubValidationStatus = GitHubValidationStatus.ERROR) }
                }
            )
        }
    }

    /**
     * Called when the user taps "Connect" after a VALID status.
     * Locks in the username and closes the dialog.
     */
    fun onGitHubUsernameConfirm() {
        val username = _uiState.value.githubUsername.trim()
        if (username.isBlank() || _uiState.value.githubValidationStatus != GitHubValidationStatus.VALID) return

        Log.i(TAG, "GitHub username confirmed: '$username'")
        _uiState.update {
            it.copy(
                showGitHubUsernamePrompt = false,
                isGitHubTrackingEnabled = true
            )
        }
    }

    /** User cancelled the username dialog. */
    fun onGitHubUsernameDialogDismiss() {
        validationJob?.cancel()
        _uiState.update {
            it.copy(
                showGitHubUsernamePrompt = false,
                isGitHubTrackingEnabled = false,
                githubUsername = "",
                githubValidationStatus = GitHubValidationStatus.IDLE
            )
        }
    }

    /** Removes the linked GitHub account from this habit setup. */
    fun clearGitHubTracking() {
        _uiState.update {
            it.copy(
                isGitHubTrackingEnabled = false,
                githubUsername = "",
                githubValidationStatus = GitHubValidationStatus.IDLE
            )
        }
    }

    // ── Category auto-detection ────────────────────────────────────────────

    private fun detectAndSetCategory(name: String) {
        val lowercaseName = name.lowercase()
        val detectedCategory = when {
            listOf(
                "gym", "workout", "run", "fitness", "exercise", "training", "sport", "yoga", "walk", "swim", "cycling",
                "bike", "pilates", "cardio", "strength", "lift", "weights", "crossfit", "hiit", "stretching", "plank",
                "pushup", "situp", "squat", "marathon", "triathlon", "hike", "climb", "boxing", "martial arts", "karate",
                "dance", "zumba", "aerobics", "football", "soccer", "basketball", "tennis", "badminton", "rowing", "surf",
                "skate", "ski", "jog", "athlete", "track", "field", "volleyball", "golf", "rugby", "hockey", "baseball",
                "wrestling", "mma", "taekwondo", "judo", "fencing", "archery", "bowling", "cricket", "tabata", "burpee"
            ).any { lowercaseName.contains(it) } -> HabitCategory.FITNESS

            listOf(
                "meditation", "sleep", "water", "diet", "medicine", "health", "fruit", "doctor", "hydration", "vitamin",
                "calorie", "keto", "vegan", "vegetarian", "nutrition", "protein", "breakfast", "lunch", "dinner", "snack",
                "salad", "veggie", "organic", "fasting", "detox", "dentist", "checkup", "posture", "skin", "hair", "teeth",
                "brush", "floss", "sunscreen", "nap", "rest", "recovery", "therapy", "counsel", "supplement", "mineral",
                "sugar", "salt", "fiber", "carb", "fat", "weight", "bmi", "blood", "pressure", "heart", "lung", "brain"
            ).any { lowercaseName.contains(it) } -> HabitCategory.HEALTH

            listOf(
                "coding", "read", "study", "book", "course", "learn", "language", "guitar", "piano", "skill", "lesson",
                "program", "python", "java", "kotlin", "swift", "javascript", "math", "science", "history", "philosophy",
                "write", "poem", "novel", "library", "podcast", "documentary", "exam", "test", "quiz", "homework",
                "flashcard", "workshop", "seminar", "tutorial", "lecture", "instrument", "violin", "drum", "sing", "art",
                "draw", "paint", "sketch", "sculpt", "craft", "knit", "sew", "photography", "video", "edit",
                "spanish", "french", "german", "chinese", "japanese", "korean", "russian", "arabic", "sign language"
            ).any { lowercaseName.contains(it) } -> HabitCategory.LEARNING

            listOf(
                "work", "focus", "email", "task", "project", "plan", "productivity", "writing", "meeting", "deep work",
                "pomodoro", "checklist", "todo", "calendar", "schedule", "deadline", "organize", "clean", "inbox",
                "document", "spreadsheet", "report", "presentation", "client", "business", "career", "money", "budget",
                "save", "invest", "stock", "finance", "tax", "banking", "invoice", "call", "office", "resume",
                "job", "interview", "delegate", "prioritize", "efficiency", "workflow"
            ).any { lowercaseName.contains(it) } -> HabitCategory.PRODUCTIVITY

            listOf(
                "mindful", "breath", "calm", "journal", "relax", "zen", "grateful", "gratitude", "prayer", "worship",
                "church", "mosque", "temple", "silence", "solitude", "reflect", "intention", "manifest", "affirm",
                "presence", "peace", "stillness", "tai chi", "qigong", "spa", "massage", "sauna", "bath", "nature",
                "forest", "spiritual", "soul", "kindness", "compassion", "empathy", "forgive", "tarot", "manifestation"
            ).any { lowercaseName.contains(it) } -> HabitCategory.MINDFULNESS

            listOf(
                "lifestyle", "hobby", "cook", "garden", "social", "family", "friend", "pet", "dog", "cat",
                "talk", "visit", "travel", "trip", "vacation", "park", "outdoor", "shop", "grocery",
                "meal prep", "laundry", "dish", "vacuum", "sweep", "recycle", "community", "volunteer", "charity",
                "event", "party", "concert", "movie", "game", "collection", "diy", "home", "decor", "fashion",
                "style", "clothes", "makeup", "grooming", "plant", "water plants"
            ).any { lowercaseName.contains(it) } -> HabitCategory.LIFESTYLE

            listOf(
                "development", "growth", "routine", "discipline", "goal", "habit", "morning", "evening", "night",
                "wakeup", "early", "bedtime", "wake", "mirror", "confidence", "speech", "public speaking", "leadership",
                "mentor", "coach", "feedback", "review", "change", "improve", "transform", "mindset", "motivation",
                "inspiration", "time management", "self-care", "self-love", "boundaries", "assertive"
            ).any { lowercaseName.contains(it) } -> HabitCategory.PERSONAL_DEVELOPMENT

            else -> null
        }

        detectedCategory?.let { category ->
            if (_uiState.value.category != category) {
                _uiState.update { it.copy(category = category) }
            }
        }
    }

    // ── Form field handlers ────────────────────────────────────────────────

    fun onHabitNameChange(newName: String) {
        _uiState.update { it.copy(habitName = newName, error = null) }
    }

    fun onDescriptionChange(desc: String) {
        _uiState.update { it.copy(description = desc) }
    }

    fun onCategoryChange(cat: HabitCategory) {
        _uiState.update { it.copy(category = cat) }
    }

    fun onDurationChange(days: Int) {
        _uiState.update { it.copy(durationDays = days) }
    }

    fun onCustomDurationChange(daysString: String) {
        val filtered = daysString.filter { it.isDigit() }
        _customDuration.value = filtered
        filtered.toIntOrNull()?.let { days ->
            _uiState.update { it.copy(durationDays = days.coerceIn(1, 365)) }
        }
    }

    fun onStartDateChange(date: LocalDate) {
        _uiState.update { it.copy(startDate = date) }
    }

    fun onReminderEnabledChange(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isReminderEnabled = enabled,
                reminderTime = if (enabled) it.reminderTime ?: LocalTime.of(9, 0) else null,
                reminderDays = if (enabled && it.reminderDays.isEmpty()) DayOfWeek.entries.toList() else it.reminderDays
            )
        }
    }

    fun onReminderModeChange(isDaily: Boolean) {
        _uiState.update {
            it.copy(
                isDaily = isDaily,
                reminderDays = if (isDaily) DayOfWeek.entries.toList() else emptyList()
            )
        }
    }

    fun toggleReminderDay(day: DayOfWeek) {
        _uiState.update { state ->
            val days = state.reminderDays.toMutableList().apply {
                if (contains(day)) remove(day) else add(day)
            }
            state.copy(reminderDays = days, isDaily = days.size == 7)
        }
    }

    fun onReminderTimeChange(time: LocalTime) {
        _uiState.update { it.copy(reminderTime = time) }
    }

    fun onTrackingTypeChange(type: TrackingType) {
        _uiState.update { it.copy(trackingType = type) }
    }

    fun onGoalValueChange(value: Float) {
        _uiState.update { it.copy(goalValue = value) }
    }

    fun onColorChange(color: Int?) {
        _uiState.update { it.copy(color = color) }
    }

    fun onIconChange(icon: String?) {
        _uiState.update { it.copy(icon = icon) }
    }

    fun onWallpaperSelectedChange(selected: Boolean) {
        _uiState.update { it.copy(isWallpaperSelected = selected) }
    }

    // ── Save & initial GitHub sync ─────────────────────────────────────────

    fun saveHabit() {
        val s = _uiState.value
        if (s.habitName.isBlank()) {
            _uiState.update { it.copy(error = "Please enter a habit name") }
            return
        }
        if (s.durationDays <= 0) {
            _uiState.update { it.copy(error = "Please enter a valid duration") }
            return
        }
        if (s.isReminderEnabled && s.reminderDays.isEmpty()) {
            _uiState.update { it.copy(error = "Please select at least one day for reminders") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val resolvedUsername = if (s.isGitHubTrackingEnabled) s.githubUsername.trim().ifBlank { null } else null

                val habit = Habit(
                    name = s.habitName,
                    description = s.description,
                    category = s.category,
                    durationDays = s.durationDays,
                    startDate = s.startDate,
                    reminderTime = if (s.isReminderEnabled) s.reminderTime ?: LocalTime.of(9, 0) else null,
                    reminderDays = if (s.isReminderEnabled) s.reminderDays else emptyList(),
                    trackingType = s.trackingType,
                    goalValue = s.goalValue,
                    color = s.color,
                    icon = s.icon,
                    isWallpaperSelected = s.isWallpaperSelected,
                    githubUsername = resolvedUsername
                )

                val habitId = createHabitUseCase(habit)
                Log.i(TAG, "Habit saved: id=$habitId name='${habit.name}' githubUsername=$resolvedUsername")

                if (habit.reminderTime != null) {
                    alarmScheduler.scheduleHabitReminders(habit.copy(id = habitId))
                }

                // ── Initial GitHub sync immediately after save ──────────────
                if (resolvedUsername != null) {
                    Log.d(TAG, "Running initial GitHub sync for new habit id=$habitId (last 7 days)")
                    val syncResult = syncGitHubContributions(habitId, initialSync = true)
                    syncResult.fold(
                        onSuccess = { todayUpdated ->
                            Log.i(TAG, "Initial sync done. Today's completion inserted: $todayUpdated")
                            if (todayUpdated || habit.isWallpaperSelected) {
                                wallpaperManager.triggerUpdate()
                            }
                        },
                        onFailure = { error ->
                            // Initial sync failure is non-fatal — log it but still mark the habit as saved.
                            // The daily WorkManager job will retry tomorrow.
                            Log.e(TAG, "Initial GitHub sync failed (will retry via background worker): ${error.message}")
                        }
                    )
                } else if (habit.isWallpaperSelected) {
                    wallpaperManager.triggerUpdate()
                }

                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save habit: ${e.message}", e)
                _uiState.update { it.copy(isSaving = false, error = e.message ?: "Failed to save habit") }
            }
        }
    }
}
