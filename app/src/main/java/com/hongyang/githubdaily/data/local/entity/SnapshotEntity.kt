package com.hongyang.githubdaily.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "snapshots", indices = [Index(value = ["date"], unique = true)])
data class SnapshotEntity(
    @PrimaryKey val date: String,
    val generatedAt: String,
    val sourceNote: String,
    val reportHtml: String,
    val cachedAt: Long,
)
