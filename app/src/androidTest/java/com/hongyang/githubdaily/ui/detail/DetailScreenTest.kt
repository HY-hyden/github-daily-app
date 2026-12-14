package com.hongyang.githubdaily.ui.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun detailShowsPlainSummaryAndCompleteDetailText() {
        composeTestRule.setContent {
            GitHubDailyTheme {
                DetailContent(
                    state = DetailUiState(
                        projectId = "owner/repo",
                        project = sampleProject(),
                    ),
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("这是大白话摘要。").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_content")
            .performScrollToNode(hasText("普通人怎么用"))
        composeTestRule.onNodeWithText("普通人怎么用").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_content")
            .performScrollToNode(hasText("限制和风险"))
        composeTestRule.onNodeWithText("限制和风险").assertIsDisplayed()
        composeTestRule.onNodeWithText("这是 AI 解读的完整正文。").assertIsDisplayed()
    }

    @Test
    fun topActionIconsInvokeFavoriteHook() {
        var favoriteProjectId: String? = null
        composeTestRule.setContent {
            GitHubDailyTheme {
                DetailContent(
                    state = DetailUiState(
                        projectId = "owner/repo",
                        project = sampleProject(),
                    ),
                    onBack = {},
                    onFavoriteClick = { favoriteProjectId = it.id },
                )
            }
        }

        listOf("收藏", "写笔记", "复制链接", "打开 GitHub").forEach { description ->
            composeTestRule.onNodeWithContentDescription(description).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText("RANK").assertIsDisplayed()
        composeTestRule.onNodeWithText("05").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("收藏").performClick()
        composeTestRule.runOnIdle {
            assertEquals("owner/repo", favoriteProjectId)
        }
    }

    private fun sampleProject() = DetailProject(
        id = "owner/repo",
        rank = 5,
        fullName = "owner/repo",
        url = "https://github.com/owner/repo",
        stars = 7300,
        language = "Kotlin",
        description = "GitHub 上的项目描述。",
        plainSummary = "这是大白话摘要。",
        aiOneLiner = "这是一句话总结。",
        detailText = """
            大白话
            完整解读里的大白话补充。
            普通人怎么用
            这是 AI 解读的完整正文。
            限制和风险
            项目较新，使用前需要阅读说明。
        """.trimIndent(),
        category = "效率",
    )
}
