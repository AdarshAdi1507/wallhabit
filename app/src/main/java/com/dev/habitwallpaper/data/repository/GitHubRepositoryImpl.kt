package com.dev.habitwallpaper.data.repository

import android.util.Log
import com.dev.habitwallpaper.data.remote.GitHubApiService
import com.dev.habitwallpaper.domain.model.HabitCompletion
import com.dev.habitwallpaper.domain.repository.GitHubRepository
import java.time.LocalDate
import javax.inject.Inject

private const val TAG = "GitHubRepository"

class GitHubRepositoryImpl @Inject constructor(
    private val apiService: GitHubApiService
) : GitHubRepository {

    // ── Username validation ───────────────────────────────────────────────

    /**
     * Calls GET /users/{username}.
     * HTTP 200 → valid user   → Result.success(true)
     * HTTP 404 → unknown user → Result.success(false)
     * Other codes / exceptions → Result.failure
     */
    override suspend fun validateUsername(username: String): Result<Boolean> {
        return try {
            Log.d(TAG, "Validating GitHub username: $username")
            val response = apiService.validateUser(username)
            when {
                response.isSuccessful -> {
                    Log.i(TAG, "Username '$username' is valid (HTTP ${response.code()})")
                    Result.success(true)
                }
                response.code() == 404 -> {
                    Log.w(TAG, "Username '$username' not found on GitHub (HTTP 404)")
                    Result.success(false)
                }
                else -> {
                    val msg = "Unexpected HTTP ${response.code()} validating username '$username'"
                    Log.e(TAG, msg)
                    Result.failure(IllegalStateException(msg))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network error validating username '$username': ${e.message}", e)
            Result.failure(e)
        }
    }

    // ── Contribution fetch (persisted) ────────────────────────────────────

    /**
     * Executes a GitHub GraphQL query to retrieve the contribution calendar
     * for [username] between [fromDate] and [toDate].
     *
     * Only days with contributionCount > 0 are returned as [HabitCompletion]
     * objects — the value field carries the actual contribution count so that
     * the consistency grid can reflect contribution intensity.
     */
    override suspend fun getContributions(
        username: String,
        fromDate: String,
        toDate: String
    ): Result<List<HabitCompletion>> = fetchContributions(username, fromDate, toDate)

    // ── Contribution history (display-only, never persisted) ──────────────

    /**
     * Executes a GitHub GraphQL query to retrieve the contribution calendar
     * for [username] between [fromDate] and [toDate].
     *
     * Only days with contributionCount > 0 are returned as [HabitCompletion]
     * objects — the value field carries the actual contribution count so that
     * the consistency grid can reflect contribution intensity.
     */
    override suspend fun getContributionHistory(
        username: String,
        fromDate: String,
        toDate: String
    ): Result<List<HabitCompletion>> = fetchContributions(username, fromDate, toDate)

    // ── Shared GraphQL fetch ──────────────────────────────────────────────

    private suspend fun fetchContributions(
        username: String,
        fromDate: String,
        toDate: String
    ): Result<List<HabitCompletion>> {
        return try {
            Log.d(TAG, "Fetching contributions for '$username' ($fromDate → $toDate)")
            val query = buildGraphQlQuery(username, fromDate, toDate)
            val response = apiService.fetchContributions(mapOf("query" to query))

            val days = response.data
                ?.user
                ?.contributionsCollection
                ?.contributionCalendar
                ?.weeks
                ?.flatMap { it.contributionDays }
                ?: run {
                    val msg = "GitHub GraphQL returned null user data for '$username'. " +
                        "The account may be private or the token lacks the required scope."
                    Log.e(TAG, msg)
                    return Result.failure(IllegalStateException(msg))
                }

            val completions = days
                .filter { it.contributionCount > 0 }
                .mapNotNull { day ->
                    runCatching { LocalDate.parse(day.date) }
                        .onFailure { Log.w(TAG, "Could not parse date '${day.date}', skipping") }
                        .getOrNull()
                        ?.let { date ->
                            HabitCompletion(date = date, value = day.contributionCount.toFloat())
                        }
                }

            Log.i(TAG, "Fetched ${completions.size} active contribution days for '$username'")
            Result.success(completions)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching contributions for '$username': ${e.message}", e)
            Result.failure(e)
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun buildGraphQlQuery(
        username: String,
        fromDate: String,
        toDate: String
    ): String = """
        {
          user(login: "$username") {
            contributionsCollection(from: "${fromDate}T00:00:00Z", to: "${toDate}T23:59:59Z") {
              contributionCalendar {
                weeks {
                  contributionDays {
                    date
                    contributionCount
                  }
                }
              }
            }
          }
        }
    """.trimIndent()
}
