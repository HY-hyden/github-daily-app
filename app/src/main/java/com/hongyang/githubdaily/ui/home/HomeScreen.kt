package com.hongyang.githubdaily.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.ui.components.ProjectCard

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onProjectClick: (String) -> Unit,
    onSearchClick: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onProjectClick = onProjectClick,
        onProjectLongClick = viewModel::toggleSelected,
        onFavoriteClick = viewModel::toggleFavorite,
        onSearchClick = onSearchClick,
        onRefresh = viewModel::refresh,
        onPeriodChange = viewModel::setPeriod,
        onCategoryChange = viewModel::setCategory,
        onClearSelection = viewModel::clearSelection,
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onProjectClick: (String) -> Unit,
    onProjectLongClick: (String) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onRefresh: () -> Unit,
    onPeriodChange: (HomePeriod) -> Unit,
    onCategoryChange: (HomeCategory) -> Unit,
    onClearSelection: () -> Unit,
) {
    Scaffold(
        topBar = {
            HomeTopBar(
                date = state.date,
                isRefreshing = state.isRefreshing,
                onSearchClick = onSearchClick,
                onRefresh = onRefresh,
            )
        },
        bottomBar = {
            if (state.selectedIds.isNotEmpty()) {
                SelectionBar(
                    selectedCount = state.selectedIds.size,
                    onClear = onClearSelection,
                )
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            PeriodTabs(period = state.period, onPeriodChange = onPeriodChange)
            CategoryChips(category = state.category, onCategoryChange = onCategoryChange)
            HomeBody(
                state = state,
                onProjectClick = onProjectClick,
                onProjectLongClick = onProjectLongClick,
                onFavoriteClick = onFavoriteClick,
                onRefresh = onRefresh,
            )
        }
    }
}

@Composable
private fun HomeBody(
    state: HomeUiState,
    onProjectClick: (String) -> Unit,
    onProjectLongClick: (String) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    when {
        state.isLoading -> LoadingState()
        state.projects.isEmpty() && state.error != null -> ErrorState(message = state.error, onRetry = onRefresh)
        state.projects.isEmpty() -> EmptyState(onRefresh = onRefresh)
        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                if (state.error != null) {
                    ErrorBanner(message = state.error)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = state.projects, key = { it.id }) { item ->
                        ProjectCard(
                            project = item.toDailyProject(),
                            aiOneLiner = item.aiOneLiner,
                            onClick = { onProjectClick(item.id) },
                            onLongClick = { onProjectLongClick(item.id) },
                            onFavoriteClick = { onFavoriteClick(item.fullName) },
                            growth = item.growth,
                            usability = item.usability,
                            difficulty = item.difficulty,
                            selected = item.id in state.selectedIds,
                            isFavorite = item.fullName in state.favoriteFullNames,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    date: String?,
    isRefreshing: Boolean,
    onSearchClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    TopAppBar(
        title = {
            Column {
                Text(text = "GitHub 日报", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = date?.let { "今日快照 · $it" } ?: "暂无快照",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        actions = {
            IconButton(onClick = onSearchClick) {
                Icon(imageVector = Icons.Filled.Search, contentDescription = "搜索")
            }
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = "刷新")
                }
            }
        },
    )
}

@Composable
private fun PeriodTabs(period: HomePeriod, onPeriodChange: (HomePeriod) -> Unit) {
    val entries = HomePeriod.entries
    TabRow(selectedTabIndex = entries.indexOf(period)) {
        entries.forEach { entry ->
            Tab(
                selected = entry == period,
                onClick = { onPeriodChange(entry) },
                text = { Text(text = entry.label) },
            )
        }
    }
}

@Composable
private fun CategoryChips(category: HomeCategory, onCategoryChange: (HomeCategory) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeCategory.entries.forEach { entry ->
            FilterChip(
                selected = entry == category,
                onClick = { onCategoryChange(entry) },
                label = { Text(text = entry.label) },
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = "加载中" },
        )
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = "重试")
        }
    }
}

@Composable
private fun EmptyState(onRefresh: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "暂无数据",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "点击刷新获取今天的 GitHub 日报",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRefresh) {
            Text(text = "刷新")
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SelectionBar(selectedCount: Int, onClear: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已选 $selectedCount 项",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onClear) {
                Text(text = "取消选择")
            }
        }
    }
}

private fun HomeProject.toDailyProject(): DailyProject = DailyProject(
    id = id,
    rank = rank,
    fullName = fullName,
    url = url,
    stars = stars,
    language = language,
    description = description,
    plainSummary = plainSummary,
    aiOneLiner = aiOneLiner,
)
