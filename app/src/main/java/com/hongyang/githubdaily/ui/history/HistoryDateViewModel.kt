package com.hongyang.githubdaily.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.RankedProject
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.ui.selection.SelectionStore
import com.hongyang.githubdaily.ui.selection.toSelectedProject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryDateUiState(
    val date: String = "",
    val projects: List<DailyProject> = emptyList(),
    val favoriteFullNames: Set<String> = emptySet(),
    val selectedIds: Set<String> = emptySet(),
)

@HiltViewModel
class HistoryDateViewModel @Inject constructor(
    private val dao: DailyDao,
    private val selectionStore: SelectionStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val date: String = savedStateHandle.get<String>("date").orEmpty()

    private val selectedIds = selectionStore.selected.map { selected ->
        selected.map { it.id }.toSet()
    }

    val uiState: StateFlow<HistoryDateUiState> = combine(
        dao.observeRankedProjectsForDate(date),
        dao.observeFavoriteNames(),
        selectedIds,
    ) { projects, favoriteNames, selectedIds ->
        HistoryDateUiState(
            date = date,
            projects = projects.map(RankedProject::toDailyProject),
            favoriteFullNames = favoriteNames.toSet(),
            selectedIds = selectedIds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryDateUiState(date = date),
    )

    fun toggleFavorite(fullName: String) {
        viewModelScope.launch {
            if (dao.getFavorite(fullName) == null) {
                dao.upsertFavorite(FavoriteEntity(fullName, System.currentTimeMillis()))
            } else {
                dao.deleteFavorite(fullName)
            }
        }
    }

    fun toggleSelection(project: DailyProject) {
        selectionStore.toggle(
            toSelectedProject(
                id = project.id,
                name = project.fullName,
                url = project.url,
                plainSummary = project.plainSummary,
                description = project.description,
                type = project.category.ifBlank { "其他" },
            ),
        )
    }
}

private fun RankedProject.toDailyProject(): DailyProject = DailyProject(
    id = project.id,
    rank = rank,
    fullName = project.fullName,
    url = project.url,
    stars = project.stars,
    language = project.language,
    description = project.description,
    category = project.category.orEmpty(),
    plainSummary = project.plainSummary.orEmpty(),
    aiOneLiner = project.aiOneLiner.orEmpty(),
    detailText = project.detailText.orEmpty(),
)
