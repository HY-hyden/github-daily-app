package com.hongyang.githubdaily.ui.home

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
import com.hongyang.githubdaily.ui.selection.SelectionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun selectingCategoryFiltersDisplayedProjects() = runTest(mainDispatcherRule.dispatcher) {
        val dao = FakeDailyDao().apply {
            dates = flowOf(listOf("2026-12-13"))
            rankedProjects = flowOf(
                listOf(
                    RankedProject(
                        project = ProjectEntity(
                            id = "owner/ai",
                            fullName = "owner/ai",
                            url = "https://github.com/owner/ai",
                            stars = 100,
                            language = "Python",
                            description = "AI assistant",
                            category = "AI工具",
                        ),
                        rank = 1,
                    ),
                    RankedProject(
                        project = ProjectEntity(
                            id = "owner/dev",
                            fullName = "owner/dev",
                            url = "https://github.com/owner/dev",
                            stars = 90,
                            language = "Kotlin",
                            description = "Developer tooling",
                            category = "开发工具",
                        ),
                        rank = 2,
                    ),
                ),
            )
        }
        val viewModel = HomeViewModel(dao, dailyRepositoryForTest(dao), SelectionStore())
        val collectionJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(listOf("owner/ai", "owner/dev"), viewModel.uiState.value.projects.map { it.id })

        viewModel.setCategory(HomeCategory.AI)
        advanceUntilIdle()
        assertEquals(listOf("owner/ai"), viewModel.uiState.value.projects.map { it.id })

        viewModel.setCategory(HomeCategory.DEV)
        advanceUntilIdle()
        assertEquals(listOf("owner/dev"), viewModel.uiState.value.projects.map { it.id })

        collectionJob.cancel()
        advanceUntilIdle()
    }

    private fun dailyRepositoryForTest(dao: DailyDao) = com.hongyang.githubdaily.data.repository.DailyRepository(
        api = DailyApi(OkHttpClient()),
        dao = dao,
    )

    class MainDispatcherRule(
        val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
    ) : TestWatcher() {
        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }

    private class FakeDailyDao : DailyDao {
        var dates: Flow<List<String>> = flowOf(emptyList())
        var rankedProjects: Flow<List<RankedProject>> = flowOf(emptyList())

        override suspend fun upsertSnapshot(snapshot: SnapshotEntity) = Unit
        override suspend fun upsertProjects(projects: List<ProjectEntity>) = Unit
        override suspend fun upsertItems(items: List<SnapshotItemEntity>) = Unit
        override suspend fun getSnapshot(date: String): SnapshotEntity? = null
        override fun observeSnapshots(): Flow<List<SnapshotEntity>> = flowOf(emptyList())
        override suspend fun getLatestDate(): String? = datesValue()
        override fun observeSnapshotDates(): Flow<List<String>> = dates
        override suspend fun getSnapshotDates(): List<String> = emptyList()

        override suspend fun getSnapshotSources(): List<SnapshotSource> = emptyList()
        override fun observeLatestRankedProjects(): Flow<List<RankedProject>> = rankedProjects
        override fun observeRankedProject(id: String): Flow<RankedProject?> = flowOf(null)
        override fun observeRankedProjectsSince(since: String): Flow<List<RankedProject>> = rankedProjects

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

        private suspend fun datesValue(): String? = "2026-12-13"
    }
}
