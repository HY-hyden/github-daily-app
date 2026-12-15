package com.hongyang.githubdaily.data.remote

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

const val DAILY_REPORT_URL =
    "https://cdn.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json"

const val DAILY_REPORT_RAW_URL =
    "https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json"

val DAILY_REPORT_URLS = listOf(
    DAILY_REPORT_URL,
    "https://fastly.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
    "https://gcore.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
    DAILY_REPORT_RAW_URL,
)

val DAILY_LATEST_URLS = listOf(
    DAILY_REPORT_RAW_URL,
    DAILY_REPORT_URL,
    "https://fastly.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
    "https://gcore.jsdelivr.net/gh/HY-hyden/github-daily-data@main/latest.json",
)

open class DailyApi(
    private val client: OkHttpClient,
    private val urls: List<String> = DAILY_REPORT_URLS,
    private val latestUrls: List<String> = urls,
) {
    private val json = Json { ignoreUnknownKeys = true }

    constructor(client: OkHttpClient, url: String) : this(client, listOf(url), listOf(url))

    open suspend fun fetchLatest(): String = fetchRelative("latest.json", latestUrls)

    open suspend fun fetchHistoryIndex(): List<String> {
        val payload = fetchRelative("history-v3/index.json", urls)
        return json.decodeFromString<HistoryIndexDto>(payload)
            .dates
            .filter { DATE_PATTERN.matches(it) }
            .distinct()
            .sortedDescending()
    }

    open suspend fun fetchHistory(date: String): String {
        require(DATE_PATTERN.matches(date)) { "Invalid history date: $date" }
        return fetchRelative("history-v3/$date.json", urls)
    }

    private suspend fun fetchRelative(relativePath: String, baseUrls: List<String>): String = withContext(Dispatchers.IO) {
        var lastError: IOException? = null

        for (baseUrl in baseUrls) {
            try {
                val endpoint = if (relativePath == "latest.json") {
                    baseUrl
                } else {
                    baseUrl.substringBeforeLast('/') + "/" + relativePath
                }
                return@withContext fetch(endpoint)
            } catch (error: IOException) {
                lastError = error
            }
        }

        throw IOException("所有日报线路均不可用", lastError)
    }

    private fun fetch(url: String): String {
        val requestUrl = if (url.contains("jsdelivr.net")) {
            "$url?v=${System.currentTimeMillis()}"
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

    @Serializable
    private data class HistoryIndexDto(
        val dates: List<String> = emptyList(),
    )

    private companion object {
        val DATE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")
    }
}