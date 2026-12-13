package com.hongyang.githubdaily.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val fullName: String,
    val text: String,
    val tags: String,
    val updatedAt: Long,
)
