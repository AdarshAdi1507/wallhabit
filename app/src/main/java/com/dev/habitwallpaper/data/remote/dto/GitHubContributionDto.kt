package com.dev.habitwallpaper.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ── GraphQL response wrapper ────────────────────────────────────────────────

@JsonClass(generateAdapter = true)
data class GitHubGraphQlResponse(
    @Json(name = "data") val data: GitHubData?
)

@JsonClass(generateAdapter = true)
data class GitHubData(
    @Json(name = "user") val user: GitHubUser?
)

@JsonClass(generateAdapter = true)
data class GitHubUser(
    @Json(name = "contributionsCollection") val contributionsCollection: ContributionsCollection
)

@JsonClass(generateAdapter = true)
data class ContributionsCollection(
    @Json(name = "contributionCalendar") val contributionCalendar: ContributionCalendar
)

@JsonClass(generateAdapter = true)
data class ContributionCalendar(
    @Json(name = "weeks") val weeks: List<ContributionWeek>
)

@JsonClass(generateAdapter = true)
data class ContributionWeek(
    @Json(name = "contributionDays") val contributionDays: List<ContributionDay>
)

@JsonClass(generateAdapter = true)
data class ContributionDay(
    @Json(name = "date") val date: String,           // "YYYY-MM-DD"
    @Json(name = "contributionCount") val contributionCount: Int
)

// ── REST user-validation response ────────────────────────────────────────────

/** Minimal fields from GET /users/{username} — only login is needed for validation. */
@JsonClass(generateAdapter = true)
data class GitHubUserValidationDto(
    @Json(name = "login") val login: String
)
