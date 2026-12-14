package com.hongyang.githubdaily.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCategoryTest {

    @Test
    fun mapsEveryDocumentedCategoryToExpectedFilterCategory() {
        val expectedCategories = mapOf<String, HomeCategory?>(
            "AI工具" to HomeCategory.AI,
            "开发工具" to HomeCategory.DEV,
            "系统工具" to HomeCategory.SYSTEM,
            "影音下载" to HomeCategory.MEDIA,
            "手机工具" to HomeCategory.MOBILE,
            "效率工具" to HomeCategory.EFFICIENCY,
            "其他" to null,
        )

        expectedCategories.forEach { (rawCategory, expectedCategory) ->
            assertEquals(
                "Unexpected filter category for $rawCategory",
                expectedCategory,
                resolveHomeCategory(rawCategory, "neutral/name", "neutral description"),
            )
        }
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
