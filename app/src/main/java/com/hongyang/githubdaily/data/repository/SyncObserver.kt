package com.hongyang.githubdaily.data.repository

import com.hongyang.githubdaily.data.settings.SettingsRepository
import com.hongyang.githubdaily.worker.NotificationHelper
import javax.inject.Inject

interface SyncObserver {
    suspend fun onSyncSuccess(previousDate: String?, newDate: String)
}

class DefaultSyncObserver @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val notificationHelper: NotificationHelper,
) : SyncObserver {
    override suspend fun onSyncSuccess(previousDate: String?, newDate: String) {
        settingsRepository.markSyncSuccess()
        if (newDate != previousDate) {
            notificationHelper.showNewSnapshot(newDate)
        }
    }
}

object NoopSyncObserver : SyncObserver {
    override suspend fun onSyncSuccess(previousDate: String?, newDate: String) = Unit
}
