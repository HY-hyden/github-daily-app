package com.hongyang.githubdaily.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hongyang.githubdaily.data.settings.ThemeMode
import com.hongyang.githubdaily.ui.theme.GitHubDailyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsShowSyncThemeAndBackupActions() {
        var selectedTheme: ThemeMode? = null
        var syncClicked = false

        composeTestRule.setContent {
            GitHubDailyTheme {
                SettingsContent(
                    state = SettingsUiState(
                        themeMode = ThemeMode.SYSTEM,
                        latestDate = "2026-12-14",
                        favoriteCount = 2,
                        noteCount = 1,
                    ),
                    onThemeChange = { selectedTheme = it },
                    onSyncNow = { syncClicked = true },
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        composeTestRule.onNodeWithText("数据同步").assertIsDisplayed()
        composeTestRule.onNodeWithText("2026-12-14").assertIsDisplayed()
        composeTestRule.onNodeWithText("立即同步").performClick()
        composeTestRule.onNodeWithText("深色").performClick()
        composeTestRule.onNodeWithText("导出备份").assertIsDisplayed()
        composeTestRule.onNodeWithText("恢复备份").assertIsDisplayed()

        composeTestRule.runOnIdle {
            assertTrue(syncClicked)
            assertEquals(ThemeMode.DARK, selectedTheme)
        }
    }
}