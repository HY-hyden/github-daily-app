package com.hongyang.githubdaily.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.RankedProject
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.repository.DailyRepository
import com.hongyang.githubdaily.data.repository.SyncResult
import com.hongyang.githubdaily.ui.components.DEFAULT_DIFFICULTY
import com.hongyang.githubdaily.ui.components.DEFAULT_USABILITY
import com.hongyang.githubdaily.ui.selection.SelectionStore
import com.hongyang.githubdaily.ui.selection.toSelectedProject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomePeriod(val label: String) {
    TODAY("今日"),
    NEW("新增"),
    WEEK("本周"),
    MONTH("本月"),
}

private const val DAILY_RANK_COUNT = 30
private const val WEEKLY_LIMIT = 50
private const val MONTHLY_LIMIT = 100

data class HomeProject(
    val id: String,
    val rank: Int,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String,
    val aiOneLiner: String,
    val growth: Long?,
    val usability: String,
    val difficulty: String,
    val isNew: Boolean = false,
    val category: HomeCategory? = null,
)

data class HomeUiState(
    val date: String? = null,
    val projects: List<HomeProject> = emptyList(),
    val period: HomePeriod = HomePeriod.TODAY,
    val category: HomeCategory = HomeCategory.ALL,
    val selectedIds: Set<String> = emptySet(),
    val favoriteFullNames: Set<String> = emptySet(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
) {
    /** Only show a blocking spinner while a refresh is running and nothing is cached. */
    val isLoading: Boolean get() = isRefreshing && projects.isEmpty() && date == null

    /** Nothing cached, no refresh in flight, and no error to display. */
    val isEmpty: Boolean get() = !isLoading && error == null && projects.isEmpty()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val dao: DailyDao,
    private val repository: DailyRepository,
    private val selectionStore: SelectionStore,
) : ViewModel() {

    private val _period = MutableStateFlow(HomePeriod.TODAY)
    val period: StateFlow<HomePeriod> = _period.asStateFlow()

    private val _category = MutableStateFlow(HomeCategory.ALL)
    val category: StateFlow<HomeCategory> = _category.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            if (dao.getLatestDate() == null) {
                refresh()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rankedProjects: Flow<List<RankedProject>> =
        combine(dao.observeSnapshotDates(), _period) { dates, period ->
            val latest = dates.firstOrNull()
            when (period) {
                HomePeriod.TODAY, HomePeriod.NEW -> PeriodQuery.Today
                HomePeriod.WEEK -> latest
                    ?.let { safeParseDate(it)?.minusDays(6)?.toString() }
                    ?.let { PeriodQuery.Since(it) }
                    ?: PeriodQuery.Today
                HomePeriod.MONTH -> latest
                    ?.let { safeParseDate(it)?.minusDays(29)?.toString() }
                    ?.let { PeriodQuery.Since(it) }
                    ?: PeriodQuery.Today
            }
        }.flatMapLatest { query ->
            when (query) {
                PeriodQuery.Today -> dao.observeLatestRankedProjects()
                is PeriodQuery.Since -> dao.observeRankedProjectsSince(query.since)
            }
        }

    private data class HomeCore(
        val date: String?,
        val projects: List<HomeProject>,
        val period: HomePeriod,
        val category: HomeCategory,
        val error: String?,
    )

    private val coreState: Flow<HomeCore> = combine(
        _period,
        _category,
        dao.observeSnapshotDates(),
        rankedProjects,
        _error,
    ) { period, category, dates, projects, error ->
        val latestDate = dates.firstOrNull()
        val compareDate = growthCompareDate(period, dates)
        val starsBefore = compareDate
            ?.let { dao.getStarsForDate(it) }
            .orEmpty()
            .associate { it.id to it.stars }
        val yesterdayIds = if (period == HomePeriod.TODAY || period == HomePeriod.NEW) {
            compareDate
                ?.let { dao.getItems(it) }
                .orEmpty()
                .filter { it.rank <= DAILY_RANK_COUNT }
                .map { it.projectId }
                .toSet()
        } else {
            emptySet()
        }
        val limitedProjects = when (period) {
            HomePeriod.WEEK -> projects.take(WEEKLY_LIMIT)
            HomePeriod.MONTH -> projects.take(MONTHLY_LIMIT)
            HomePeriod.TODAY, HomePeriod.NEW -> projects
        }
        val mappedProjects = limitedProjects.mapIndexed { index, ranked ->
            val before = starsBefore[ranked.project.id]
            val isNew = (period == HomePeriod.TODAY || period == HomePeriod.NEW) &&
                compareDate != null &&
                ranked.project.id !in yesterdayIds
            HomeProject(
                id = ranked.project.id,
                rank = if (period == HomePeriod.TODAY) ranked.rank else index + 1,
                fullName = ranked.project.fullName,
                url = ranked.project.url,
                stars = ranked.project.stars,
                language = ranked.project.language,
                description = ranked.project.description,
                plainSummary = ranked.project.plainSummary.orEmpty(),
                aiOneLiner = ranked.project.aiOneLiner.orEmpty(),
                growth = before?.let { ranked.project.stars - it },
                usability = DEFAULT_USABILITY,
                difficulty = DEFAULT_DIFFICULTY,
                isNew = isNew,
                category = resolveHomeCategory(
                    rawCategory = ranked.project.category,
                    fullName = ranked.project.fullName,
                    description = ranked.project.description,
                ),
            )
        }.filter { category.matchesProject(it.category) }
        val homeProjects = if (period == HomePeriod.NEW) {
            mappedProjects
                .filter { it.isNew }
                .mapIndexed { index, project -> project.copy(rank = index + 1) }
        } else {
            mappedProjects
        }

        HomeCore(
            date = latestDate,
            projects = homeProjects,
            period = period,
            category = category,
            error = error,
        )
    }

    private val selectedIds = selectionStore.selected.map { selected ->
        selected.map { it.id }.toSet()
    }

    val uiState: StateFlow<HomeUiState> = combine(
        coreState,
        _isRefreshing,
        selectedIds,
        dao.observeFavoriteNames(),
    ) { core, isRefreshing, selectedIds, favoriteFullNames ->
        HomeUiState(
            date = core.date,
            projects = core.projects,
            period = core.period,
            category = core.category,
            selectedIds = selectedIds,
            favoriteFullNames = favoriteFullNames.toSet(),
            isRefreshing = isRefreshing,
            error = core.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun setPeriod(period: HomePeriod) {
        _period.value = period
    }

    fun setCategory(category: HomeCategory) {
        _category.value = category
    }

    fun toggleSelected(project: HomeProject) {
        selectionStore.toggle(
            toSelectedProject(
                id = project.id,
                name = project.fullName,
                url = project.url,
                plainSummary = project.plainSummary,
                description = project.description,
                type = project.category?.label ?: "其他",
            ),
        )
    }


    fun toggleFavorite(fullName: String) {
        viewModelScope.launch {
            if (dao.getFavorite(fullName) == null) {
                dao.upsertFavorite(FavoriteEntity(fullName, System.currentTimeMillis()))
            } else {
                dao.deleteFavorite(fullName)
            }
        }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _error.value = null
            when (val result = repository.syncLatest()) {
                is SyncResult.Success -> Unit
                is SyncResult.Failure -> {
                    _error.value = if (result.retryable) {
                        "同步失败：请检查网络后重试"
                    } else {
                        "数据异常：已保留本地缓存"
                    }
                }
            }
            _isRefreshing.value = false
        }
    }

    private fun growthCompareDate(period: HomePeriod, dates: List<String>): String? {
        val latest = dates.firstOrNull() ?: return null
        return when (period) {
            HomePeriod.TODAY, HomePeriod.NEW -> {
                val yesterday = safeParseDate(latest)?.minusDays(1)?.toString()
                dates.firstOrNull { it == yesterday }
            }
            HomePeriod.WEEK -> boundaryOrNull(latest, 6, dates)
            HomePeriod.MONTH -> boundaryOrNull(latest, 29, dates)
        }
    }

    private fun boundaryOrNull(latest: String, days: Long, dates: List<String>): String? {
        val target = safeParseDate(latest)?.minusDays(days)?.toString() ?: return null
        return dates.firstOrNull { it <= target }
    }

    private fun safeParseDate(value: String): LocalDate? = try {
        LocalDate.parse(value)
    } catch (_: Exception) {
        null
    }

    private sealed class PeriodQuery {
        object Today : PeriodQuery()
        data class Since(val since: String) : PeriodQuery()
    }
}
