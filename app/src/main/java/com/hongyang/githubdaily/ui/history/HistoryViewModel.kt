package com.hongyang.githubdaily.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.HistoryDateSummary
import com.hongyang.githubdaily.data.local.dao.HistoryProject
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val dates: List<HistoryDateSummary> = emptyList(),
    val query: String = "",
    val projects: List<HistoryItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val favoriteFullNames: Set<String> = emptySet(),
) {
    val isSearching: Boolean get() = query.isNotBlank()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val dao: DailyDao,
    private val selectionStore: SelectionStore,
) : ViewModel() {

    private val _query = MutableStateFlow("")

    private val projects = _query
        .map(String::trim)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                dao.observeHistoryProjects(query).map { history ->
                    history.map(HistoryProject::toItem)
                }
            }
        }

    private val selectedIds = selectionStore.selected.map { selected ->
        selected.map { it.id }.toSet()
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        dao.observeHistoryDateSummaries(),
        _query,
        projects,
        selectedIds,
        dao.observeFavoriteNames(),
    ) { dates, query, projects, selectedIds, favoriteFullNames ->
        HistoryUiState(
            dates = dates,
            query = query,
            projects = projects,
            selectedIds = selectedIds,
            favoriteFullNames = favoriteFullNames.toSet(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun setQuery(query: String) {
        _query.value = query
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

    fun toggleFavorite(fullName: String) {
        viewModelScope.launch {
            if (dao.getFavorite(fullName) == null) {
                dao.upsertFavorite(FavoriteEntity(fullName, System.currentTimeMillis()))
            } else {
                dao.deleteFavorite(fullName)
            }
        }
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

private fun resolveCategory(rawCategory: String?, fullName: String, description: String): String =
    resolveHomeCategory(rawCategory, fullName, description)?.label
        ?: rawCategory?.trim()?.takeIf { it.isNotEmpty() }
        ?: "其他"
