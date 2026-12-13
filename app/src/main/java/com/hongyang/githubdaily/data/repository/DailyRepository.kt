package com.hongyang.githubdaily.data.repository

import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity
import com.hongyang.githubdaily.data.remote.DailyApi
import com.hongyang.githubdaily.data.remote.parseDailySnapshot
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.domain.model.DailySnapshot

typealias SyncResult = Result<DailySnapshot>

class DailyRepository(
    private val api: DailyApi,
    private val dao: DailyDao,
) {
    suspend fun syncLatest(): SyncResult = runCatching {
        val snapshot = parseDailySnapshot(api.fetchLatest())
        dao.upsertSnapshotAtomic(
            snapshot = snapshot.toEntity(),
            projects = snapshot.items.map { it.toEntity() },
            items = snapshot.items.map { SnapshotItemEntity(snapshot.date, it.id, it.rank) },
        )
        snapshot
    }
}

fun DailySnapshot.toEntity(): SnapshotEntity = SnapshotEntity(
    date = date,
    generatedAt = generatedAt,
    sourceNote = sourceNote,
    reportHtml = reportHtml,
    cachedAt = System.currentTimeMillis(),
)

fun DailyProject.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    fullName = fullName,
    url = url,
    stars = stars,
    language = language,
    description = description,
)
