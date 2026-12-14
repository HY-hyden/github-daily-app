package com.hongyang.githubdaily.data.local.dao

data class HistoryProject(
    val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String?,
    val aiOneLiner: String?,
    val category: String?,
    val appearances: Int,
    val latestDate: String,
    val bestRank: Int,
)
data class HistoryDateSummary(
    val date: String,
    val itemCount: Int,
    val updatedAt: Long,
)
