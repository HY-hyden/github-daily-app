package com.hongyang.githubdaily.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects", indices = [Index(value = ["fullName"], unique = true)])
data class ProjectEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String? = null,
    val aiOneLiner: String? = null,
    val detailText: String? = null,
    val category: String? = null,
)
