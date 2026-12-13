package com.hongyang.githubdaily.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "snapshot_items", primaryKeys = ["date", "projectId"])
data class SnapshotItemEntity(
    val date: String,
    val projectId: String,
    val rank: Int,
    @ColumnInfo(defaultValue = "0")
    val stars: Long = 0L,
)
