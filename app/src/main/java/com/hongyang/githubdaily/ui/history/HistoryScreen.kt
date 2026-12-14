package com.hongyang.githubdaily.ui.history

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
fun HistoryScreen(
    onProjectClick: (String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(
        state = state,
        onQueryChange = viewModel::setQuery,
        onDateClick = viewModel::selectDate,
        onProjectClick = onProjectClick,
        onProjectLongClick = viewModel::toggleSelection,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryContent(
    state: HistoryUiState,
    onQueryChange: (String) -> Unit,
    onDateClick: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onProjectLongClick: (HistoryItem) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("历史热榜") })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                label = { Text("搜索名称、描述或大白话") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true,
            )

            if (state.dates.isNotEmpty() && !state.isSearching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedDate == null,
                        onClick = { state.selectedDate?.let(onDateClick) },
                        label = { Text("全部") },
                    )
                    state.dates.forEach { date ->
                        FilterChip(
                            selected = state.selectedDate == date,
                            onClick = { onDateClick(date) },
                            label = { Text(date) },
                        )
                    }
                }
            }

            when {
                state.projects.isEmpty() -> {
                    Text(
                        text = if (state.isSearching) "没有找到匹配的项目" else "暂无历史快照",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.projects, key = { it.id }) { project ->
                            CollectionProjectCard(
                                title = project.fullName,
                                stars = project.stars,
                                metadata = historyMetadata(project, state.selectedDate, state.isSearching),
                                summary = project.plainSummary.ifBlank { project.description },
                                aiOneLiner = project.aiOneLiner,
                                onClick = { onProjectClick(project.id) },
                                onLongClick = { onProjectLongClick(project) },
                                selected = project.id in state.selectedIds,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun historyMetadata(
    project: HistoryItem,
    selectedDate: String?,
    isSearching: Boolean,
): List<String> = if (!isSearching && selectedDate != null) {
    listOf("#${project.bestRank}", project.category, project.language)
} else {
    listOf(
        "上榜 ${project.appearances} 次",
        "最近 ${project.latestDate}",
        "最高 #${project.bestRank}",
        project.language,
    )
}
