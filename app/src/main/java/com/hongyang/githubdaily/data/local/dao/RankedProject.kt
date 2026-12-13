package com.hongyang.githubdaily.data.local.dao

import androidx.room.Embedded
import com.hongyang.githubdaily.data.local.entity.ProjectEntity

data class RankedProject(
    @Embedded val project: ProjectEntity,
    val rank: Int,
)

data class ProjectStars(
    val id: String,
    val stars: Long,
)
