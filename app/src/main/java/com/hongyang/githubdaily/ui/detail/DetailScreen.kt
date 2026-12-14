package com.hongyang.githubdaily.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    projectId: String,
    onBack: () -> Unit,
    onWriteNoteClick: (String) -> Unit = {},
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DetailContent(
        state = state.copy(projectId = projectId),
        onBack = onBack,
        onFavoriteClick = { viewModel.toggleFavorite() },
        onWriteNoteClick = { onWriteNoteClick(it.id) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailContent(
    state: DetailUiState,
    onBack: () -> Unit,
    onFavoriteClick: ((DetailProject) -> Unit)? = null,
    onWriteNoteClick: ((DetailProject) -> Unit)? = null,
) {
    val project = state.project
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = project?.fullName ?: "项目详情",
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (project != null) {
                DetailActionBar(
                    isFavorite = state.isFavorite,
                    onFavoriteClick = {
                        if (onFavoriteClick == null) {
                            showMessage("当前无法使用收藏功能")
                        } else {
                            onFavoriteClick(project)
                        }
                    },
                    onWriteNoteClick = {
                        if (onWriteNoteClick == null) {
                            showMessage("当前无法使用笔记功能")
                        } else {
                            onWriteNoteClick(project)
                        }
                    },
                    onCopyLinkClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("GitHub 项目链接", project.url))
                        showMessage("链接已复制")
                    },
                    onOpenGitHubClick = {
                        val opened = runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(project.url)),
                            )
                        }.isSuccess
                        if (!opened) {
                            showMessage("无法打开 GitHub，请检查是否已安装浏览器")
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading -> LoadingDetail()
                project == null -> ErrorDetail(
                    message = state.error ?: "没有找到这个项目。",
                    onBack = onBack,
                )
                else -> DetailBody(project = project)
            }
        }
    }
}

