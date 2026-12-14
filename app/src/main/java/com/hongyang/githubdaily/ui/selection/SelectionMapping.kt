package com.hongyang.githubdaily.ui.selection

import com.hongyang.githubdaily.domain.model.SelectedProject

internal fun toSelectedProject(
    id: String,
    name: String,
    url: String,
    plainSummary: String,
    description: String,
    type: String,
): SelectedProject {
    val resolvedType = type.trim().ifEmpty { "其他" }
    return SelectedProject(
        id = id,
        name = name,
        url = url,
        purpose = plainSummary.trim().ifBlank { description.trim() }.ifBlank { "暂无作用说明，请查看项目详情。" },
        type = resolvedType,
        preference = defaultDownloadPreference(resolvedType),
    )
}

internal fun defaultDownloadPreference(type: String): String {
    val normalized = type.lowercase()
    return when {
        listOf("手机", "安卓", "android", "ios", "mobile").any(normalized::contains) ->
            "优先 Android APK；没有 APK 时保留源码包和官方 Release 说明"
        listOf("系统", "效率", "开发", "system", "productivity", "developer").any(normalized::contains) ->
            "优先 Windows x64 安装版或免安装版；没有时选择官方源码包"
        listOf("影音", "媒体", "media", "video", "audio").any(normalized::contains) ->
            "优先 Windows x64 版本；按官方 Release 选择适合的平台"
        else -> "优先官方 Release；按当前设备平台选择安装版或免安装版"
    }
}
