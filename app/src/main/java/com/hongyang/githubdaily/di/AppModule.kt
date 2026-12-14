package com.hongyang.githubdaily.di

import android.content.Context
import androidx.room.Room
import com.hongyang.githubdaily.data.local.GitHubDailyDatabase
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.remote.DailyApi
import com.hongyang.githubdaily.data.repository.DailyRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideDailyApi(client: OkHttpClient): DailyApi = DailyApi(client)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GitHubDailyDatabase =
        Room.databaseBuilder(context, GitHubDailyDatabase::class.java, "github_daily.db")
            .addMigrations(GitHubDailyDatabase.MIGRATION_1_2, GitHubDailyDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun provideDailyDao(db: GitHubDailyDatabase): DailyDao = db.dailyDao()

    @Provides
    @Singleton
    fun provideDailyRepository(api: DailyApi, dao: DailyDao): DailyRepository =
        DailyRepository(api, dao)
}
