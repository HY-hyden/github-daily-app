package com.hongyang.githubdaily.data.local.dao

data class NoteProject(
    val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String?,
    val aiOneLiner: String?,
    val category: String?,
    val noteText: String,
    val tags: String,
    val updatedAt: Long,
)
