package com.dev.habitwallpaper.domain.usecase

import android.util.Log
import com.dev.habitwallpaper.data.local.dao.HabitDao
import com.dev.habitwallpaper.data.local.entity.CompletionEntity
import com.dev.habitwallpaper.domain.repository.GitHubRepository
import com.dev.habitwallpaper.domain.repository.HabitRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private const val TAG = "SyncGitHubUseCase"

/**
 * Fetches GitHub contribution data for a single habit and upserts matching
 * [CompletionEntity] rows into the Room database.
 *
 * When [initialSync] is true the window is capped to the last 7 days so the
 * user sees immediate results right after connecting their account.
 * When [initialSync] is false (background worker / manual trigger) the full
 * habit lifespan window (startDate → today) is used.
 *
 * Completions are inserted with OnConflictStrategy.IGNORE, so already-recorded
 * dates are silently skipped and manual completions are never overwritten.
 *
 * @return `true` when today's completion was newly inserted (triggers wallpaper
 *         refresh), `false` otherwise.  Returns Result.failure on network errors.
 */
class SyncGitHubContributionsUseCase @Inject constructor(
    private val gitHubRepository: GitHubRepository,
    private val habitRepository: HabitRepository,
    private val habitDao: HabitDao
) {
    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    suspend operator fun invoke(habitId: Long, initialSync: Boolean = false): Result<Boolean> {
        val habit = habitRepository.getHabitById(habitId).first()

        if (habit == null) {
            Log.w(TAG, "Habit $habitId not found — skipping GitHub sync")
            return Result.success(false)
        }

        if (habit.githubUsername.isNullOrBlank()) {
            Log.d(TAG, "Habit '${habit.name}' has no GitHub username — skipping")
            return Result.success(false)
        }

        val today = LocalDate.now()

        // For the initial sync fetch only the last 7 days so the habit
        // immediately shows the user's recent activity after connection.
        val fromDate: String
        val toDate: String = minOf(habit.endDate, today).format(isoFormatter)

        if (initialSync) {
            val sevenDaysAgo = maxOf(habit.startDate, today.minusDays(6))
            fromDate = sevenDaysAgo.format(isoFormatter)
            Log.d(TAG, "Initial sync for '${habit.name}' (@${habit.githubUsername}) — last 7 days: $fromDate → $toDate")
        } else {
            fromDate = habit.startDate.format(isoFormatter)
            Log.d(TAG, "Full sync for '${habit.name}' (@${habit.githubUsername}) $fromDate → $toDate")
        }

        val contributionsResult = gitHubRepository.getContributions(
            username = habit.githubUsername,
            fromDate = fromDate,
            toDate = toDate
        )

        if (contributionsResult.isFailure) {
            Log.e(TAG, "Contributions fetch failed for '${habit.name}': ${contributionsResult.exceptionOrNull()?.message}")
            return Result.failure(contributionsResult.exceptionOrNull()!!)
        }

        val contributions = contributionsResult.getOrDefault(emptyList())
        var insertedCount = 0
        var todayInserted = false

        for (completion in contributions) {
            val date = completion.date
            if (date.isBefore(habit.startDate) || date.isAfter(habit.endDate) || date.isAfter(today)) continue

            val epochDay = date.toEpochDay()
            if (habitDao.getCompletionForDate(habitId, epochDay) == null) {
                habitDao.insertCompletion(
                    CompletionEntity(habitId = habitId, date = epochDay, value = completion.value)
                )
                insertedCount++
                if (date == today) todayInserted = true
                Log.v(TAG, "Inserted completion for '${habit.name}' on $date (${completion.value.toInt()} contributions)")
            }
        }

        Log.i(TAG, "Sync complete for '${habit.name}': $insertedCount new completions (todayInserted=$todayInserted)")
        return Result.success(todayInserted)
    }
}
