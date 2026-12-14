package com.hongyang.githubdaily.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.FavoriteProject
import com.hongyang.githubdaily.ui.home.resolveHomeCategory
import com.hongyang.githubdaily.ui.selection.SelectionStore
import com.hongyang.githubdaily.ui.selection.toSelectedProject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoriteItem(
    val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String,
    val aiOneLiner: String,
    val category: String,
    val tags: List<String>,
    val favoriteAt: Long,
)

data class FavoritesUiState(
    val projects: List<FavoriteItem> = emptyList(),
    val languages: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val selectedLanguage: String? = null,
    val selectedCategory: String? = null,
    val selectedTag: String? = null,
    val selectedIds: Set<String> = emptySet(),
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val dao: DailyDao,
    private val selectionStore: SelectionStore,
) : ViewModel() {

    private val _language = MutableStateFlow<String?>(null)
    private val _category = MutableStateFlow<String?>(null)
    private val _tag = MutableStateFlow<String?>(null)

    private val allProjects = dao.observeFavoriteProjects().map { projects ->
        projects.map(FavoriteProject::toItem)
    }

    private val selectedIds = selectionStore.selected.map { selected ->
        selected.map { it.id }.toSet()
    }

    val uiState: StateFlow<FavoritesUiState> = combine(
        allProjects,
        _language,
        _category,
        _tag,
        selectedIds,
    ) { projects, language, category, tag, selectedIds ->
        val filtered = projects.filter { project ->
            (language == null || project.language == language) &&
                (category == null || project.category == category) &&
                (tag == null || tag in project.tags)
        }
        FavoritesUiState(
            projects = filtered,
            languages = projects.map { it.language }.filter { it.isNotBlank() }.distinct().sorted(),
            categories = projects.map { it.category }.distinct().sorted(),
            tags = projects.flatMap { it.tags }.distinct().sorted(),
            selectedLanguage = language,
            selectedCategory = category,
            selectedTag = tag,
            selectedIds = selectedIds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun selectLanguage(language: String) {
        _language.value = if (_language.value == language) null else language
    }

    fun selectCategory(category: String) {
        _category.value = if (_category.value == category) null else category
    }

    fun selectTag(tag: String) {
        _tag.value = if (_tag.value == tag) null else tag
    }

    fun removeFavorite(fullName: String) {
        viewModelScope.launch { dao.deleteFavorite(fullName) }
    }

    fun toggleSelection(project: FavoriteItem) {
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

private fun FavoriteProject.toItem(): FavoriteItem {
    val category = resolveHomeCategory(
        rawCategory = project.category,
        fullName = project.fullName,
        description = project.description,
    )?.label ?: project.category?.trim()?.takeIf { it.isNotEmpty() } ?: "其他"
    return FavoriteItem(
        id = project.id,
        fullName = project.fullName,
        url = project.url,
        stars = project.stars,
        language = project.language,
        description = project.description,
        plainSummary = project.plainSummary.orEmpty(),
        aiOneLiner = project.aiOneLiner.orEmpty(),
        category = category,
        tags = splitTags(tags),
        favoriteAt = favoriteAt,
    )
}

internal fun splitTags(raw: String): List<String> = raw
    .split(',')
    .map(String::trim)
    .filter(String::isNotEmpty)
    .distinct()
