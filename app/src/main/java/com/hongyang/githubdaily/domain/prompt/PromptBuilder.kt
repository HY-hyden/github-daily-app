package com.hongyang.githubdaily.domain.prompt

import com.hongyang.githubdaily.domain.model.SelectedProject

fun buildDownloadPrompt(items: List<SelectedProject>): String = buildString {
    appendLine("请帮我下载以下 GitHub 开源软件，并保存到 E:\\工具。")
    appendLine()
    appendLine("下载列表：")
    items.forEachIndexed { index, item ->
        appendLine()
        appendLine("${index + 1}. ${item.name}")
        appendLine("   地址：${item.url}")
        appendLine("   作用：${item.purpose}")
        appendLine("   类型：${item.type}")
        appendLine("   下载偏好：${item.preference}")
    }
    appendLine()
    appendLine("下载要求：")
    appendLine("- 优先官方 GitHub Releases")
    appendLine("- 已下载且 SHA256 一致的工具跳过")
    appendLine("- 不执行安装包")
    appendLine("- 每个软件建立独立目录")
    appendLine("- 每个目录写入说明.txt，包含软件作用、版本、来源链接")
    appendLine("- 按现有分类整理")
    appendLine("- 完成后更新 00_索引")
}
