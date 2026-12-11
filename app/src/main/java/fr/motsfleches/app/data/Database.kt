package fr.motsfleches.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Une grille stockée localement, au format JSON de [fr.motsfleches.core.PuzzleParser]. */
@Entity(tableName = "puzzles")
data class PuzzleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val difficulty: Int,
    val json: String,
    /** "asset" (embarquée dans l'appli) ou "remote" (téléchargée). */
    val source: String,
    val addedAt: Long,
)

/** Progression d'une partie : une lettre ou '.' par case (voir GameState.encodeEntries). */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val puzzleId: String,
    val entries: String,
    val solved: Boolean,
    val updatedAt: Long,
)

data class PuzzleSummary(
    val id: String,
    val title: String,
    val difficulty: Int,
    val started: Boolean,
    val solved: Boolean,
)

@Dao
interface PuzzleDao {
    @Query(
        """
        SELECT p.id, p.title, p.difficulty,
               (g.puzzleId IS NOT NULL) AS started, COALESCE(g.solved, 0) AS solved
        FROM puzzles p LEFT JOIN progress g ON g.puzzleId = p.id
        ORDER BY p.addedAt, p.id
        """,
    )
    fun observeSummaries(): Flow<List<PuzzleSummary>>

    @Query("SELECT * FROM puzzles WHERE id = :id")
    suspend fun get(id: String): PuzzleEntity?

    @Query("SELECT id FROM puzzles")
    suspend fun allIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(puzzles: List<PuzzleEntity>)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress WHERE puzzleId = :id")
    suspend fun get(id: String): ProgressEntity?

    @Upsert
    suspend fun save(progress: ProgressEntity)
}

@Database(entities = [PuzzleEntity::class, ProgressEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao
    abstract fun progressDao(): ProgressDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mots-fleches.db").build()
    }
}
