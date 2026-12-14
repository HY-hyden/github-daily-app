package com.hongyang.githubdaily.ui.selection

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.domain.model.SelectedProject
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SelectionPreviewScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun previewShowsPurposePreferenceAndRemovesProject() {
        var removedId: String? = null
        val project = SelectedProject(
            id = "owner/repo",
            name = "owner/repo",
            url = "https://github.com/owner/repo",
            purpose = "把常用操作自动化。",
            type = "效率",
            preference = "Windows x64 安装版优先",
        )

        composeTestRule.setContent {
            GitHubDailyTheme {
                SelectionPreviewContent(
                    state = SelectionUiState(
                        projects = listOf(project),
                        prompt = "请帮我下载以下 GitHub 开源软件。",
                        githubLinks = project.url,
                        markdown = "# 下载清单",
                    ),
                    onBack = {},
                    onRemove = { removedId = it },
                    onClear = {},
                )
            }
        }

        composeTestRule.onNodeWithText("作用：把常用操作自动化。").assertIsDisplayed()
        composeTestRule.onNodeWithText("下载偏好：Windows x64 安装版优先").assertIsDisplayed()
        composeTestRule.onNodeWithText("复制提示词").assertIsDisplayed()
        composeTestRule.onNodeWithText("批量复制地址").assertIsDisplayed()
        composeTestRule.onNodeWithText("移出清单").performClick()
        composeTestRule.runOnIdle {
            assertEquals("owner/repo", removedId)
        }
    }
}
