package com.hongyang.githubdaily.data.remote

import com.hongyang.githubdaily.domain.model.DailySnapshot
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

fun parseDailySnapshot(raw: String): DailySnapshot {
    val snapshot = json.decodeFromString<DailySnapshot>(raw)
    require(snapshot.schemaVersion == 1) { "Unsupported schema: ${snapshot.schemaVersion}" }
    require(snapshot.items.size == 15 || snapshot.items.size == 30) {
        "Expected 15 or 30 items, got ${snapshot.items.size}"
    }
    return snapshot
}
