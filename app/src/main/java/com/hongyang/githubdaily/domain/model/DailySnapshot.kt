package com.hongyang.githubdaily.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DailySnapshot(
    @SerialName("schema_version") val schemaVersion: Int,
    val date: String,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("source_note") val sourceNote: String,
    @SerialName("report_html") val reportHtml: String,
    val items: List<DailyProject>,
)

@Serializable
data class DailyProject(
    val id: String,
    val rank: Int,
    @SerialName("full_name") val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val category: String = "",
    @SerialName("plain_summary") val plainSummary: String = "",
    @SerialName("ai_one_liner") val aiOneLiner: String = "",
    @SerialName("detail_text") val detailText: String = "",
)
