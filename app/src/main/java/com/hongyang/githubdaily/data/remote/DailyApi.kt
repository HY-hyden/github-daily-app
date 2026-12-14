package com.hongyang.githubdaily.data.remote

import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

const val DAILY_REPORT_URL =
    "https://cdn.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json"

val DAILY_REPORT_URLS = listOf(
    DAILY_REPORT_URL,
    "https://fastly.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
    "https://gcore.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
    "https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json",
)

open class DailyApi(
    private val client: OkHttpClient,
    private val urls: List<String> = DAILY_REPORT_URLS,
) {
    constructor(client: OkHttpClient, url: String) : this(client, listOf(url))

    open suspend fun fetchLatest(): String = withContext(Dispatchers.IO) {
        var lastError: IOException? = null

        for (url in urls) {
            try {
                return@withContext fetch(url)
            } catch (error: IOException) {
                lastError = error
            }
        }

        throw IOException("所有日报线路均不可用", lastError)
    }

    private fun fetch(url: String): String {
        val requestUrl = if (url.contains("jsdelivr.net")) {
            val cacheDay = LocalDate.now(ZoneId.of("Asia/Shanghai"))
            "$url?day=$cacheDay"
        } else {
            url
        }
        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Daily report request failed: HTTP ${response.code}")
            }
            return response.body?.string()?.takeIf { it.isNotBlank() }
                ?: throw IOException("Daily report response had no body")
        }
    }
}
