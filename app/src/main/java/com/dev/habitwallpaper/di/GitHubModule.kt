package com.dev.habitwallpaper.di

import com.dev.habitwallpaper.BuildConfig
import com.dev.habitwallpaper.data.remote.GitHubApiService
import com.dev.habitwallpaper.data.repository.GitHubRepositoryImpl
import com.dev.habitwallpaper.domain.repository.GitHubRepository
import com.squareup.moshi.Moshi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

// ── Qualifier to distinguish the GitHub OkHttpClient from the default one ──

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GitHubOkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GitHubRetrofit

// ── Module ─────────────────────────────────────────────────────────────────

@Module
@InstallIn(SingletonComponent::class)
abstract class GitHubModule {

    @Binds
    @Singleton
    abstract fun bindGitHubRepository(impl: GitHubRepositoryImpl): GitHubRepository

    companion object {

        private const val GITHUB_GRAPHQL_BASE_URL = "https://api.github.com/"

        /** OkHttp interceptor that injects the Bearer token into every request. */
        @Provides
        @Singleton
        @GitHubOkHttpClient
        fun provideGitHubOkHttpClient(): OkHttpClient {
            val authInterceptor = Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer ${BuildConfig.GITHUB_TOKEN}")
                    .build()
                chain.proceed(request)
            }
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(authInterceptor)
                .addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
                .build()
        }

        @Provides
        @Singleton
        @GitHubRetrofit
        fun provideGitHubRetrofit(
            @GitHubOkHttpClient okHttpClient: OkHttpClient,
            moshi: Moshi
        ): Retrofit = Retrofit.Builder()
            .baseUrl(GITHUB_GRAPHQL_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        @Provides
        @Singleton
        fun provideGitHubApiService(@GitHubRetrofit retrofit: Retrofit): GitHubApiService =
            retrofit.create(GitHubApiService::class.java)
    }
}

