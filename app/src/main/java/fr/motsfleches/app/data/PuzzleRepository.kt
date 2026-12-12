package fr.motsfleches.app.data

import android.content.Context
import fr.motsfleches.app.sync.RemoteCatalog
import fr.motsfleches.core.Dictionary
import fr.motsfleches.core.GameState
import fr.motsfleches.core.PuzzleGenerator
import fr.motsfleches.core.Puzzle
import fr.motsfleches.core.PuzzleParser
import fr.motsfleches.core.Scoring
import fr.motsfleches.core.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Point d'accès unique aux grilles. L'interface ne lit jamais le réseau : elle lit la base Room,
 * que l'on remplit depuis les assets (hors ligne) et depuis le serveur (en ligne).
 */
class PuzzleRepository(
    private val context: Context,
    private val puzzleDao: PuzzleDao,
    private val progressDao: ProgressDao,
    private val scoreDao: ScoreDao,
    private val remote: RemoteCatalog,
) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seedMutex = Mutex()
    private var seeded = false

    /** Dictionnaire du générateur, chargé une seule fois (à la première génération). */
    private val generator by lazy { PuzzleGenerator(Dictionary.loadDefault()) }

    /**
     * Génère une grille aléatoire du niveau demandé, entièrement hors ligne, l'enregistre
     * et renvoie son identifiant.
     */
    suspend fun generate(level: Int, theme: Theme? = null, zen: Boolean = false): String {
        val now = System.currentTimeMillis()
        val number = now % 100_000
        val title = if (theme == null) "Grille aléatoire n° $number" else "${theme.emoji} ${theme.label} n° $number"
        val dto = withContext(Dispatchers.Default) {
            generator.generateDto(level, id = "gen-$level-$now", title = title, theme = theme)
        }
        withContext(Dispatchers.IO) {
            puzzleDao.insertAll(listOf(PuzzleEntity(dto.id, dto.title, level, PuzzleParser.toJson(dto), "generated", now, zen)))
        }
        return dto.id
    }

    fun observeSummaries(): Flow<List<PuzzleSummary>> = puzzleDao.observeSummaries()

    /** Copie en base les grilles de assets/puzzles (sans écraser celles déjà présentes). */
    suspend fun seedFromAssets() = seedMutex.withLock {
        if (seeded) return@withLock
        withContext(Dispatchers.IO) {
            val files = context.assets.list("puzzles").orEmpty().filter { it.endsWith(".json") }.sorted()
            val now = System.currentTimeMillis()
            val entities = files.mapIndexed { i, name ->
                val json = context.assets.open("puzzles/$name").bufferedReader().use { it.readText() }
                val p = PuzzleParser.parse(json)
                PuzzleEntity(p.id, p.title, p.difficulty, json, "asset", now + i)
            }
            puzzleDao.insertAll(entities)
        }
        seeded = true
    }

    /** Télécharge les grilles du serveur absentes en local. Renvoie le nombre de grilles ajoutées. */
    suspend fun syncFromServer(): Int = withContext(Dispatchers.IO) {
        if (!remote.isConfigured) return@withContext 0
        seedFromAssets()
        val known = puzzleDao.allIds().toSet()
        val missing = remote.fetchIndex().filter { it.id !in known }
        val now = System.currentTimeMillis()
        val downloaded = missing.mapIndexedNotNull { i, entry ->
            val json = remote.download(entry)
            // Une grille invalide est ignorée plutôt que de casser la synchro.
            val p = runCatching { PuzzleParser.parse(json) }.getOrNull() ?: return@mapIndexedNotNull null
            PuzzleEntity(p.id, p.title, p.difficulty, json, "remote", now + i)
        }
        puzzleDao.insertAll(downloaded)
        downloaded.size
    }

    suspend fun loadGame(id: String): GameState? = withContext(Dispatchers.IO) {
        val entity = puzzleDao.get(id) ?: return@withContext null
        val puzzle: Puzzle = PuzzleParser.parse(entity.json)
        val progress = progressDao.get(id)
        GameState.restore(puzzle, progress?.entries, progress?.elapsedSeconds ?: 0, progress?.revealed, progress?.pencil)
    }

    suspend fun isZen(id: String): Boolean = withContext(Dispatchers.IO) { puzzleDao.get(id)?.zen ?: false }

    fun observeLastUnfinished(): Flow<PuzzleSummary?> = puzzleDao.observeLastUnfinished()

    fun observeStats(): Flow<List<LevelStats>> = scoreDao.observeStats()

    fun observeTopScores(level: Int): Flow<List<ScoreEntity>> = scoreDao.observeTop(level, 10)

    /** Enregistre le score d'une grille qui vient d'être terminée. */
    suspend fun recordScore(state: GameState, result: Scoring.Result) = withContext(Dispatchers.IO) {
        scoreDao.insert(
            ScoreEntity(
                puzzleId = state.puzzle.id,
                puzzleTitle = state.puzzle.title,
                level = state.puzzle.difficulty,
                score = result.score,
                stars = result.stars,
                seconds = result.seconds,
                revealed = result.revealed,
                finishedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun saveProgress(state: GameState) = withContext(Dispatchers.IO) {
        progressDao.save(
            ProgressEntity(
                puzzleId = state.puzzle.id,
                entries = state.encodeEntries(),
                solved = state.isSolved,
                updatedAt = System.currentTimeMillis(),
                elapsedSeconds = state.elapsedSeconds,
                revealed = GameState.encodePositions(state.revealed),
                pencil = GameState.encodePositions(state.pencil),
                stars = if (state.isSolved) Scoring.result(state).stars else 0,
            ),
        )
    }

    /** Sauvegarde qui survit à la fermeture de l'écran (appelée depuis onCleared). */
    fun saveInBackground(state: GameState) {
        appScope.launch { saveProgress(state) }
    }
}
