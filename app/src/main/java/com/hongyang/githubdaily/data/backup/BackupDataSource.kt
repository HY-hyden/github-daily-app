package com.hongyang.githubdaily.data.backup

import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity

data class BackupSettings(
    val themeMode: String,
    val focusKeywords: String,
    val lastSuccessfulSync: Long?,
)

data class BackupPayload(
    val favorites: List<FavoriteEntity>,
    val notes: List<NoteEntity>,
    val settings: BackupSettings,
)

interface BackupDataSource {
    suspend fun load(): BackupPayload

    suspend fun restore(payload: BackupPayload)
}
