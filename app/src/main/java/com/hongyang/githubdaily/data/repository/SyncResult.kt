package com.hongyang.githubdaily.data.repository

import com.hongyang.githubdaily.domain.model.DailySnapshot

sealed class SyncResult {
    abstract val isSuccess: Boolean
    abstract val isFailure: Boolean

    data class Success(val snapshot: DailySnapshot) : SyncResult() {
        override val isSuccess: Boolean get() = true
        override val isFailure: Boolean get() = false
    }

    data class Failure(
        val error: Throwable,
        val retryable: Boolean,
    ) : SyncResult() {
        override val isSuccess: Boolean get() = false
        override val isFailure: Boolean get() = true
    }
}
