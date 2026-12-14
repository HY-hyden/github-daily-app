package com.hongyang.githubdaily.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyDaoTest {

    private lateinit var db: GitHubDailyDatabase
    private lateinit var dao: DailyDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GitHubDailyDatabase::class.java).build()
        dao = db.dailyDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertsAndReadsSnapshot() = runTest {
        dao.upsertSnapshot(SnapshotEntity("2026-12-13", "now", "source", "<html></html>", 1L))

        assertEquals("2026-12-13", dao.getSnapshot("2026-12-13")?.date)
        assertEquals(1, dao.observeSnapshots().first().size)
    }

    @Test
    fun upsertSnapshotReplacesExistingSnapshot() = runTest {
        dao.upsertSnapshot(SnapshotEntity("2026-12-13", "now", "source", "<html></html>", 1L))
        dao.upsertSnapshot(SnapshotEntity("2026-12-13", "later", "new-source", "<b>updated</b>", 2L))

        val snapshot = dao.getSnapshot("2026-12-13")
        assertNotNull(snapshot)
        assertEquals("later", snapshot?.generatedAt)
        assertEquals(1, dao.observeSnapshots().first().size)
    }

    @Test
    fun upsertProjectsAndItemsReadsBackByDate() = runTest {
        val projects = listOf(
            ProjectEntity("owner/repo", "owner/repo", "https://github.com/owner/repo", 100L, "Kotlin", "desc"),
            ProjectEntity("owner/two", "owner/two", "https://github.com/owner/two", 50L, "Java", "desc2"),
        )
        val items = listOf(
            SnapshotItemEntity("2026-12-13", "owner/repo", 1),
            SnapshotItemEntity("2026-12-13", "owner/two", 2),
        )

        dao.upsertProjects(projects)
        dao.upsertItems(items)

        assertEquals("owner/repo", dao.getProject("owner/repo")?.fullName)
        assertEquals(listOf("owner/repo", "owner/two"), dao.getItems("2026-12-13").map { it.projectId })
        assertEquals(listOf("owner/repo", "owner/two"), dao.getProjectsForDate("2026-12-13").map { it.id })
    }

    @Test
    fun upsertSnapshotAtomicWritesSnapshotProjectsAndItems() = runTest {
        val snapshot = SnapshotEntity("2026-12-13", "now", "source", "<html></html>", 1L)
        val projects = listOf(
            ProjectEntity("owner/repo", "owner/repo", "https://github.com/owner/repo", 100L, "Kotlin", "desc"),
            ProjectEntity("owner/two", "owner/two", "https://github.com/owner/two", 50L, "Java", "desc2"),
        )
        val items = listOf(
            SnapshotItemEntity("2026-12-13", "owner/repo", 1),
            SnapshotItemEntity("2026-12-13", "owner/two", 2),
        )

        dao.upsertSnapshotAtomic(snapshot, projects, items)

        assertEquals("2026-12-13", dao.getSnapshot("2026-12-13")?.date)
        assertEquals(listOf("owner/repo", "owner/two"), dao.getProjectsForDate("2026-12-13").map { it.id })
        assertEquals(listOf("owner/repo", "owner/two"), dao.getItems("2026-12-13").map { it.projectId })
    }

    @Test
    fun favoriteAndNoteRoundTrip() = runTest {
        val now = System.currentTimeMillis()
        dao.upsertFavorite(FavoriteEntity("owner/repo", now))
        dao.upsertNote(NoteEntity("owner/repo", "my thoughts", "tag1,tag2", now))

        assertEquals(1, dao.countFavorites())
        assertEquals("owner/repo", dao.getFavorite("owner/repo")?.fullName)
        assertEquals("my thoughts", dao.getNote("owner/repo")?.text)
        assertEquals(listOf("owner/repo"), dao.observeFavorites().first().map { it.fullName })
        assertEquals(listOf("owner/repo"), dao.observeNotes().first().map { it.fullName })
    }

    @Test
    fun deleteFavoriteAndNoteRemovesRows() = runTest {
        val now = System.currentTimeMillis()
        dao.upsertFavorite(FavoriteEntity("owner/repo", now))
        dao.upsertNote(NoteEntity("owner/repo", "text", "tag", now))

        dao.deleteFavorite("owner/repo")
        dao.deleteNote("owner/repo")

        assertEquals(0, dao.countFavorites())
        assertNull(dao.getFavorite("owner/repo"))
        assertNull(dao.getNote("owner/repo"))
    }

    @Test
    fun detailQueryReturnsRankAndCompleteAiText() = runTest {
        val project = ProjectEntity(
            id = "owner/repo",
            fullName = "owner/repo",
            url = "https://github.com/owner/repo",
            stars = 7300,
            language = "Kotlin",
            description = "desc",
            plainSummary = "plain",
            aiOneLiner = "one liner",
            detailText = "完整 AI 解读\n限制和风险\n项目较新。",
            category = "效率",
        )
        dao.upsertSnapshot(SnapshotEntity("2026-12-13", "now", "source", "<html/>", 1L))
        dao.upsertProjects(listOf(project))
        dao.upsertItems(listOf(SnapshotItemEntity("2026-12-13", project.id, rank = 4, stars = 7300)))

        val detail = dao.observeRankedProject(project.id).first()

        assertNotNull(detail)
        assertEquals(4, detail?.rank)
        assertEquals("plain", detail?.project?.plainSummary)
        assertEquals("one liner", detail?.project?.aiOneLiner)
        assertEquals("完整 AI 解读\n限制和风险\n项目较新。", detail?.project?.detailText)
    }

    @Test
    fun rankedQueriesUseSnapshotRanksAndPreserveHistoricalStars() = runTest {
        val earlierDate = "2026-12-12"
        val latestDate = "2026-12-13"
        val projects = listOf(
            ProjectEntity("owner/a", "owner/a", "https://github.com/owner/a", 130L, "Kotlin", "a"),
            ProjectEntity("owner/b", "owner/b", "https://github.com/owner/b", 90L, "Java", "b"),
        )

        dao.upsertSnapshot(SnapshotEntity(earlierDate, "earlier", "source", "<html/>", 1L))
        dao.upsertSnapshot(SnapshotEntity(latestDate, "latest", "source", "<html/>", 2L))
        dao.upsertProjects(projects)
        dao.upsertItems(
            listOf(
                SnapshotItemEntity(earlierDate, "owner/a", rank = 2, stars = 70L),
                SnapshotItemEntity(earlierDate, "owner/b", rank = 1, stars = 50L),
                SnapshotItemEntity(latestDate, "owner/a", rank = 1, stars = 130L),
                SnapshotItemEntity(latestDate, "owner/b", rank = 2, stars = 90L),
            )
        )

        val latest = dao.observeLatestRankedProjects().first()
        assertEquals(listOf("owner/a", "owner/b"), latest.map { it.project.id })
        assertEquals(listOf(1, 2), latest.map { it.rank })

        val historicalStars = dao.getStarsForDate(earlierDate)
            .associate { it.id to it.stars }
        assertEquals(70L, historicalStars["owner/a"])
        assertEquals(50L, historicalStars["owner/b"])

        val since = dao.observeRankedProjectsSince(earlierDate).first()
        assertEquals(listOf("owner/a", "owner/b"), since.map { it.project.id })
        assertEquals(listOf(1, 2), since.map { it.rank })
    }
}
