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
}
