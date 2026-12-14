package com.hongyang.githubdaily.ui.selection

import com.hongyang.githubdaily.domain.model.SelectedProject

internal fun buildSelectedGithubLinks(items: List<SelectedProject>): String =
    items.joinToString("\n") { it.url }

internal fun buildSelectionMarkdown(items: List<SelectedProject>): String = buildString {
    appendLine("# GitHubDaily 下载清单")
    appendLine()
    items.forEachIndexed { index, item ->
        appendLine("## ${index + 1}. ${item.name}")
        appendLine()
        appendLine("- GitHub：${item.url}")
        appendLine("- 作用：${item.purpose}")
        appendLine("- 类型：${item.type}")
        appendLine("- 下载偏好：${item.preference}")
        appendLine()
    }
}
