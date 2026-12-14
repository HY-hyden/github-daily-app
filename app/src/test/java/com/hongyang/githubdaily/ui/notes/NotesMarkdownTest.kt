package com.hongyang.githubdaily.ui.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesMarkdownTest {

    @Test
    fun markdownContainsProjectPurposeTagsAndBody() {
        val note = NoteItem(
            id = "owner/repo",
            fullName = "owner/repo",
            url = "https://github.com/owner/repo",
            stars = 7300,
            language = "Kotlin",
            description = "desc",
            plainSummary = "大白话",
            aiOneLiner = "一句话",
            category = "效率",
            text = "值得试用。",
            tags = listOf("效率", "待尝试"),
            updatedAt = 0L,
        )

        val markdown = buildNotesMarkdown(listOf(note))

        assertTrue(markdown.contains("# GitHubDaily 笔记"))
        assertTrue(markdown.contains("## owner/repo"))
        assertTrue(markdown.contains("https://github.com/owner/repo"))
        assertTrue(markdown.contains("标签：效率, 待尝试"))
        assertTrue(markdown.contains("值得试用。"))
    }

    @Test
    fun tagNormalizationDeduplicatesFullAndHalfWidthCommas() {
        assertEquals(
            "效率,待尝试,AI",
            normalizeTagsForStorage(" 效率, 待尝试，效率,AI "),
        )
    }
}
