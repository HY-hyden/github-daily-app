package com.hongyang.githubdaily.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.hongyang.githubdaily.domain.model.DailyProject
import com.hongyang.githubdaily.ui.components.ProjectCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun cardShowsPlainSummaryAndAiLine() {
        composeTestRule.setContent {
            ProjectCard(
                project = DailyProject(
                    "owner/repo", 1, "owner/repo", "https://github.com/owner/repo",
                    7300, "C++", "Windows 任务栏查看无线外设电量。"
                ),
                aiOneLiner = "不想装厂商全家桶的人，这个很实用。",
                onClick = {},
                onLongClick = {},
            )
        }
        composeTestRule.onNodeWithText("大白话").assertIsDisplayed()
        composeTestRule.onNodeWithText("AI一句话").assertIsDisplayed()
    }

    @Test
    fun cardShowsRankStarsGrowthAndPlaceholderTags() {
        composeTestRule.setContent {
            ProjectCard(
                project = DailyProject(
                    id = "owner/repo",
                    rank = 5,
                    fullName = "Wireless-Device-Battery-Monitor",
                    url = "https://github.com/owner/repo",
                    stars = 7300,
                    language = "C++",
                    description = "Windows 任务栏查看无线外设电量。",
                    plainSummary = "Windows 任务栏查看无线外设电量。",
                    aiOneLiner = "不想装厂商全家桶的人，这个很实用。",
                ),
                onClick = {},
                growth = 382,
            )
        }
        composeTestRule.onNodeWithText("#5").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wireless-Device-Battery-Monitor").assertIsDisplayed()
        composeTestRule.onNodeWithText("★ 7.3k").assertIsDisplayed()
        composeTestRule.onNodeWithText("+382").assertIsDisplayed()
        composeTestRule.onNodeWithText("需看说明").assertIsDisplayed()
        composeTestRule.onNodeWithText("难度未知").assertIsDisplayed()
        composeTestRule.onNodeWithText("详情").assertIsDisplayed()
    }

    @Test
    fun cardFallsBackWhenSummaryFieldsAreMissing() {
        composeTestRule.setContent {
            ProjectCard(
                project = DailyProject(
                    id = "owner/repo",
                    rank = 1,
                    fullName = "owner/repo",
                    url = "https://github.com/owner/repo",
                    stars = 12,
                    language = "Kotlin",
                    description = "项目的原始描述。",
                ),
                onClick = {},
            )
        }

        composeTestRule.onNodeWithText("项目的原始描述。").assertIsDisplayed()
        composeTestRule.onNodeWithText("点开查看完整 AI 解读").assertIsDisplayed()
        composeTestRule.onNodeWithText("收藏").assertIsDisplayed()
    }

    @Test
    fun homeContentShowsHeaderFiltersSelectionAndCallbacks() {
        var clickedId: String? = null
        var longClickedId: String? = null

        composeTestRule.setContent {
            HomeContent(
                state = HomeUiState(
                    date = "2026-12-13",
                    projects = listOf(sampleHomeProject()),
                    selectedIds = setOf("owner/repo"),
                ),
                onProjectClick = { clickedId = it },
                onProjectLongClick = { longClickedId = it },
                onFavoriteClick = {},
                onSearchClick = {},
                onRefresh = {},
                onPeriodChange = {},
                onCategoryChange = {},
                onClearSelection = {},
            )
        }

        composeTestRule.onNodeWithText("GitHub 日报").assertIsDisplayed()
        composeTestRule.onNodeWithText("今日快照 · 2026-12-13").assertIsDisplayed()
        listOf("今日", "本周", "本月", "全部", "AI", "开发", "系统", "手机", "影音", "效率")
            .forEach { composeTestRule.onNodeWithText(it).assertExists() }
        composeTestRule.onNodeWithText("已选 1 项").assertIsDisplayed()

        composeTestRule.onNodeWithText("#3").performClick()
        composeTestRule.onNodeWithText("#3").performTouchInput { longClick() }
        composeTestRule.runOnIdle {
            assertEquals("owner/repo", clickedId)
            assertEquals("owner/repo", longClickedId)
        }
    }

    @Test
    fun homeContentShowsEmptyAndErrorStates() {
        var state by mutableStateOf(HomeUiState())

        composeTestRule.setContent {
            HomeContent(
                state = state,
                onProjectClick = {},
                onProjectLongClick = {},
                onFavoriteClick = {},
                onSearchClick = {},
                onRefresh = {},
                onPeriodChange = {},
                onCategoryChange = {},
                onClearSelection = {},
            )
        }

        composeTestRule.onNodeWithText("暂无数据").assertIsDisplayed()
        composeTestRule.runOnUiThread {
            state = state.copy(error = "同步失败：请检查网络后重试")
        }
        composeTestRule.onNodeWithText("同步失败：请检查网络后重试").assertIsDisplayed()
        composeTestRule.onNodeWithText("重试").assertIsDisplayed()
    }

    private fun sampleHomeProject(): HomeProject = HomeProject(
        id = "owner/repo",
        rank = 3,
        fullName = "owner/repo",
        url = "https://github.com/owner/repo",
        stars = 7300,
        language = "Kotlin",
        description = "项目描述",
        plainSummary = "大白话摘要",
        aiOneLiner = "AI 一句话摘要",
        growth = 12,
        usability = "需看说明",
        difficulty = "难度未知",
    )
}
