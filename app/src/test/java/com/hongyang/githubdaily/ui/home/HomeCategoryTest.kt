package com.hongyang.githubdaily.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCategoryTest {

    @Test
    fun mapsCloudCategoryAliasesToFilterCategories() {
        assertEquals(
            HomeCategory.AI,
            resolveHomeCategory("AI工具", "owner/repo", "description"),
        )
        assertEquals(
            HomeCategory.DEV,
            resolveHomeCategory("开发工具", "owner/repo", "description"),
        )
    }

    @Test
    fun fallsBackToDeterministicNameAndDescriptionKeywords() {
        assertEquals(
            HomeCategory.MOBILE,
            resolveHomeCategory("", "android-client", "A mobile client"),
        )
        assertEquals(
            HomeCategory.SYSTEM,
            resolveHomeCategory(null, "battery-monitor", "Windows taskbar utility"),
        )
        assertNull(resolveHomeCategory("", "owner/repo", "A short description"))
    }

    @Test
    fun allCategoryMatchesEverythingAndSpecificCategoryDoesNot() {
        assertTrue(HomeCategory.ALL.matchesProject(null))
        assertTrue(HomeCategory.AI.matchesProject(HomeCategory.AI))
        assertFalse(HomeCategory.AI.matchesProject(HomeCategory.DEV))
    }
}
