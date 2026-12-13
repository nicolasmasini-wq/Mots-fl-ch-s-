package fr.motsfleches.app.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    /** Mode zen : ni chrono ni score. */
    @ColumnInfo(defaultValue = "0") val zen: Boolean = false,
)

/** Progression d'une partie : une lettre ou '.' par case (voir GameState.encodeEntries). */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val puzzleId: String,
    val entries: String,
    val solved: Boolean,
    val updatedAt: Long,
    /** Chrono de la partie, en secondes. */
    val elapsedSeconds: Int = 0,
    /** Cases révélées par l'aide (format GameState.encodePositions). */
    val revealed: String = "",
    /** Note obtenue (0 tant que la grille n'est pas finie, puis 1 à 3 étoiles). */
    val stars: Int = 0,
    /** Cases écrites au crayon (format GameState.encodePositions). */
    @ColumnInfo(defaultValue = "") val pencil: String = "",
)

/** Un score enregistré à la fin d'une grille (records locaux). */
@Entity(tableName = "scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val puzzleId: String,
    val puzzleTitle: String,
    val level: Int,
    val score: Int,
    val stars: Int,
    val seconds: Int,
    val revealed: Int,
    val finishedAt: Long,
)

data class PuzzleSummary(
    val id: String,
    val title: String,
    val difficulty: Int,
    val started: Boolean,
    val solved: Boolean,
    val stars: Int,
    val zen: Boolean,
)

/** Statistiques d'un niveau, calculées à partir des scores enregistrés. */
data class LevelStats(
    val level: Int,
    val finished: Int,
    val avgSeconds: Double,
    val bestSeconds: Int,
    val bestScore: Int,
    val totalStars: Int,
    val totalRevealed: Int,
)

@Dao
interface PuzzleDao {
    @Query(
        """
        SELECT p.id, p.title, p.difficulty,
               (g.puzzleId IS NOT NULL) AS started, COALESCE(g.solved, 0) AS solved,
               COALESCE(g.stars, 0) AS stars, p.zen AS zen
        FROM puzzles p LEFT JOIN progress g ON g.puzzleId = p.id
        ORDER BY p.addedAt DESC, p.id
        """,
    )
    fun observeSummaries(): Flow<List<PuzzleSummary>>

    /** La dernière partie commencée et pas encore finie (pour le bouton « Continuer »). */
    @Query(
        """
        SELECT p.id, p.title, p.difficulty, 1 AS started, 0 AS solved, 0 AS stars, p.zen AS zen
        FROM progress g JOIN puzzles p ON g.puzzleId = p.id
        WHERE g.solved = 0
        ORDER BY g.updatedAt DESC LIMIT 1
        """,
    )
    fun observeLastUnfinished(): Flow<PuzzleSummary?>

    @Query("SELECT * FROM puzzles WHERE id = :id")
    suspend fun get(id: String): PuzzleEntity?

    @Query("SELECT id FROM puzzles")
    suspend fun allIds(): List<String>

    /** Grilles créées depuis [since] (hors grilles du jour), pour la limite gratuite. */
    @Query("SELECT COUNT(*) FROM puzzles WHERE source = 'generated' AND addedAt >= :since AND id NOT LIKE 'daily-%'")
    suspend fun countGeneratedSince(since: Long): Int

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

@Dao
interface ScoreDao {
    @Insert
    suspend fun insert(score: ScoreEntity)

    @Query("SELECT * FROM scores ORDER BY finishedAt")
    fun observeAll(): Flow<List<ScoreEntity>>

    @Query("SELECT * FROM scores ORDER BY finishedAt")
    suspend fun all(): List<ScoreEntity>

    /** Les meilleurs scores d'un niveau. */
    @Query("SELECT * FROM scores WHERE level = :level ORDER BY score DESC, seconds ASC LIMIT :limit")
    fun observeTop(level: Int, limit: Int): Flow<List<ScoreEntity>>

    @Query(
        """
        SELECT level, COUNT(*) AS finished, AVG(seconds) AS avgSeconds, MIN(seconds) AS bestSeconds,
               MAX(score) AS bestScore, SUM(stars) AS totalStars, SUM(revealed) AS totalRevealed
        FROM scores GROUP BY level ORDER BY level
        """,
    )
    fun observeStats(): Flow<List<LevelStats>>
}

@Database(
    entities = [PuzzleEntity::class, ProgressEntity::class, ScoreEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao
    abstract fun progressDao(): ProgressDao
    abstract fun scoreDao(): ScoreDao

    companion object {
        /** v3 : mode zen et lettres au crayon, sans perdre les parties ni les records. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE puzzles ADD COLUMN zen INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE progress ADD COLUMN pencil TEXT NOT NULL DEFAULT ''")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mots-fleches.db")
                // Phase de test : on repart d'une base vide quand le schéma change.
                // À remplacer par de vraies migrations avant la publication sur le Play Store.
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
