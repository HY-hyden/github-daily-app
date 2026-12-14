package com.hongyang.githubdaily.ui.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppBottomBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bottomBarShowsFiveTabsAndNavigatesToNotes() {
        var navigatedRoute: String? = null

        composeTestRule.setContent {
            GitHubDailyTheme {
                AppBottomBar(
                    currentRoute = Routes.HOME,
                    onNavigate = { navigatedRoute = it },
                )
            }
        }

        listOf("热榜", "历史", "收藏", "笔记", "我的").forEach { label ->
            composeTestRule.onNodeWithText(label).assertIsDisplayed()
        }

        composeTestRule.onNodeWithText("笔记").performClick()
        composeTestRule.runOnIdle {
            assertEquals(Routes.NOTES, navigatedRoute)
        }
    }

    @Test
    fun globalSelectionBarShowsCountAndOpensPreview() {
        var opened = false
        var cleared = false

        composeTestRule.setContent {
            GitHubDailyTheme {
                GlobalSelectionBar(
                    selectedCount = 2,
                    onClear = { cleared = true },
                    onOpenSelection = { opened = true },
                )
            }
        }

        composeTestRule.onNodeWithText("已选 2 项").assertIsDisplayed()
        composeTestRule.onNodeWithText("生成提示词").performClick()
        composeTestRule.onNodeWithText("清空").performClick()
        composeTestRule.runOnIdle {
            assertEquals(true, opened)
            assertEquals(true, cleared)
        }
    }
}
