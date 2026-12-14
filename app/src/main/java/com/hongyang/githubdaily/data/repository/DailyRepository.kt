package com.hongyang.githubdaily.data.repository

import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity
import com.hongyang.githubdaily.data.remote.DailyApi
import com.hongyang.githubdaily.data.remote.parseDailySnapshot
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.domain.model.DailySnapshot
import java.io.IOException
import kotlinx.coroutines.CancellationException

class DailyRepository(
    private val api: DailyApi,
    private val dao: DailyDao,
    private val syncObserver: SyncObserver = NoopSyncObserver,
) {
    suspend fun syncLatest(): SyncResult = try {
        val previousDate = dao.getLatestDate()
        val snapshot = parseDailySnapshot(api.fetchLatest())
        dao.upsertSnapshotAtomic(
            snapshot = snapshot.toEntity(),
            projects = snapshot.items.map { it.toEntity() },
            items = snapshot.items.map { SnapshotItemEntity(snapshot.date, it.id, it.rank, it.stars) },
        )
        syncObserver.onSyncSuccess(previousDate, snapshot.date)
        SyncResult.Success(snapshot)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        SyncResult.Failure(e, retryable = e is IOException)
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
    plainSummary = plainSummary,
    aiOneLiner = aiOneLiner,
    detailText = detailText,
    category = category.trim().ifEmpty { null },
)
