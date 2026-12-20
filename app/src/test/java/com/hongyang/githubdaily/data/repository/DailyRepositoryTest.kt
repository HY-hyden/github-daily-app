package com.hongyang.githubdaily.data.repository

import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.FavoriteProject
import com.hongyang.githubdaily.data.local.dao.HistoryDateSummary
import com.hongyang.githubdaily.data.local.dao.HistoryProject
import com.hongyang.githubdaily.data.local.dao.NoteProject
import com.hongyang.githubdaily.data.local.dao.ProjectStars
import com.hongyang.githubdaily.data.local.dao.RankedProject
import com.hongyang.githubdaily.data.local.dao.SnapshotSource
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity
import com.hongyang.githubdaily.data.remote.DailyApi
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyRepositoryTest {

    @Test
    fun invalidJsonDoesNotOverwriteCache() = runTest {
        val dao = fakeDaoWithExistingSnapshot()
        val repo = DailyRepository(api = FakeApi("bad json"), dao = dao)

        val result = repo.syncLatest()

        assertTrue(result.isFailure)
        assertEquals("2026-12-13", dao.currentDate)
        assertFalse(dao.atomicWriteHappened)
        assertFalse((result as SyncResult.Failure).retryable)
    }

    @Test
    fun validJsonPersistsSnapshotAtomically() = runTest {
        val dao = fakeDaoWithExistingSnapshot()
        val repo = DailyRepository(api = FakeApi(validJson()), dao = dao)

        val result = repo.syncLatest()

        assertTrue(result.isSuccess)
        assertEquals("2026-12-13", dao.lastAtomicSnapshot?.date)
        assertEquals(15, dao.lastAtomicProjects.size)
        assertEquals(15, dao.lastAtomicItems.size)
        assertEquals("owner/repo-1", dao.lastAtomicProjects.first().fullName)
        assertEquals("AI工具", dao.lastAtomicProjects.first().category)
        assertEquals("plain-1", dao.lastAtomicProjects.first().plainSummary)
        assertEquals("ai-1", dao.lastAtomicProjects.first().aiOneLiner)
        assertEquals("detail-1", dao.lastAtomicProjects.first().detailText)
        assertEquals(1L, dao.lastAtomicItems.first().stars)
    }

    @Test
    fun successfulSyncNotifiesObserverWithPreviousAndNewDate() = runTest {
        val dao = fakeDaoWithExistingSnapshot()
        val observer = RecordingSyncObserver()
        val repo = DailyRepository(
            api = FakeApi(validJson()),
            dao = dao,
            syncObserver = observer,
        )

        repo.syncLatest()

        assertEquals("2026-12-13", observer.previousDate)
        assertEquals("2026-12-13", observer.newDate)
    }
    @Test
    fun syncBackfillsMissingHistoryBeforeLatestSnapshot() = runTest {
        val dao = fakeDao()
        val historyDates = listOf("2026-11-15", "2026-11-16")
        val api = FakeApi(
            payload = validJson(date = "2026-12-14"),
            historyIndex = historyDates,
            historyPayloads = historyDates.associateWith { date -> validJson(date = date) },
        )

        val result = DailyRepository(api = api, dao = dao).syncLatest()

        assertTrue(result.isSuccess)
        assertEquals(
            listOf("2026-11-15", "2026-11-16", "2026-12-14"),
            dao.writtenDates,
        )
        assertEquals("2026-12-14", dao.lastAtomicSnapshot?.date)
    }
    @Test
    fun refreshesOnlyOldHistoryDatesThatNeedExpandedSnapshots() = runTest {
        val dao = fakeDao().apply {
            currentDate = "2026-12-14"
            writtenDates += listOf("2026-12-14", "2026-12-13", "2026-11-19")
            lastAtomicSnapshot = SnapshotEntity("2026-12-14", "time", "AI 文案已补全", "", 0L)
            lastAtomicItems = (1..30).map { SnapshotItemEntity("2026-12-14", "p-$it", it) }
        }
        val api = FakeApi(
            payload = validJson(date = "2026-12-14", itemCount = 30),
            historyIndex = listOf("2026-12-13", "2026-11-19"),
            historyPayloads = mapOf("2026-12-13" to validJson(date = "2026-12-13", itemCount = 50)),
        )

        val result = DailyRepository(api, dao).syncLatest()

        assertTrue(result.isSuccess)
        assertEquals(listOf("2026-12-13"), api.requestedHistoryDates)
    }

    @Test
    fun invalidSchemaDoesNotOverwriteCache() = runTest {
        val dao = fakeDaoWithExistingSnapshot()
        val repo = DailyRepository(api = FakeApi(validJson(schemaVersion = 2)), dao = dao)

        assertTrue(repo.syncLatest().isFailure)
        assertEquals("2026-12-13", dao.currentDate)
        assertFalse(dao.atomicWriteHappened)
    }

    @Test
    fun networkFailureIsRetryable() = runTest {
        val dao = fakeDaoWithExistingSnapshot()
        val repo = DailyRepository(api = FakeApi(failure = IOException("network down")), dao = dao)

        val result = repo.syncLatest()

        assertTrue(result.isFailure)
        assertTrue((result as SyncResult.Failure).retryable)
        assertFalse(dao.atomicWriteHappened)
    }

    @Test
    fun cancellationIsRethrownNotSwallowed() = runTest {
        val repo = DailyRepository(api = FakeApi(failure = CancellationException("cancelled")), dao = fakeDao())

        val error: Throwable? = try {
            repo.syncLatest()
            null
        } catch (e: CancellationException) {
            e
        }

        assertNotNull(error)
        assertEquals("cancelled", error?.message)
    }

    private class FakeApi(
        private val payload: String? = null,
        private val failure: Throwable? = null,
        private val historyIndex: List<String> = emptyList(),
        private val historyPayloads: Map<String, String> = emptyMap(),
    ) : DailyApi(OkHttpClient()) {
        val requestedHistoryDates = mutableListOf<String>()

        override suspend fun fetchLatest(): String {
            failure?.let { throw it }
            return payload ?: throw IllegalStateException("FakeApi has no payload")
        }

        override suspend fun fetchHistoryIndex(): List<String> = historyIndex

        override suspend fun fetchHistory(date: String): String {
            requestedHistoryDates += date
            return historyPayloads[date] ?: throw IOException("Missing fake history for $date")
        }
    }

    private class RecordingSyncObserver : SyncObserver {
        var previousDate: String? = null
        var newDate: String? = null

        override suspend fun onSyncSuccess(previousDate: String?, newDate: String) {
            this.previousDate = previousDate
            this.newDate = newDate
        }
    }

    private class FakeDailyDao : DailyDao {
        var currentDate: String? = null
        val writtenDates = mutableListOf<String>()
        var atomicWriteHappened = false
        var lastAtomicSnapshot: SnapshotEntity? = null
        var lastAtomicProjects: List<ProjectEntity> = emptyList()
        var lastAtomicItems: List<SnapshotItemEntity> = emptyList()

        override suspend fun upsertSnapshot(snapshot: SnapshotEntity) {
            currentDate = snapshot.date
            writtenDates += snapshot.date
        }

        override suspend fun upsertProjects(projects: List<ProjectEntity>) = Unit

        override suspend fun upsertItems(items: List<SnapshotItemEntity>) = Unit

        override suspend fun upsertSnapshotAtomic(
            snapshot: SnapshotEntity,
            projects: List<ProjectEntity>,
            items: List<SnapshotItemEntity>,
        ) {
            atomicWriteHappened = true
            lastAtomicSnapshot = snapshot
            lastAtomicProjects = projects
            lastAtomicItems = items
            currentDate = snapshot.date
            writtenDates += snapshot.date
        }

        override suspend fun getSnapshot(date: String): SnapshotEntity? = null
        override fun observeSnapshots(): Flow<List<SnapshotEntity>> = flowOf(emptyList())
        override suspend fun getLatestDate(): String? = currentDate
        override fun observeSnapshotDates(): Flow<List<String>> = flowOf(emptyList())
        override suspend fun getSnapshotDates(): List<String> = writtenDates.toList()

        override suspend fun getSnapshotSources(): List<SnapshotSource> =
            writtenDates.map {
                SnapshotSource(
                    date = it,
                    sourceNote = lastAtomicSnapshot?.sourceNote.orEmpty(),
                    itemCount = lastAtomicItems.size,
                )
            }
        override fun observeLatestRankedProjects(): Flow<List<RankedProject>> = flowOf(emptyList())
        override fun observeRankedProject(id: String): Flow<RankedProject?> = flowOf(null)
        override fun observeRankedProjectsSince(since: String): Flow<List<RankedProject>> = flowOf(emptyList())

        override fun observeHistoryDateSummaries(): Flow<List<HistoryDateSummary>> =
            flowOf(emptyList())
        override fun observeRankedProjectsForDate(date: String): Flow<List<RankedProject>> =
            flowOf(emptyList())

        override fun observeHistoryProjects(query: String): Flow<List<HistoryProject>> =
            flowOf(emptyList())

        override fun observeFavoriteProjects(): Flow<List<FavoriteProject>> =
            flowOf(emptyList())

        override fun observeFavoriteNames(): Flow<List<String>> = flowOf(emptyList())

        override fun observeNoteProjects(): Flow<List<NoteProject>> =
            flowOf(emptyList())

        override suspend fun getProjectByFullName(fullName: String): ProjectEntity? = null

        override fun observeNote(fullName: String): Flow<NoteEntity?> = flowOf(null)
        override suspend fun getStarsForDate(date: String): List<ProjectStars> = emptyList()
        override suspend fun getProject(id: String): ProjectEntity? = null
        override suspend fun getItems(date: String): List<SnapshotItemEntity> = emptyList()
        override suspend fun getProjectsForDate(date: String): List<ProjectEntity> = emptyList()
        override suspend fun upsertFavorite(favorite: FavoriteEntity) = Unit
        override suspend fun getFavorite(fullName: String): FavoriteEntity? = null
        override fun observeFavorites(): Flow<List<FavoriteEntity>> = flowOf(emptyList())
        override suspend fun getAllFavorites(): List<FavoriteEntity> = emptyList()

        override suspend fun deleteAllFavorites() = Unit

        override suspend fun insertFavorites(favorites: List<FavoriteEntity>) = Unit
        override suspend fun countFavorites(): Int = 0
        override suspend fun deleteFavorite(fullName: String) = Unit
        override suspend fun upsertNote(note: NoteEntity) = Unit
        override suspend fun getNote(fullName: String): NoteEntity? = null
        override fun observeNotes(): Flow<List<NoteEntity>> = flowOf(emptyList())
        override suspend fun getAllNotes(): List<NoteEntity> = emptyList()

        override suspend fun countNotes(): Int = 0

        override suspend fun deleteAllNotes() = Unit

        override suspend fun insertNotes(notes: List<NoteEntity>) = Unit
        override suspend fun deleteNote(fullName: String) = Unit
    }

    private fun fakeDaoWithExistingSnapshot(): FakeDailyDao =
        FakeDailyDao().apply { currentDate = "2026-12-13" }

    private fun fakeDao(): FakeDailyDao = FakeDailyDao()

    private fun validJson(
        schemaVersion: Int = 1,
        date: String = "2026-12-13",
        itemCount: Int = 15,
    ): String {
        val items = (1..itemCount).joinToString(",") { i ->
            """
            {"id":"owner/repo-$i","rank":$i,"full_name":"owner/repo-$i","url":"https://github.com/owner/repo-$i","stars":$i,"language":"Rust","description":"desc","category":"AI工具","plain_summary":"plain-$i","ai_one_liner":"ai-$i","detail_text":"detail-$i"}
            """.trimIndent()
        }
        return """
        {
          "schema_version": $schemaVersion,
          "date": "$date",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [$items]
        }
        """.trimIndent()
    }
}
