package com.hongyang.githubdaily.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Rule
import org.junit.Test

class HistoryDateScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dateDetailShowsHeaderAndDailyHotStyleProjectCard() {
        composeTestRule.setContent {
            GitHubDailyTheme {
                HistoryDateContent(
                    state = HistoryDateUiState(
                        date = "2026-12-14",
                        projects = listOf(
                            DailyProject(
                                id = "owner/repo",
                                rank = 3,
                                fullName = "owner/repo",
                                url = "https://github.com/owner/repo",
                                stars = 7300,
                                language = "Kotlin",
                                description = "项目描述",
                                plainSummary = "这是一个历史项目。",
                            ),
                        ),
                    ),
                    onBack = {},
                    onProjectClick = {},
                    onFavoriteClick = {},
                    onProjectLongClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("2026-12-14").assertIsDisplayed()
        composeTestRule.onNodeWithText("03").assertIsDisplayed()
        composeTestRule.onNodeWithText("owner/repo").assertIsDisplayed()
        composeTestRule.onNodeWithText("这是一个历史项目。").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("收藏").assertIsDisplayed()
    }
}