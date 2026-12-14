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
    fun bottomBarShowsFourTabsAndNavigatesToHistory() {
        var navigatedRoute: String? = null

        composeTestRule.setContent {
            GitHubDailyTheme {
                AppBottomBar(
                    currentRoute = Routes.HOME,
                    onNavigate = { navigatedRoute = it },
                )
            }
        }

        listOf("热榜", "历史", "收藏", "我的").forEach { label ->
            composeTestRule.onNodeWithText(label).assertIsDisplayed()
        }

        composeTestRule.onNodeWithText("历史").performClick()
        composeTestRule.runOnIdle {
            assertEquals(Routes.HISTORY, navigatedRoute)
        }
    }
}
