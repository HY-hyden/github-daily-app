package com.hongyang.githubdaily.data.local.dao

data class SnapshotSource(
    val date: String,
    val sourceNote: String,
    val itemCount: Int = 0,
)
