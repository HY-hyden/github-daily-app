package com.hongyang.githubdaily.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.HistoryProject
import com.hongyang.githubdaily.data.local.dao.RankedProject
import com.hongyang.githubdaily.ui.home.resolveHomeCategory
import com.hongyang.githubdaily.ui.selection.SelectionStore
import com.hongyang.githubdaily.ui.selection.toSelectedProject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HistoryItem(
    val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String,
    val aiOneLiner: String,
    val category: String,
    val appearances: Int,
    val latestDate: String,
    val bestRank: Int,
)

data class HistoryUiState(
    val dates: List<String> = emptyList(),
    val query: String = "",
    val selectedDate: String? = null,
    val projects: List<HistoryItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
) {
    val isSearching: Boolean get() = query.isNotBlank()
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    dao: DailyDao,
    private val selectionStore: SelectionStore,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _selectedDate = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val projects = combine(_query, _selectedDate) { query, date ->
        query.trim() to date
    }.flatMapLatest { (query, date) ->
        when {
            query.isNotEmpty() -> dao.observeHistoryProjects(query).map { history ->
                history.map(HistoryProject::toItem)
            }
            date != null -> dao.observeRankedProjectsForDate(date).map { ranked ->
                ranked.map { it.toHistoryItem(date) }
            }
            else -> dao.observeHistoryProjects("").map { history ->
                history.map(HistoryProject::toItem)
            }
        }
    }

    private val selectedIds = selectionStore.selected.map { selected ->
        selected.map { it.id }.toSet()
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        dao.observeSnapshotDates(),
        _query,
        _selectedDate,
        projects,
        selectedIds,
    ) { dates, query, selectedDate, projects, selectedIds ->
        HistoryUiState(
            dates = dates,
            query = query,
            selectedDate = selectedDate,
            projects = projects,
            selectedIds = selectedIds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun setQuery(query: String) {
        _query.value = query
    }

    fun selectDate(date: String) {
        _selectedDate.value = if (_selectedDate.value == date) null else date
    }

    fun toggleSelection(project: HistoryItem) {
        selectionStore.toggle(
            toSelectedProject(
                id = project.id,
                name = project.fullName,
                url = project.url,
                plainSummary = project.plainSummary,
                description = project.description,
                type = project.category,
            ),
        )
    }
}

private fun HistoryProject.toItem(): HistoryItem = HistoryItem(
    id = id,
    fullName = fullName,
    url = url,
    stars = stars,
    language = language,
    description = description,
    plainSummary = plainSummary.orEmpty(),
    aiOneLiner = aiOneLiner.orEmpty(),
    category = resolveCategory(category, fullName, description),
    appearances = appearances,
    latestDate = latestDate,
    bestRank = bestRank,
)

private fun RankedProject.toHistoryItem(date: String): HistoryItem = HistoryItem(
    id = project.id,
    fullName = project.fullName,
    url = project.url,
    stars = project.stars,
    language = project.language,
    description = project.description,
    plainSummary = project.plainSummary.orEmpty(),
    aiOneLiner = project.aiOneLiner.orEmpty(),
    category = resolveCategory(project.category, project.fullName, project.description),
    appearances = 1,
    latestDate = date,
    bestRank = rank,
)

private fun resolveCategory(rawCategory: String?, fullName: String, description: String): String =
    resolveHomeCategory(rawCategory, fullName, description)?.label
        ?: rawCategory?.trim()?.takeIf { it.isNotEmpty() }
        ?: "其他"
