package com.hongyang.githubdaily.data.local.dao

import androidx.room.Embedded
import com.hongyang.githubdaily.data.local.entity.ProjectEntity

data class FavoriteProject(
    @Embedded val project: ProjectEntity,
    val favoriteAt: Long,
    val tags: String,
)
