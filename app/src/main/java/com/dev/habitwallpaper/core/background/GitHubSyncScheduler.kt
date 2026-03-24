package com.dev.habitwallpaper.core.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules and manages the periodic [GitHubSyncWorker].
 *
 * The worker runs once per day with a network connectivity constraint.
 * Call [scheduleGitHubSync] as early as possible in the application
 * lifecycle (e.g., in [com.dev.habitwallpaper.HabitApplication.onCreate]).
 * Subsequent calls are idempotent because [ExistingPeriodicWorkPolicy.KEEP]
 * prevents re-enqueuing an already-scheduled worker.
 */
@Singleton
class GitHubSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun scheduleGitHubSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<GitHubSyncWorker>(
            repeatInterval = 1L,
            repeatIntervalTimeUnit = TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            GitHubSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun cancelGitHubSync() {
        WorkManager.getInstance(context).cancelUniqueWork(GitHubSyncWorker.WORK_NAME)
    }
}