@Composable
private fun DetailBody(project: DetailProject) {
    val sections = remember(project.detailText) { parseDetailText(project.detailText) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("detail_content"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            DetailHeader(project = project)
        }
        item(key = "plain-summary") {
            DetailTextCard(
                title = "大白话",
                text = project.plainSummary.ifBlank { project.description.ifBlank { "暂无大白话摘要。" } },
                emphasized = true,
            )
        }
        item(key = "ai-one-liner") {
            DetailTextCard(
                title = "AI 一句话",
                text = project.aiOneLiner.ifBlank { "暂无 AI 一句话总结。" },
                emphasized = true,
            )
        }
        item(key = "github-description") {
            DetailTextCard(
                title = "GitHub 描述",
                text = project.description.ifBlank { "暂无 GitHub 描述。" },
            )
        }
        item(key = "ai-explanation-heading") {
            Text(
                text = "完整 AI 解读",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (sections.isEmpty()) {
            item(key = "empty-ai-explanation") {
                DetailTextCard(
                    title = "AI 解读",
                    text = "暂无完整 AI 解读。",
                )
            }
        } else {
            items(
                items = sections,
                key = { section -> "ai-section-${section.key}" },
            ) { section ->
                DetailTextCard(
                    title = section.title,
                    sourceTitle = section.sourceTitle,
                    text = section.body,
                )
            }
        }
        item(key = "bottom-space") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DetailHeader(project: DetailProject) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "#${project.rank}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = project.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metadata(label = "Stars", value = formatStars(project.stars))
                Metadata(label = "语言", value = project.language.ifBlank { "未知" })
                if (project.category.isNotBlank()) {
                    Metadata(label = "类型", value = project.category)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "仓库地址",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
                Text(
                    text = project.url,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun Metadata(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun DetailTextCard(
    title: String?,
    text: String,
    emphasized: Boolean = false,
    sourceTitle: String? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = if (emphasized) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (!sourceTitle.isNullOrBlank() && sourceTitle != title) {
                    Text(
                        text = sourceTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            SelectionContainer {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun DetailActionBar(
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onWriteNoteClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onOpenGitHubClick: () -> Unit,
) {
    Surface(
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    text = if (isFavorite) "已收藏" else "收藏",
                    icon = {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = onFavoriteClick,
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    text = "写笔记",
                    icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    onClick = onWriteNoteClick,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    text = "复制链接",
                    icon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                    onClick = onCopyLinkClick,
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    text = "打开 GitHub",
                    icon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                    onClick = onOpenGitHubClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        icon()
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text)
    }
}

@Composable
private fun LoadingDetail() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorDetail(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onBack) {
            Text(text = "返回")
        }
    }
}

internal data class DetailTextSection(
    val key: String,
    val title: String?,
    val sourceTitle: String?,
    val body: String,
)

private data class HeadingMatch(
    val canonicalTitle: String,
    val sourceTitle: String,
    val inlineBody: String,
)

private data class HeadingRule(
    val canonicalTitle: String,
    val aliases: List<String>,
)

private val DetailHeadingRules = listOf(
    HeadingRule("大白话", listOf("大白话")),
    HeadingRule("AI 一句话", listOf("AI 一句话", "AI一句话")),
    HeadingRule("它是干什么的", listOf("它是干什么的")),
    HeadingRule("解决什么问题", listOf("解决什么问题")),
    HeadingRule(
        "普通人怎么用",
        listOf("普通人怎么用", "普通人什么时候会用到", "普通人什么时候用"),
    ),
    HeadingRule("普通人能不能直接用", listOf("普通人能不能直接用", "普通人能直接用吗")),
    HeadingRule("前置条件", listOf("前置条件")),
    HeadingRule("核心亮点", listOf("核心亮点")),
    HeadingRule("限制和风险", listOf("限制和风险", "限制风险")),
    HeadingRule("README 摘要", listOf("README 摘要", "README摘要")),
)

internal fun parseDetailText(raw: String): List<DetailTextSection> {
    if (raw.isBlank()) return emptyList()

    val sections = mutableListOf<DetailTextSection>()
    var currentTitle: String? = null
    var currentSourceTitle: String? = null
    var bodyLines = mutableListOf<String>()

    fun flushSection() {
        if (currentTitle == null && bodyLines.all { it.isBlank() }) {
            bodyLines = mutableListOf()
            return
        }
        val body = bodyLines.joinToString("\n").trim()
        val sectionKey = (currentTitle ?: "preamble") + "-${sections.size}"
        sections += DetailTextSection(
            key = sectionKey,
            title = currentTitle,
            sourceTitle = currentSourceTitle,
            body = body,
        )
        bodyLines = mutableListOf()
    }

    raw.lines().forEach { line ->
        val heading = matchDetailHeading(line)
        if (heading == null) {
            bodyLines += line
        } else {
            flushSection()
            currentTitle = heading.canonicalTitle
            currentSourceTitle = heading.sourceTitle
            if (heading.inlineBody.isNotBlank()) {
                bodyLines += heading.inlineBody
            }
        }
    }
    flushSection()

    return sections.filter { section ->
        !section.title.isNullOrBlank() || section.body.isNotBlank()
    }
}

private fun matchDetailHeading(line: String): HeadingMatch? {
    val normalized = line
        .trim()
        .replace(Regex("^#{1,6}\\s*"), "")
        .replace(Regex("^\\d+[.、)]\\s*"), "")
        .trim()
    if (normalized.isBlank()) return null

    // Longer aliases first prevents a shorter heading from winning a prefix match.
    val rules = DetailHeadingRules.sortedByDescending { rule ->
        rule.aliases.maxOfOrNull(String::length) ?: 0
    }

    rules.forEach { rule ->
        rule.aliases.sortedByDescending(String::length).forEach { alias ->
            val wrappedForms = listOf("【$alias】", "[$alias]", "【$alias】:", "【$alias】：")
            wrappedForms.forEach { wrapped ->
                if (normalized.startsWith(wrapped)) {
                    return HeadingMatch(
                        canonicalTitle = rule.canonicalTitle,
                        sourceTitle = alias,
                        inlineBody = normalized.removePrefix(wrapped).trimStart(' ', '：', ':'),
                    )
                }
            }

            if (normalized.equals(alias, ignoreCase = true)) {
                return HeadingMatch(rule.canonicalTitle, alias, "")
            }

            val prefixes = listOf("$alias：", "$alias:", "$alias ")
            prefixes.forEach { prefix ->
                if (normalized.startsWith(prefix, ignoreCase = true)) {
                    return HeadingMatch(
                        canonicalTitle = rule.canonicalTitle,
                        sourceTitle = alias,
                        inlineBody = normalized.removePrefix(prefix).trimStart(),
                    )
                }
            }
        }
    }
    return null
}

private fun formatStars(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "★ %.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "★ %.1fk", value / 1_000.0)
    else -> "★ $value"
}
