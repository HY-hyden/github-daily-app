package com.hongyang.githubdaily.data.remote

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

const val DAILY_REPORT_URL =
    "https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json"

open class DailyApi(
    private val client: OkHttpClient,
    private val url: String = DAILY_REPORT_URL,
) {
    open suspend fun fetchLatest(): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Daily report request failed: HTTP ${response.code}")
            }
            response.body?.string() ?: throw IOException("Daily report response had no body")
        }
    }
}
