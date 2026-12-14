package com.hongyang.githubdaily.ui.selection

import com.hongyang.githubdaily.domain.model.SelectedProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionStoreTest {

    @Test
    fun selectionSurvivesTabsAndRemovesById() {
        val store = SelectionStore()
        val first = project("1", "owner/one")
        val second = project("2", "owner/two")

        store.toggle(first)
        store.toggle(second)

        assertEquals(listOf("1", "2"), store.selected.value.map { it.id })

        store.toggle(first)
        assertEquals(listOf("2"), store.selected.value.map { it.id })

        store.remove("2")
        assertTrue(store.selected.value.isEmpty())
    }

    @Test
    fun formattingIncludesLinksPurposeAndPreference() {
        val item = project("1", "owner/one")

        assertEquals("https://github.com/owner/one", buildSelectedGithubLinks(listOf(item)))
        val markdown = buildSelectionMarkdown(listOf(item))
        assertTrue(markdown.contains("作用：测试作用"))
        assertTrue(markdown.contains("下载偏好：Windows x64 安装版优先"))
    }

    private fun project(id: String, name: String) = SelectedProject(
        id = id,
        name = name,
        url = "https://github.com/$name",
        purpose = "测试作用",
        type = "系统",
        preference = "Windows x64 安装版优先",
    )
}
