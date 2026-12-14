package com.hongyang.githubdaily.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.RankedProject
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailProject(
    val id: String,
    val rank: Int,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String,
    val aiOneLiner: String,
    val detailText: String,
    val category: String,
)

data class DetailUiState(
    val projectId: String,
    val isLoading: Boolean = false,
    val project: DetailProject? = null,
    val isFavorite: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val dao: DailyDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val projectId: String = savedStateHandle.get<String>("projectId").orEmpty()

    val uiState: StateFlow<DetailUiState> = combine(
        dao.observeRankedProject(projectId),
        dao.observeFavoriteNames(),
    ) { rankedProject, favoriteNames ->
        if (rankedProject == null) {
            DetailUiState(
                projectId = projectId,
                error = "没有找到这个项目，可能尚未同步到本机。",
            )
        } else {
            val project = rankedProject.toDetailProject()
            DetailUiState(
                projectId = projectId,
                project = project,
                isFavorite = project.fullName in favoriteNames,
            )
        }
    }
        .catch {
            emit(
                DetailUiState(
                    projectId = projectId,
                    error = "详情加载失败，请返回后重试。",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetailUiState(
                projectId = projectId,
                isLoading = projectId.isNotBlank(),
                error = if (projectId.isBlank()) "项目 ID 无效。" else null,
            ),
        )

    fun toggleFavorite() {
        val project = uiState.value.project ?: return
        viewModelScope.launch {
            if (dao.getFavorite(project.fullName) == null) {
                dao.upsertFavorite(FavoriteEntity(project.fullName, System.currentTimeMillis()))
            } else {
                dao.deleteFavorite(project.fullName)
            }
        }
    }
}

private fun RankedProject.toDetailProject(): DetailProject = DetailProject(
    id = project.id,
    rank = rank,
    fullName = project.fullName,
    url = project.url,
    stars = project.stars,
    language = project.language,
    description = project.description,
    plainSummary = project.plainSummary.orEmpty(),
    aiOneLiner = project.aiOneLiner.orEmpty(),
    detailText = project.detailText.orEmpty(),
    category = project.category.orEmpty(),
)
