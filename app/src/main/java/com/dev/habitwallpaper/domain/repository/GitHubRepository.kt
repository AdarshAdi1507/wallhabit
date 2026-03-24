package com.dev.habitwallpaper.domain.repository

import com.dev.habitwallpaper.domain.model.HabitCompletion

/**
 * Domain contract for fetching GitHub public contribution data.
 */
interface GitHubRepository {

    /**
     * Checks whether [username] is a valid, existing GitHub account.
     *
     * @return `Result.success(true)` when HTTP 200, `Result.success(false)` when HTTP 404,
     *         `Result.failure(...)` on network / server errors.
     */
    suspend fun validateUsername(username: String): Result<Boolean>

    /**
     * Fetches all contribution days for [username] within the given date range
     * (defaults to the current contribution year if not specified) and returns
     * only the days that had at least one contribution.
     *
     * @param username  The public GitHub username to query.
     * @param fromDate  ISO-8601 date string "YYYY-MM-DD" for the start of the range.
     * @param toDate    ISO-8601 date string "YYYY-MM-DD" for the end of the range.
     * @return A list of [HabitCompletion] objects where [HabitCompletion.value]
     *         represents the contribution count for that day.
     */
    suspend fun getContributions(
        username: String,
        fromDate: String,
        toDate: String
    ): Result<List<HabitCompletion>>

    /**
     * Same as [getContributions] but intended for *display only* — the caller
     * must not write the returned list into Room.  Returns ALL active days
     * across the full contribution range (last year by default).
     */
    suspend fun getContributionHistory(
        username: String,
        fromDate: String,
        toDate: String
    ): Result<List<HabitCompletion>>
}
