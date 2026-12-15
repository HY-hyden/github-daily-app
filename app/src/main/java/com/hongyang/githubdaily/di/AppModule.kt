package com.hongyang.githubdaily.di

import android.content.Context
import com.hongyang.githubdaily.data.backup.BackupDataSource
import com.hongyang.githubdaily.data.backup.RoomBackupDataSource
import androidx.room.Room
import com.hongyang.githubdaily.data.local.GitHubDailyDatabase
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.remote.DAILY_LATEST_URLS
import com.hongyang.githubdaily.data.remote.DAILY_REPORT_URLS
import com.hongyang.githubdaily.data.remote.DailyApi
import com.hongyang.githubdaily.data.repository.DailyRepository
import com.hongyang.githubdaily.data.repository.DefaultSyncObserver
import com.hongyang.githubdaily.data.repository.SyncObserver
import com.hongyang.githubdaily.data.settings.SettingsRepository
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
    fun provideDailyApi(client: OkHttpClient): DailyApi =
        DailyApi(client, DAILY_REPORT_URLS, DAILY_LATEST_URLS)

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
    fun provideSyncObserver(observer: DefaultSyncObserver): SyncObserver = observer

    @Provides
    @Singleton
    fun provideDailyRepository(
        api: DailyApi,
        dao: DailyDao,
        syncObserver: SyncObserver,
    ): DailyRepository = DailyRepository(api, dao, syncObserver)

    @Provides
    @Singleton
    fun provideBackupDataSource(
        dao: DailyDao,
        settingsRepository: SettingsRepository,
    ): BackupDataSource = RoomBackupDataSource(dao, settingsRepository)
}
