package com.hongyang.githubdaily.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
    exportSchema = true,
)
abstract class GitHubDailyDatabase : RoomDatabase() {
    abstract fun dailyDao(): DailyDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN plainSummary TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN aiOneLiner TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN category TEXT")
                db.execSQL("ALTER TABLE snapshot_items ADD COLUMN stars INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE snapshot_items SET stars = COALESCE((" +
                        "SELECT projects.stars FROM projects " +
                        "WHERE projects.id = snapshot_items.projectId), 0)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN detailText TEXT")
            }
        }
    }
}
