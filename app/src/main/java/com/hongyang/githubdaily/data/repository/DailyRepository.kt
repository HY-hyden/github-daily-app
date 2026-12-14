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
    internal val api: DailyApi,
    internal val dao: DailyDao,
    private val syncObserver: SyncObserver = NoopSyncObserver,
) {
    suspend fun syncLatest(): SyncResult = try {
        val previousDate = dao.getLatestDate()
        val latestSnapshot = parseDailySnapshot(api.fetchLatest())

        // Backfill older dates first so the latest snapshot remains the newest project state.
        syncHistory(
            knownDates = dao.getSnapshotDates().toSet(),
            latestDate = latestSnapshot.date,
        )
        persistSnapshot(latestSnapshot)

        syncObserver.onSyncSuccess(previousDate, latestSnapshot.date)
        SyncResult.Success(latestSnapshot)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        SyncResult.Failure(e, retryable = e is IOException)
    }
}

private suspend fun DailyRepository.syncHistory(
    knownDates: Set<String>,
    latestDate: String,
) {
    val historyDates = try {
        api.fetchHistoryIndex()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return
    }

    val missingDates = historyDates
        .asSequence()
        .filter { it != latestDate && it !in knownDates }
        .sorted()
        .take(MAX_HISTORY_BACKFILL_DAYS)
        .toList()

    for (date in missingDates) {
        try {
            val snapshot = parseDailySnapshot(api.fetchHistory(date))
            if (snapshot.date == date) {
                persistSnapshot(snapshot)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A missing history file should not make the latest daily sync fail.
        }
    }
}

private suspend fun DailyRepository.persistSnapshot(snapshot: DailySnapshot) {
    dao.upsertSnapshotAtomic(
        snapshot = snapshot.toEntity(),
        projects = snapshot.items.map { it.toEntity() },
        items = snapshot.items.map { SnapshotItemEntity(snapshot.date, it.id, it.rank, it.stars) },
    )
}

private const val MAX_HISTORY_BACKFILL_DAYS = 30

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