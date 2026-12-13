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
}
