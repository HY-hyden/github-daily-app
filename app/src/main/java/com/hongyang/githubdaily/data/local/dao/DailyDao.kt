package com.hongyang.githubdaily.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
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

    @Query("SELECT date FROM snapshots ORDER BY date DESC")
    suspend fun getSnapshotDates(): List<String>

    @Query(
        """
        SELECT snapshots.date AS date,
               snapshots.sourceNote AS sourceNote,
               COUNT(snapshot_items.projectId) AS itemCount
        FROM snapshots
        LEFT JOIN snapshot_items ON snapshot_items.date = snapshots.date
        GROUP BY snapshots.date
        ORDER BY snapshots.date DESC
        """
    )
    suspend fun getSnapshotSources(): List<SnapshotSource>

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

    @Query(
        """
        SELECT snapshots.date AS date,
               COUNT(snapshot_items.projectId) AS itemCount,
               snapshots.cachedAt AS updatedAt
        FROM snapshots
        LEFT JOIN snapshot_items ON snapshot_items.date = snapshots.date
        GROUP BY snapshots.date
        ORDER BY snapshots.date DESC
        """
    )
    fun observeHistoryDateSummaries(): Flow<List<HistoryDateSummary>>

    @Query(
        """
        SELECT projects.*, snapshot_items.rank AS rank
        FROM projects
        INNER JOIN snapshot_items ON projects.id = snapshot_items.projectId
        WHERE snapshot_items.date = :date
        ORDER BY snapshot_items.rank ASC
        """
    )
    fun observeRankedProjectsForDate(date: String): Flow<List<RankedProject>>

    @Query(
        """
        SELECT p.id AS id,
               p.fullName AS fullName,
               p.url AS url,
               p.stars AS stars,
               p.language AS language,
               p.description AS description,
               p.plainSummary AS plainSummary,
               p.aiOneLiner AS aiOneLiner,
               p.category AS category,
               COUNT(DISTINCT snapshot_items.date) AS appearances,
               MAX(snapshot_items.date) AS latestDate,
               MIN(snapshot_items.rank) AS bestRank
        FROM projects p
        INNER JOIN snapshot_items ON snapshot_items.projectId = p.id
        WHERE :query = ''
           OR p.fullName LIKE '%' || :query || '%'
           OR p.description LIKE '%' || :query || '%'
           OR COALESCE(p.plainSummary, '') LIKE '%' || :query || '%'
        GROUP BY p.id
        ORDER BY latestDate DESC, bestRank ASC, p.stars DESC
        """
    )
    fun observeHistoryProjects(query: String): Flow<List<HistoryProject>>

    @Query(
        """
        SELECT p.*, favorites.favoriteAt AS favoriteAt, COALESCE(notes.tags, '') AS tags
        FROM favorites
        INNER JOIN projects p ON p.fullName = favorites.fullName
        LEFT JOIN notes ON notes.fullName = p.fullName
        ORDER BY favorites.favoriteAt DESC
        """
    )
    fun observeFavoriteProjects(): Flow<List<FavoriteProject>>

    @Query("SELECT fullName FROM favorites ORDER BY favoriteAt DESC")
    fun observeFavoriteNames(): Flow<List<String>>

    @Query(
        """
        SELECT p.id AS id,
               p.fullName AS fullName,
               p.url AS url,
               p.stars AS stars,
               p.language AS language,
               p.description AS description,
               p.plainSummary AS plainSummary,
               p.aiOneLiner AS aiOneLiner,
               p.category AS category,
               notes.text AS noteText,
               notes.tags AS tags,
               notes.updatedAt AS updatedAt
        FROM notes
        INNER JOIN projects p ON p.fullName = notes.fullName
        ORDER BY notes.updatedAt DESC
        """
    )
    fun observeNoteProjects(): Flow<List<NoteProject>>

    @Query("SELECT * FROM projects WHERE fullName = :fullName LIMIT 1")
    suspend fun getProjectByFullName(fullName: String): ProjectEntity?

    @Query("SELECT * FROM notes WHERE fullName = :fullName")
    fun observeNote(fullName: String): Flow<NoteEntity?>
    @Query("SELECT * FROM favorites ORDER BY favoriteAt DESC")
    suspend fun getAllFavorites(): List<FavoriteEntity>

    @Query("DELETE FROM favorites")
    suspend fun deleteAllFavorites()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(favorites: List<FavoriteEntity>)

    @Transaction
    suspend fun replaceFavorites(favorites: List<FavoriteEntity>) {
        deleteAllFavorites()
        insertFavorites(favorites)
    }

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

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotes(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun countNotes(): Int

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>)

    @Transaction
    suspend fun replaceNotes(notes: List<NoteEntity>) {
        deleteAllNotes()
        insertNotes(notes)
    }

    @Upsert
    suspend fun upsertNote(note: NoteEntity)

    @Query("SELECT * FROM notes WHERE fullName = :fullName")
    suspend fun getNote(fullName: String): NoteEntity?

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("DELETE FROM notes WHERE fullName = :fullName")
    suspend fun deleteNote(fullName: String)
}
