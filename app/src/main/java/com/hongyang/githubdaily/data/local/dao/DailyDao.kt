package com.hongyang.githubdaily.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import com.hongyang.githubdaily.data.local.entity.ProjectEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotEntity
import com.hongyang.githubdaily.data.local.entity.SnapshotItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyDao {

    @Upsert
    suspend fun upsertSnapshot(snapshot: SnapshotEntity)

    @Upsert
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    @Upsert
    suspend fun upsertItems(items: List<SnapshotItemEntity>)

    @Transaction
    suspend fun upsertSnapshotAtomic(
        snapshot: SnapshotEntity,
        projects: List<ProjectEntity>,
        items: List<SnapshotItemEntity>,
    ) {
        upsertSnapshot(snapshot)
        upsertProjects(projects)
        upsertItems(items)
    }

    @Query("SELECT * FROM snapshots WHERE date = :date")
    suspend fun getSnapshot(date: String): SnapshotEntity?

    @Query("SELECT * FROM snapshots ORDER BY date DESC")
    fun observeSnapshots(): Flow<List<SnapshotEntity>>

    @Query("SELECT MAX(date) FROM snapshots")
    suspend fun getLatestDate(): String?

    @Query("SELECT date FROM snapshots ORDER BY date DESC")
    fun observeSnapshotDates(): Flow<List<String>>

    @Query(
        """
        SELECT projects.*, snapshot_items.rank AS rank
        FROM projects
        INNER JOIN snapshot_items ON projects.id = snapshot_items.projectId
        WHERE snapshot_items.date = (SELECT MAX(date) FROM snapshots)
        ORDER BY snapshot_items.rank ASC
        """
    )
    fun observeLatestRankedProjects(): Flow<List<RankedProject>>

    @Query(
        """
        SELECT projects.*, snapshot_items.rank AS rank
        FROM projects
        INNER JOIN snapshot_items ON projects.id = snapshot_items.projectId
        WHERE projects.id = :id
        ORDER BY snapshot_items.date DESC
        LIMIT 1
        """
    )
    fun observeRankedProject(id: String): Flow<RankedProject?>

    @Query(
        """
        SELECT p.*, t.rank AS rank
        FROM projects p
        INNER JOIN snapshot_items t ON t.projectId = p.id
        WHERE t.date >= :since
          AND t.date = (
              SELECT MAX(t2.date)
              FROM snapshot_items t2
              WHERE t2.projectId = p.id AND t2.date >= :since
          )
        ORDER BY p.stars DESC
        """
    )
    fun observeRankedProjectsSince(since: String): Flow<List<RankedProject>>

    @Query(
        """
        SELECT snapshot_items.projectId AS id, snapshot_items.stars AS stars
        FROM projects
        INNER JOIN snapshot_items ON projects.id = snapshot_items.projectId
        WHERE snapshot_items.date = :date
        """
    )
    suspend fun getStarsForDate(date: String): List<ProjectStars>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProject(id: String): ProjectEntity?

    @Query("SELECT * FROM snapshot_items WHERE date = :date ORDER BY rank ASC")
    suspend fun getItems(date: String): List<SnapshotItemEntity>

    @Query(
        """
        SELECT projects.* FROM projects
        INNER JOIN snapshot_items ON projects.id = snapshot_items.projectId
        WHERE snapshot_items.date = :date
        ORDER BY snapshot_items.rank ASC
        """
    )
    suspend fun getProjectsForDate(date: String): List<ProjectEntity>

    @Upsert
    suspend fun upsertFavorite(favorite: FavoriteEntity)

    @Query("SELECT * FROM favorites WHERE fullName = :fullName")
    suspend fun getFavorite(fullName: String): FavoriteEntity?

    @Query("SELECT * FROM favorites ORDER BY favoriteAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun countFavorites(): Int

    @Query("DELETE FROM favorites WHERE fullName = :fullName")
    suspend fun deleteFavorite(fullName: String)

    @Upsert
    suspend fun upsertNote(note: NoteEntity)

    @Query("SELECT * FROM notes WHERE fullName = :fullName")
    suspend fun getNote(fullName: String): NoteEntity?

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("DELETE FROM notes WHERE fullName = :fullName")
    suspend fun deleteNote(fullName: String)
}
