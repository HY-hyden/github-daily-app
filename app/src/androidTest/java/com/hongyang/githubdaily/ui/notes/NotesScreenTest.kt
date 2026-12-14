package com.hongyang.githubdaily.ui.notes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun notesTabUsesDailyHotMastheadWithoutBackButton() {
        var editedNote: String? = null
        val note = NoteItem(
            id = "owner/repo",
            fullName = "owner/repo",
            url = "https://github.com/owner/repo",
            stars = 7300,
            language = "Kotlin",
            description = "项目描述",
            plainSummary = "大白话",
            aiOneLiner = "一句话",
            category = "效率",
            text = "这条笔记值得继续试用。",
            tags = listOf("效率", "待尝试"),
            updatedAt = 0L,
        )

        composeTestRule.setContent {
            GitHubDailyTheme {
                NotesContent(
                    state = NotesUiState(notes = listOf(note)),
                    onProjectClick = {},
                    onEditNote = { editedNote = it },
                    onTagClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("MY NOTES").assertIsDisplayed()
        composeTestRule.onNodeWithText("我的笔记").assertIsDisplayed()
        composeTestRule.onNodeWithText("这条笔记值得继续试用。").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("返回").assertDoesNotExist()
        composeTestRule.onNodeWithText("owner/repo").performClick()
        composeTestRule.runOnIdle {
            assertEquals("owner/repo", editedNote)
        }
    }
}