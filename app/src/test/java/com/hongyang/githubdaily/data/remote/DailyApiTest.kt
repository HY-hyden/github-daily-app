package com.hongyang.githubdaily.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DailyApiTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun fallsBackToNextUrlWhenFirstLineFails() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setBody("""{"date":"2026-12-14"}"""))

        val api = DailyApi(
            client = OkHttpClient(),
            urls = listOf(
                server.url("/primary.json").toString(),
                server.url("/fallback.json").toString(),
            ),
        )

        assertEquals("""{"date":"2026-12-14"}""", api.fetchLatest())
        assertEquals(2, server.requestCount)
        assertEquals("/primary.json", server.takeRequest().path)
        assertEquals("/fallback.json", server.takeRequest().path)
    }


    @Test
    fun fetchLatestUsesFreshLatestUrlsSeparatelyFromHistoryUrls() = runTest {
        server.enqueue(MockResponse().setBody("""{"date":"2026-12-15"}"""))

        val api = DailyApi(
            client = OkHttpClient(),
            urls = listOf(server.url("/history-base").toString()),
            latestUrls = listOf(server.url("/latest.json").toString()),
        )

        assertEquals("""{"date":"2026-12-15"}""", api.fetchLatest())
        assertEquals("/latest.json", server.takeRequest().path)
    }

    @Test
    fun readsHistoryIndexAndDailyHistoryFile() = runTest {
        server.enqueue(MockResponse().setBody("""{"dates":["2026-12-14","bad"]}"""))
        server.enqueue(MockResponse().setBody("""{"date":"2026-12-14","items":[]}"""))

        val api = DailyApi(OkHttpClient(), server.url("/latest.json").toString())

        assertEquals(listOf("2026-12-14"), api.fetchHistoryIndex())
        assertEquals("""{"date":"2026-12-14","items":[]}""", api.fetchHistory("2026-12-14"))
        assertEquals("/history-v3/index.json", server.takeRequest().path)
        assertEquals("/history-v3/2026-12-14.json", server.takeRequest().path)
    }
}
