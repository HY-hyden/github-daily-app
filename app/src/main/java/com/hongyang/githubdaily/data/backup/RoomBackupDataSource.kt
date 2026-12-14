package com.hongyang.githubdaily.data.backup

import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.settings.AppSettings
import com.hongyang.githubdaily.data.settings.SettingsRepository
import com.hongyang.githubdaily.data.settings.ThemeMode

class RoomBackupDataSource(
    private val dao: DailyDao,
    private val settingsRepository: SettingsRepository,
) : BackupDataSource {

    override suspend fun load(): BackupPayload {
        val settings = settingsRepository.current()
        return BackupPayload(
            favorites = dao.getAllFavorites(),
            notes = dao.getAllNotes(),
            settings = BackupSettings(
                themeMode = settings.themeMode.name,
                focusKeywords = settings.focusKeywords,
                lastSuccessfulSync = settings.lastSuccessfulSync,
            ),
        )
    }

    override suspend fun restore(payload: BackupPayload) {
        dao.replaceFavorites(payload.favorites)
        dao.replaceNotes(payload.notes)
        settingsRepository.restore(
            AppSettings(
                themeMode = ThemeMode.entries.firstOrNull { it.name == payload.settings.themeMode }
                    ?: ThemeMode.SYSTEM,
                lastSuccessfulSync = payload.settings.lastSuccessfulSync,
                focusKeywords = payload.settings.focusKeywords,
            ),
        )
    }
}
