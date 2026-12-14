package com.hongyang.githubdaily.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hongyang.githubdaily.data.local.dao.HistoryDateSummary
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.ui.components.ProjectCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    onProjectClick: (String) -> Unit,
    onOpenDate: (String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(
        state = state,
        onQueryChange = viewModel::setQuery,
        onOpenDate = onOpenDate,
        onProjectClick = onProjectClick,
        onProjectLongClick = viewModel::toggleSelection,
        onFavoriteClick = viewModel::toggleFavorite,
    )
}

@Composable
internal fun HistoryContent(
    state: HistoryUiState,
    onQueryChange: (String) -> Unit,
    onOpenDate: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onProjectLongClick: (HistoryItem) -> Unit,
    onFavoriteClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HistoryMasthead()

        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            label = { Text("搜索整个历史项目库") },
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

        if (state.isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${state.projects.size} 个匹配项目",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(modifier = Modifier.weight(1f))
                TextButton(onClick = { onQueryChange("") }) {
                    Text("清除搜索")
                }
            }

            if (state.projects.isEmpty()) {
                EmptyHistoryMessage("没有找到匹配的历史项目。")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.projects, key = { it.id }) { project ->
                        Column {
                            Text(
                                text = "上榜 ${project.appearances} 次 · 最近 ${project.latestDate} · 最高第 ${project.bestRank} 名",
                                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            ProjectCard(
                                project = project.toDailyProject(),
                                onClick = { onProjectClick(project.id) },
                                onLongClick = { onProjectLongClick(project) },
                                onFavoriteClick = { onFavoriteClick(project.fullName) },
                                isFavorite = project.fullName in state.favoriteFullNames,
                                selected = project.id in state.selectedIds,
                            )
                        }
                    }
                }
            }
        } else if (state.dates.isEmpty()) {
            EmptyHistoryMessage("暂无历史快照。")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.dates, key = { it.date }) { summary ->
                    HistoryDateCard(
                        summary = summary,
                        onClick = { onOpenDate(summary.date) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryMasthead() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = "DAILY ARCHIVE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "历史热榜",
            style = MaterialTheme.typography.displaySmall,
            fontFamily = FontFamily.Serif,
        )
        Text(
            text = "按日期查看，或搜索整个项目库",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .height(4.dp)
                .width(52.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun HistoryDateCard(
    summary: HistoryDateSummary,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.date,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${summary.itemCount} 个项目 · 更新于 ${formatHistoryTime(summary.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "查看当天榜单",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyHistoryMessage(message: String) {
    Text(
        text = message,
        modifier = Modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}


private fun HistoryItem.toDailyProject(): DailyProject = DailyProject(
    id = id,
    rank = bestRank,
    fullName = fullName,
    url = url,
    stars = stars,
    language = language,
    description = description,
    category = category,
    plainSummary = plainSummary,
    aiOneLiner = aiOneLiner,
)

private fun formatHistoryTime(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.of("Asia/Shanghai"))
        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
