package com.dev.habitwallpaper.core.background

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dev.habitwallpaper.core.wallpaper.WallpaperManager
import com.dev.habitwallpaper.domain.repository.HabitRepository
import com.dev.habitwallpaper.domain.usecase.SyncGitHubContributionsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

private const val TAG = "GitHubSyncWorker"

/**
 * A periodic WorkManager worker that runs once every 24 hours and fetches
 * the latest GitHub contribution data for every habit that has a
 * `githubUsername` configured.
 *
 * Uses [HiltWorker] + [AssistedInject] so Hilt can satisfy non-assisted
 * dependencies through the [HiltWorkerFactory] registered in
 * [com.dev.habitwallpaper.HabitApplication].
 *
 * After syncing all habits the worker triggers a wallpaper broadcast via
 * [WallpaperManager] whenever today's contribution status changed so that the
 * live wallpaper grid reflects the latest data immediately.
 */
@HiltWorker
class GitHubSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val habitRepository: HabitRepository,
    private val syncGitHubContributions: SyncGitHubContributionsUseCase,
    private val wallpaperManager: WallpaperManager
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val WORK_NAME = "github_sync_daily"
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "GitHub sync worker started (attempt ${runAttemptCount + 1})")

        return try {
            val allHabits = habitRepository.getAllHabits().first()
            val githubHabits = allHabits.filter { !it.githubUsername.isNullOrBlank() }

            if (githubHabits.isEmpty()) {
                Log.d(TAG, "No habits with GitHub username found — nothing to sync")
                return Result.success()
            }

            Log.d(TAG, "Syncing ${githubHabits.size} GitHub-linked habit(s)")

            var wallpaperNeedsUpdate = false

            for (habit in githubHabits) {
                Log.d(TAG, "Syncing habit '${habit.name}' (@${habit.githubUsername})")
                val result = syncGitHubContributions(habit.id)
                result.fold(
                    onSuccess = { todayUpdated ->
                        Log.i(TAG, "  ✓ '${habit.name}': sync done (todayUpdated=$todayUpdated)")
                        if (todayUpdated) wallpaperNeedsUpdate = true
                    },
                    onFailure = { error ->
                        // Log but continue — a single habit failure must not abort the others
                        Log.e(TAG, "  ✗ '${habit.name}': sync failed — ${error.message}")
                    }
                )
            }

            if (wallpaperNeedsUpdate) {
                Log.d(TAG, "At least one habit was updated today — triggering wallpaper refresh")
                wallpaperManager.triggerUpdate()
            }

            Log.i(TAG, "GitHub sync worker finished successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "GitHub sync worker encountered a fatal error: ${e.message}", e)
            // Retry once on transient failures; give up on the second attempt
            if (runAttemptCount < 1) Result.retry() else Result.failure()
        }
    }
}
