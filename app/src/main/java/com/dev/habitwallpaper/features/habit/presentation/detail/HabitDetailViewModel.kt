package com.dev.habitwallpaper.features.habit.presentation.detail

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.habitwallpaper.core.wallpaper.WallpaperManager
import com.dev.habitwallpaper.domain.model.Achievement
import com.dev.habitwallpaper.domain.model.Habit
import com.dev.habitwallpaper.domain.model.HabitCompletion
import com.dev.habitwallpaper.domain.model.Milestone
import com.dev.habitwallpaper.domain.model.MilestoneThresholds
import com.dev.habitwallpaper.domain.repository.GitHubRepository
import com.dev.habitwallpaper.domain.repository.HabitRepository
import com.dev.habitwallpaper.domain.usecase.GetHabitUseCase
import com.dev.habitwallpaper.domain.usecase.SetWallpaperHabitUseCase
import com.dev.habitwallpaper.domain.usecase.SyncGitHubContributionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private const val TAG = "HabitDetailViewModel"

// ── UI state ─────────────────────────────────────────────────────────────────

data class HabitDetailUiState(
    val habit: Habit? = null,
    val achievements: List<Achievement> = emptyList(),
    val isLoading: Boolean = true,
    val nextMilestone: Milestone? = null,
    val daysToNextMilestone: Int? = null,
    // GitHub sync feedback
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val syncError: String? = null,
    // Contribution history (UI-only, never written to Room)
    val isLoadingHistory: Boolean = false,
    val contributionHistory: List<HabitCompletion> = emptyList(),
    val showHistorySheet: Boolean = false,
    val historyError: String? = null
)

sealed class HabitDetailEvent {
    data class AchievementReached(val achievement: Achievement) : HabitDetailEvent()
}

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getHabitUseCase: GetHabitUseCase,
    private val setWallpaperHabitUseCase: SetWallpaperHabitUseCase,
    private val repository: HabitRepository,
    private val gitHubRepository: GitHubRepository,
    private val syncGitHubContributions: SyncGitHubContributionsUseCase,
    private val wallpaperManager: WallpaperManager
) : ViewModel() {

    private val habitId: Long = checkNotNull(savedStateHandle["habitId"])
    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private val _uiState = MutableStateFlow(HabitDetailUiState())
    val uiState: StateFlow<HabitDetailUiState> = _uiState.asStateFlow()

    private val _eventFlow = MutableSharedFlow<HabitDetailEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

    init {
        loadHabit()
        loadAchievements()
    }

    // ── Habit loading ──────────────────────────────────────────────────────

    private fun loadHabit() {
        getHabitUseCase(habitId)
            .onEach { habit ->
                habit?.let { h ->
                    val next = MilestoneThresholds.getNextMilestone(h.currentStreak)
                    val daysRemaining = next?.let { it.value - h.currentStreak }
                    _uiState.update {
                        it.copy(
                            habit = h,
                            isLoading = false,
                            nextMilestone = next,
                            daysToNextMilestone = daysRemaining
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
            .launchIn(viewModelScope)
    }

    private fun loadAchievements() {
        repository.getAchievementsForHabit(habitId)
            .onEach { achievements ->
                _uiState.update { it.copy(achievements = achievements) }
            }
            .launchIn(viewModelScope)
    }

    // ── Manual completion (only for non-GitHub habits) ─────────────────────

    fun toggleCompletion(date: LocalDate = LocalDate.now()) {
        val habit = _uiState.value.habit ?: return
        // GitHub habits must not be manually completed
        if (!habit.githubUsername.isNullOrBlank()) {
            Log.w(TAG, "toggleCompletion called on GitHub habit '${habit.name}' — ignored")
            return
        }
        viewModelScope.launch {
            val achievement = repository.toggleCompletion(habit.id, date)
            if (achievement != null) {
                _eventFlow.emit(HabitDetailEvent.AchievementReached(achievement))
            }
        }
    }

    fun setAsWallpaper() {
        viewModelScope.launch { setWallpaperHabitUseCase(habitId) }
    }

    // ── GitHub sync ────────────────────────────────────────────────────────

    /**
     * Manually triggers a full GitHub contribution sync for this habit.
     * Only works when the habit has a [githubUsername] set.
     */
    fun syncGitHubContributions() {
        val habit = _uiState.value.habit ?: return
        if (habit.githubUsername.isNullOrBlank()) return

        viewModelScope.launch {
            Log.d(TAG, "Manual GitHub sync triggered for habit '${habit.name}'")
            _uiState.update { it.copy(isSyncing = true, syncError = null, syncMessage = null) }

            val result = syncGitHubContributions(habitId)
            result.fold(
                onSuccess = { todayUpdated ->
                    if (todayUpdated) {
                        wallpaperManager.triggerUpdate()
                        Log.i(TAG, "Sync updated today's completion — wallpaper refreshed")
                    } else {
                        Log.i(TAG, "Sync completed — no new completions today")
                    }
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = if (todayUpdated) "Contributions synced!" else "Already up to date."
                        )
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Sync failed: ${error.message}", error)
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncError = "Unable to sync GitHub contributions. Please check your connection."
                        )
                    }
                }
            )
        }
    }

    fun clearSyncFeedback() {
        _uiState.update { it.copy(syncMessage = null, syncError = null) }
    }

    // ── Contribution history (display-only) ────────────────────────────────

    /**
     * Fetches the full contribution history for display in the history sheet.
     * Data is held in ViewModel state only and is never written to Room.
     */
    fun loadContributionHistory() {
        val habit = _uiState.value.habit ?: return
        val username = habit.githubUsername ?: return

        viewModelScope.launch {
            Log.d(TAG, "Loading contribution history for '@$username'")
            _uiState.update {
                it.copy(
                    isLoadingHistory = true,
                    historyError = null,
                    contributionHistory = emptyList(),
                    showHistorySheet = true
                )
            }

            // Fetch the last full year of contributions for the history view
            val today = LocalDate.now()
            val fromDate = maxOf(habit.startDate, today.minusYears(1)).format(isoFormatter)
            val toDate = minOf(habit.endDate, today).format(isoFormatter)

            val result = gitHubRepository.getContributionHistory(username, fromDate, toDate)
            result.fold(
                onSuccess = { history ->
                    val sorted = history.sortedByDescending { it.date }
                    Log.i(TAG, "Loaded ${sorted.size} history entries for '@$username'")
                    _uiState.update {
                        it.copy(isLoadingHistory = false, contributionHistory = sorted)
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to load history for '@$username': ${error.message}", error)
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            historyError = "Unable to load contribution history. Please check your connection."
                        )
                    }
                }
            )
        }
    }

    /**
     * Dismisses the history sheet and clears the cached data so the next
     * open always fetches fresh data from the API.
     */
    fun dismissHistorySheet() {
        Log.d(TAG, "History sheet dismissed — clearing cached history")
        _uiState.update {
            it.copy(
                showHistorySheet = false,
                contributionHistory = emptyList(),
                historyError = null,
                isLoadingHistory = false
            )
        }
    }
}
