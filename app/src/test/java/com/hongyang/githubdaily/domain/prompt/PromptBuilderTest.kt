package com.hongyang.githubdaily.domain.prompt

import com.hongyang.githubdaily.domain.model.SelectedProject
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    @Test
    fun promptContainsPurposeTypeAndPreference() {
        val prompt = buildDownloadPrompt(
            listOf(
                SelectedProject(
                    id = "owner/repo",
                    name = "Wireless-Device-Battery-Monitor",
                    url = "https://github.com/owner/Wireless-Device-Battery-Monitor",
                    purpose = "在 Windows 任务栏显示无线设备电量。",
                    type = "Windows 系统工具",
                    preference = "Windows x64 安装版优先",
                ),
            ),
        )

        assertTrue(prompt.contains("作用：在 Windows 任务栏显示无线设备电量。"))
        assertTrue(prompt.contains("类型：Windows 系统工具"))
        assertTrue(prompt.contains("下载偏好：Windows x64 安装版优先"))
        assertTrue(prompt.contains("不执行安装包"))
        assertTrue(prompt.contains("每个目录写入说明.txt"))
    }
}
