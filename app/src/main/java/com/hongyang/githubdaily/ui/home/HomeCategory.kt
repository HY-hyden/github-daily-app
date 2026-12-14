package com.hongyang.githubdaily.ui.home

import java.util.Locale

enum class HomeCategory(val label: String) {
    ALL("全部"),
    AI("AI"),
    DEV("开发"),
    SYSTEM("系统"),
    MOBILE("手机"),
    MEDIA("影音"),
    EFFICIENCY("效率"),
}

private data class CategoryRule(
    val category: HomeCategory,
    val aliases: Set<String>,
    val keywords: Set<String>,
)

private val categoryRules = listOf(
    CategoryRule(
        category = HomeCategory.AI,
        aliases = setOf(
            "ai", "ai工具", "ai工具集", "人工智能", "大模型", "机器学习",
            "machine learning", "artificial intelligence",
        ),
        keywords = setOf(
            "ai", "ai工具", "ai助手", "大模型", "人工智能", "机器学习", "智能体",
            "llm", "gpt", "openai", "stable diffusion", "machine learning",
            "deep learning", "artificial intelligence",
        ),
    ),
    CategoryRule(
        category = HomeCategory.MOBILE,
        aliases = setOf(
            "手机", "手机工具", "移动", "移动端", "安卓", "鸿蒙", "mobile", "android", "ios",
            "iphone", "ipad", "harmonyos",
        ),
        keywords = setOf(
            "手机", "移动端", "安卓", "鸿蒙", "mobile", "android", "ios", "iphone",
            "ipad", "flutter", "react native", "harmonyos",
        ),
    ),
    CategoryRule(
        category = HomeCategory.MEDIA,
        aliases = setOf(
            "影音", "影音下载", "音视频", "视频", "音频", "图片", "媒体", "media", "video",
            "audio", "image", "photo", "music",
        ),
        keywords = setOf(
            "影音", "视频", "音频", "图片", "媒体", "video", "audio", "image", "photo",
            "music", "media", "streaming", "player", "相机", "播放器", "剪辑",
        ),
    ),
    CategoryRule(
        category = HomeCategory.SYSTEM,
        aliases = setOf(
            "系统", "系统工具", "操作系统", "运维", "system", "sysadmin", "devops",
        ),
        keywords = setOf(
            "系统", "驱动", "终端", "命令行", "运维", "linux", "windows", "macos",
            "kernel", "driver", "terminal", "shell", "docker", "kubernetes", "devops",
        ),
    ),
    CategoryRule(
        category = HomeCategory.EFFICIENCY,
        aliases = setOf(
            "效率", "效率工具", "办公", "笔记", "待办", "productivity", "efficiency",
            "workflow", "note", "todo",
        ),
        keywords = setOf(
            "效率", "办公", "笔记", "待办", "日程", "任务", "productivity", "efficiency",
            "workflow", "todo", "note", "notion", "obsidian", "calendar", "task",
        ),
    ),
    CategoryRule(
        category = HomeCategory.DEV,
        aliases = setOf(
            "开发", "开发工具", "编程", "developer", "development", "dev", "programming",
        ),
        keywords = setOf(
            "开发", "编程", "框架", "编译器", "数据库", "代码", "developer", "development",
            "programming", "framework", "library", "sdk", "api", "compiler", "database", "code",
        ),
    ),
)

/**
 * Maps the cloud category to the fixed home filter set. When the field is missing or uses an
 * unknown value, the name/description fallback is deterministic and only returns a category when
 * a known keyword is present.
 */
internal fun resolveHomeCategory(
    rawCategory: String?,
    fullName: String,
    description: String,
): HomeCategory? {
    val normalizedCategory = normalize(rawCategory)
    if (normalizedCategory.isNotEmpty()) {
        categoryRules.firstOrNull { rule ->
            rule.aliases.any { normalize(it) == normalizedCategory }
        }?.let { return it.category }
    }

    val text = "$fullName $description".lowercase(Locale.ROOT)
    val tokens = asciiTokens(text)
    return categoryRules.firstOrNull { rule ->
        rule.keywords.any { keyword -> text.containsKeyword(keyword, tokens) }
    }?.category
}

internal fun HomeCategory.matchesProject(projectCategory: HomeCategory?): Boolean =
    this == HomeCategory.ALL || this == projectCategory

private fun String.containsKeyword(keyword: String, tokens: Set<String>): Boolean {
    val normalizedKeyword = normalize(keyword)
    if (normalizedKeyword.isEmpty()) return false

    if (keyword.contains(' ')) {
        return normalize(this).contains(normalizedKeyword)
    }
    return if (normalizedKeyword.all { it.isAsciiLetterOrDigit() }) {
        normalizedKeyword in tokens
    } else {
        normalize(this).contains(normalizedKeyword)
    }
}

private fun asciiTokens(value: String): Set<String> =
    Regex("[a-z0-9]+").findAll(value).mapTo(mutableSetOf()) { it.value }

private fun normalize(value: String?): String = value
    .orEmpty()
    .lowercase(Locale.ROOT)
    .filter { it.isLetterOrDigit() }

private fun Char.isAsciiLetterOrDigit(): Boolean = this in 'a'..'z' || this in '0'..'9'
