package com.hongyang.githubdaily.domain.model

data class SelectedProject(
    val id: String,
    val name: String,
    val url: String,
    val purpose: String,
    val type: String,
    val preference: String,
)
