package com.hongyang.githubdaily.ui.notes

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun buildNotesMarkdown(notes: List<NoteItem>): String = buildString {
    appendLine("# GitHubDaily 笔记")
    appendLine()
    notes.forEach { note ->
        appendLine("## ${note.fullName}")
        appendLine()
        appendLine("- GitHub：${note.url}")
        appendLine("- 类型：${note.category}")
        if (note.tags.isNotEmpty()) {
            appendLine("- 标签：${note.tags.joinToString(", ")}")
        }
        appendLine("- 更新时间：${formatNoteTime(note.updatedAt)}")
        appendLine()
        appendLine(note.text.trim().ifBlank { "（无正文）" })
        appendLine()
    }
}

internal fun formatNoteTime(timestamp: Long): String = DateTimeFormatter
    .ofPattern("yyyy-MM-dd HH:mm")
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochMilli(timestamp))
