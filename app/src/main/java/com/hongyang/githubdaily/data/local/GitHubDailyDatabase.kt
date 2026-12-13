package com.hongyang.githubdaily.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity

@Database(
    entities = [
        SnapshotEntity::class,
        ProjectEntity::class,
        SnapshotItemEntity::class,
        FavoriteEntity::class,
        NoteEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class GitHubDailyDatabase : RoomDatabase() {
    abstract fun dailyDao(): DailyDao
}
