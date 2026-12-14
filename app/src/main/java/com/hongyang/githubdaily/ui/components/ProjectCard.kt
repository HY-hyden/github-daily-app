package com.hongyang.githubdaily.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hongyang.githubdaily.domain.model.DailyProject
import java.util.Locale

/**
 * A four-line project card:
 *
 * ```
 * #rank  full_name                 ★stars  growth
 * 【大白话】plainSummary
 * 【AI一句话】aiOneLiner
 * [usability] [difficulty]               收藏  详情 >
 * ```
 *
 * [aiOneLiner] can be supplied separately so callers can pass an already-loaded
 * value; it defaults to [DailyProject.aiOneLiner].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectCard(
    project: DailyProject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    aiOneLiner: String = project.aiOneLiner,
    onLongClick: () -> Unit = {},
    onFavoriteClick: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    growth: Long? = null,
    usability: String = DEFAULT_USABILITY,
    difficulty: String = DEFAULT_DIFFICULTY,
    selected: Boolean = false,
) {
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        border = border,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Line 1: rank, name, stars, growth.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "#${project.rank}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = project.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "★ ${formatCount(project.stars)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = growth?.let(::formatGrowth) ?: "—",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        growth == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        growth >= 0 -> Color(0xFF2E7D32)
                        else -> MaterialTheme.colorScheme.error
                    },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Line 2: plain summary, at most two lines.
            SummaryLine(label = "大白话", value = project.plainSummary.ifBlank { project.description }, maxLines = 2)

            Spacer(modifier = Modifier.height(4.dp))

            // Line 3: AI one-liner, at most one line.
            SummaryLine(label = "AI一句话", value = aiOneLiner.ifBlank { DEFAULT_AI_ONE_LINER }, maxLines = 1)

            Spacer(modifier = Modifier.height(8.dp))

            // Line 4: two tags plus favorite and detail affordances.
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagPill(text = usability)
                Spacer(modifier = Modifier.width(8.dp))
                TagPill(text = difficulty)
                Spacer(modifier = Modifier.weight(1f))

                val favoriteTint = if (isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val favoriteIcon = if (isFavorite) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Filled.FavoriteBorder
                }

                if (onFavoriteClick != null) {
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = favoriteIcon,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏",
                            tint = favoriteTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = favoriteIcon,
                        contentDescription = null,
                        tint = favoriteTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = if (isFavorite) "已收藏" else "收藏",
                    style = MaterialTheme.typography.labelLarge,
                    color = favoriteTint,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "详情",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, maxLines: Int) {
    Row(verticalAlignment = Alignment.Top) {
        LabelBadge(label = label)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Renders `【label】` with the label as its own text node so UI tests can
 * assert the exact label ("大白话" / "AI一句话").
 */
@Composable
private fun LabelBadge(label: String) {
    Row {
        Text(
            text = "【",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "】",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun TagPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

internal fun formatCount(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fk", value / 1_000.0)
    else -> value.toString()
}

internal fun formatGrowth(growth: Long): String = if (growth > 0) "+$growth" else growth.toString()

internal const val DEFAULT_AI_ONE_LINER = "点开查看完整 AI 解读"
internal const val DEFAULT_USABILITY = "需看说明"
internal const val DEFAULT_DIFFICULTY = "难度未知"
