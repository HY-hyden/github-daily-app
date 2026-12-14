package com.hongyang.githubdaily.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.data.local.dao.HistoryDateSummary
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HistoryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun historyPageShowsDailyHotStyleDateCards() {
        var openedDate: String? = null

        composeTestRule.setContent {
            GitHubDailyTheme {
                HistoryContent(
                    state = HistoryUiState(
                        dates = listOf(HistoryDateSummary("2026-12-14", 15, 0L)),
                    ),
                    onQueryChange = {},
                    onOpenDate = { openedDate = it },
                    onProjectClick = {},
                    onProjectLongClick = {},
                    onFavoriteClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("历史热榜").assertIsDisplayed()
        composeTestRule.onNodeWithText("2026-12-14").assertIsDisplayed()
        composeTestRule.onNodeWithText("15 个项目 · 更新于 01-01 08:00").assertIsDisplayed()
        composeTestRule.onNodeWithText("2026-12-14").performClick()
        composeTestRule.runOnIdle {
            assertEquals("2026-12-14", openedDate)
        }
    }
}