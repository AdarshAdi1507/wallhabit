package com.dev.habitwallpaper.data.remote

import com.dev.habitwallpaper.data.remote.dto.GitHubGraphQlResponse
import com.dev.habitwallpaper.data.remote.dto.GitHubUserValidationDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

interface GitHubApiService {

    /**
     * Validates that a GitHub user exists via the public REST API.
     * Returns HTTP 200 with the user object when valid, HTTP 404 when unknown.
     * We use [Response] so the caller can inspect the HTTP code without
     * Retrofit throwing on non-2xx responses.
     */
    @GET("users/{username}")
    suspend fun validateUser(
        @Path("username") username: String
    ): Response<GitHubUserValidationDto>

    /**
     * Executes a GraphQL query against the GitHub API.
     *
     * The [Authorization] header is added by [GitHubAuthInterceptor] at the
     * OkHttp level so the token never appears in plain Retrofit annotations.
     */
    @Headers("Content-Type: application/json")
    @POST("graphql")
    suspend fun fetchContributions(
        @Body query: Map<String, String>
    ): GitHubGraphQlResponse
}
