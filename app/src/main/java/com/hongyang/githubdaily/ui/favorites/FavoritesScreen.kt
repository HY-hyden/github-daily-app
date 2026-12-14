package com.hongyang.githubdaily.ui.favorites

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hongyang.githubdaily.ui.components.CollectionProjectCard

@Composable
fun FavoritesScreen(
    onProjectClick: (String) -> Unit,
    onOpenNotes: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FavoritesContent(
        state = state,
        onProjectClick = onProjectClick,
        onOpenNotes = onOpenNotes,
        onLanguageClick = viewModel::selectLanguage,
        onCategoryClick = viewModel::selectCategory,
        onTagClick = viewModel::selectTag,
        onRemoveFavorite = viewModel::removeFavorite,
        onProjectLongClick = viewModel::toggleSelection,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FavoritesContent(
    state: FavoritesUiState,
    onProjectClick: (String) -> Unit,
    onOpenNotes: () -> Unit,
    onLanguageClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onProjectLongClick: (FavoriteItem) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的收藏") },
                actions = {
                    TextButton(onClick = onOpenNotes) {
                        Text("笔记")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "filters") {
                FavoriteFilters(
                    state = state,
                    onLanguageClick = onLanguageClick,
                    onCategoryClick = onCategoryClick,
                    onTagClick = onTagClick,
                )
            }

            if (state.projects.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (state.languages.isEmpty() && state.categories.isEmpty()) {
                            "还没有收藏。可在热榜或详情页点收藏。"
                        } else {
                            "没有符合当前筛选条件的收藏。"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                items(state.projects, key = { it.id }) { project ->
                    CollectionProjectCard(
                        title = project.fullName,
                        stars = project.stars,
                        metadata = buildList {
                            add(project.category)
                            add(project.language)
                            if (project.tags.isNotEmpty()) add(project.tags.joinToString(" / "))
                        },
                        summary = project.plainSummary.ifBlank { project.description },
                        aiOneLiner = project.aiOneLiner,
                        onClick = { onProjectClick(project.id) },
                        actionLabel = "取消收藏",
                        onActionClick = { onRemoveFavorite(project.fullName) },
                        onLongClick = { onProjectLongClick(project) },
                        selected = project.id in state.selectedIds,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteFilters(
    state: FavoritesUiState,
    onLanguageClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onTagClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.languages.isNotEmpty()) {
            FilterRow(
                title = "语言",
                values = state.languages,
                selected = state.selectedLanguage,
                onClick = onLanguageClick,
            )
        }
        if (state.categories.isNotEmpty()) {
            FilterRow(
                title = "类型",
                values = state.categories,
                selected = state.selectedCategory,
                onClick = onCategoryClick,
            )
        }
        if (state.tags.isNotEmpty()) {
            FilterRow(
                title = "标签",
                values = state.tags,
                selected = state.selectedTag,
                onClick = onTagClick,
            )
        }
    }
}

@Composable
private fun FilterRow(
    title: String,
    values: List<String>,
    selected: String?,
    onClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 14.dp),
        )
        values.forEach { value ->
            FilterChip(
                selected = selected == value,
                onClick = { onClick(value) },
                label = { Text(value) },
            )
        }
    }
}
