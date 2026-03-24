package com.dev.habitwallpaper.features.habit.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.habitwallpaper.core.wallpaper.WallpaperManager
import com.dev.habitwallpaper.domain.usecase.SyncGitHubContributionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "GitHubTrackingVM"

data class GitHubSyncUiState(
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
    val error: String? = null
)

/**
 * ViewModel for on-demand GitHub contribution sync from any screen that
 * displays a "Sync now" button for a habit with a linked GitHub account.
 */
@HiltViewModel
class GitHubTrackingViewModel @Inject constructor(
    private val syncGitHubContributions: SyncGitHubContributionsUseCase,
    private val wallpaperManager: WallpaperManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(GitHubSyncUiState())
    val uiState: StateFlow<GitHubSyncUiState> = _uiState.asStateFlow()

    /**
     * Triggers a manual sync for the habit identified by [habitId].
     * Updates the UI state with loading / success / error feedback.
     */
    fun syncContributions(habitId: Long) {
        viewModelScope.launch {
            Log.d(TAG, "Manual sync triggered for habitId=$habitId")
            _uiState.update { it.copy(isSyncing = true, error = null, lastSyncMessage = null) }

            val result = syncGitHubContributions(habitId)

            result.fold(
                onSuccess = { todayUpdated ->
                    if (todayUpdated) {
                        wallpaperManager.triggerUpdate()
                        Log.i(TAG, "Manual sync updated today's completion for habitId=$habitId — wallpaper refreshed")
                    } else {
                        Log.i(TAG, "Manual sync completed — no new completions for habitId=$habitId")
                    }
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            lastSyncMessage = if (todayUpdated) "Contributions synced!" else "Already up to date."
                        )
                    }
                },
                onFailure = { throwable ->
                    Log.e(TAG, "Manual sync failed for habitId=$habitId: ${throwable.message}", throwable)
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            error = "Sync failed: ${throwable.message ?: "Unknown error"}"
                        )
                    }
                }
            )
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(lastSyncMessage = null, error = null) }
    }
}
