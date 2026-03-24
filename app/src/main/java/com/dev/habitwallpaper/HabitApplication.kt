package com.dev.habitwallpaper

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.dev.habitwallpaper.core.background.GitHubSyncScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class HabitApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var gitHubSyncScheduler: GitHubSyncScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Schedule the daily GitHub contribution sync.
        // WorkManager's KEEP policy makes this call idempotent.
        gitHubSyncScheduler.scheduleGitHubSync()
    }
}
