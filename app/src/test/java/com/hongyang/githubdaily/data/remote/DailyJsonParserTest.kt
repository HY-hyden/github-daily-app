package com.hongyang.githubdaily.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DailyJsonParserTest {
    @Test
    fun parsesFifteenItems() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-13",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..15).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\",\"category\":\"AI工具\",\"plain_summary\":\"plain-$i\",\"ai_one_liner\":\"ai-$i\",\"detail_text\":\"detail-$i\"}"
          }}]
        }
        """.trimIndent()

        val snapshot = parseDailySnapshot(json)
        assertEquals(1, snapshot.schemaVersion)
        assertEquals(15, snapshot.items.size)
        assertEquals("owner/repo-1", snapshot.items.first().fullName)
        assertEquals("AI工具", snapshot.items.first().category)
        assertEquals("plain-1", snapshot.items.first().plainSummary)
        assertEquals("ai-1", snapshot.items.first().aiOneLiner)
        assertEquals("detail-1", snapshot.items.first().detailText)
    }

    @Test
    fun parsesThirtyItems() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-20",
          "generated_at": "2026-12-20T04:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..30).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        val snapshot = parseDailySnapshot(json)
        assertEquals(30, snapshot.items.size)
        assertEquals("owner/repo-30", snapshot.items.last().fullName)
    }

    @Test
    fun parsesFiftyHistoryItems() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-19",
          "generated_at": "2026-12-20T02:29:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..50).joinToString(",") { i ->
            "{\"id\":\"owner/history-$i\",\"rank\":$i,\"full_name\":\"owner/history-$i\",\"url\":\"https://github.com/owner/history-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        val snapshot = parseDailySnapshot(json)
        assertEquals(50, snapshot.items.size)
        assertEquals("owner/history-50", snapshot.items.last().fullName)
    }

    @Test
    fun missingSummariesAndDetailDefaultToEmpty() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-13",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..15).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        val snapshot = parseDailySnapshot(json)
        assertEquals("", snapshot.items.first().plainSummary)
        assertEquals("", snapshot.items.first().aiOneLiner)
        assertEquals("", snapshot.items.first().detailText)
        assertEquals("", snapshot.items.first().category)
    }

    @Test
    fun rejectsUnsupportedSchemaVersion() {
        val json = """
        {
          "schema_version": 2,
          "date": "2026-12-13",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..15).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            parseDailySnapshot(json)
        }
    }

    @Test
    fun rejectsWrongItemCount() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-13",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..14).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            parseDailySnapshot(json)
        }
    }
}
