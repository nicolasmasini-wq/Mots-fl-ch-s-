package fr.motsfleches.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.motsfleches.app.MotsFlechesApp
import fr.motsfleches.app.data.PuzzleRepository
import fr.motsfleches.app.data.PuzzleSummary
import fr.motsfleches.core.GameState
import fr.motsfleches.core.GenerationException
import fr.motsfleches.core.Pos
import fr.motsfleches.core.Cell
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import fr.motsfleches.core.Scoring
import fr.motsfleches.core.Theme
import fr.motsfleches.app.data.ScoreEntity
import fr.motsfleches.app.data.LevelStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import fr.motsfleches.app.data.Progression
import fr.motsfleches.core.Badge
import fr.motsfleches.core.Daily
import fr.motsfleches.core.PuzzleCode
import java.time.LocalDate

class PuzzleListViewModel(
    private val repo: PuzzleRepository,
    private val handle: SavedStateHandle,
    private val gate: fr.motsfleches.app.billing.Gate,
) : ViewModel() {
    /** Niveau choisi (1 à 4), ou null pour tous les niveaux. Conservé si l'écran est recréé. */
    val level: StateFlow<Int?> = handle.getStateFlow<Int?>(KEY_LEVEL, null)

    fun selectLevel(level: Int?) {
        handle[KEY_LEVEL] = level
    }

    /** Dernière partie commencée et pas finie, pour « Continuer ». */
    val lastUnfinished: StateFlow<PuzzleSummary?> = repo.observeLastUnfinished()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val puzzles: StateFlow<List<PuzzleSummary>?> = combine(repo.observeSummaries(), level) { all, lvl ->
        if (lvl == null) all else all.filter { it.difficulty == lvl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Vrai pendant la génération d'une grille (quelques centaines de millisecondes). */
    private val _generating = MutableStateFlow(false)
    val generating: StateFlow<Boolean> = _generating.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    fun dismissError() { _error.value = null }

    init {
        viewModelScope.launch { repo.seedFromAssets() }
    }

    /** Badges, série et grille du jour, recalculés à chaque score enregistré. */
    val progression: StateFlow<Progression?> = repo.observeScores().map { Progression.of(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Thème de la grille du jour (affiché sur la carte). */
    val daily = Daily(LocalDate.now())

    fun openDaily(onReady: (String) -> Unit) = launchOpen(onReady) { repo.openDaily(daily) }

    /** Ouvre la grille d'un code partagé. Renvoie false si le code est invalide. */
    fun openCode(text: String, onReady: (String) -> Unit): Boolean {
        val code = PuzzleCode.parse(text) ?: return false
        launchOpen(onReady) { if (gate.check(code.level, code.theme, code.puzzleId)) repo.openCode(code) else null }
        return true
    }

    private fun launchOpen(onReady: (String) -> Unit, block: suspend () -> String?) {
        if (_generating.value) return
        _generating.value = true
        viewModelScope.launch {
            try {
                block()?.let(onReady)
            } catch (e: GenerationException) {
                _error.value = "La génération a échoué, réessaie."
            } finally {
                _generating.value = false
            }
        }
    }

    /** Génère une grille aléatoire (niveau, thème facultatif) puis appelle [onReady] avec son identifiant. */
    fun generate(level: Int, theme: Theme?, zen: Boolean, onReady: (String) -> Unit) =
        launchOpen(onReady) { if (gate.check(level, theme)) repo.generate(level, theme, zen) else null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as MotsFlechesApp
                PuzzleListViewModel(app.repository, createSavedStateHandle(), app.gate)
            }
        }
        private const val KEY_LEVEL = "level"
    }
}

data class GameUi(
    val game: GameState,
    val showErrors: Boolean = false,
    /** Résultat affiché à la fin de la grille (écran de victoire). */
    val victory: Scoring.Result? = null,
    /** Cases où une lettre fausse vient d'être tapée : en rouge pendant 2 secondes. */
    val flashing: Set<Pos> = emptySet(),
    /** Mode zen : ni chrono ni score. */
    val zen: Boolean = false,
    /** Code de partage de la grille (null pour les anciennes grilles). */
    val code: PuzzleCode? = null,
    /** Badges gagnés avec cette grille (affichés sur l'écran de victoire). */
    val newBadges: List<Badge> = emptyList(),
)

/** Les sons joués pendant la partie (si le son est activé dans les réglages). */
enum class GameSound { KEY, ERROR, WORD, WIN }

@OptIn(FlowPreview::class)
class GameViewModel(private val repo: PuzzleRepository, handle: SavedStateHandle) : ViewModel() {
    private val puzzleId: String = checkNotNull(handle["puzzleId"])
    private val _ui = MutableStateFlow<GameUi?>(null)
    val ui: StateFlow<GameUi?> = _ui.asStateFlow()

    private val _sounds = MutableSharedFlow<GameSound>(extraBufferCapacity = 8)
    val sounds: SharedFlow<GameSound> = _sounds.asSharedFlow()

    init {
        viewModelScope.launch {
            val zen = repo.isZen(puzzleId)
            _ui.value = repo.loadGame(puzzleId)?.let { GameUi(it, zen = zen, code = PuzzleCode.fromPuzzleId(puzzleId)) }
            // Sauvegarde automatique, hors ligne, à chaque modification.
            _ui.filterNotNull().drop(1).debounce(500).collect { repo.saveProgress(it.game) }
        }
    }

    private fun play(action: (GameState) -> GameState) {
        val before = _ui.value ?: return
        if (before.game.isSolved) return
        val after = action(before.game)
        if (after.isSolved) {
            // Grille terminée : score, note et record.
            val result = Scoring.result(after)
            _ui.value = before.copy(game = after, showErrors = false, victory = result)
            // En mode zen, pas de score enregistré.
            if (!before.zen) viewModelScope.launch {
                val had = repo.badges()
                repo.recordScore(after, result)
                val gained = (repo.badges() - had).sortedBy { it.ordinal }
                if (gained.isNotEmpty()) _ui.update { it?.copy(newBadges = gained) }
            }
        } else {
            _ui.value = before.copy(game = after, showErrors = false)
        }
    }

    fun tap(pos: Pos) = play { it.tap(pos) }
    fun type(letter: Char) {
        val before = _ui.value ?: return
        if (before.game.isSolved) return
        val pos = before.game.cursor
        _ui.value = before.copy(flashing = before.flashing - pos)
        play { it.type(letter) }
        val after = _ui.value ?: return
        val typed = after.game.entries[pos] ?: return
        val puzzle = after.game.puzzle
        val solution = (puzzle[pos] as Cell.LetterCell).solution
        when {
            typed != solution -> {
                // Lettre fausse : la case passe au rouge pendant 2 secondes.
                _ui.update { it?.copy(flashing = it.flashing + pos) }
                viewModelScope.launch {
                    delay(2_000)
                    _ui.update { it?.copy(flashing = it.flashing - pos) }
                }
                _sounds.tryEmit(GameSound.ERROR)
            }
            after.victory != null -> _sounds.tryEmit(GameSound.WIN)
            puzzle.cluesAt(pos).any { clue ->
                clue.cells.all { after.game.entries[it] == (puzzle[it] as Cell.LetterCell).solution }
            } -> _sounds.tryEmit(GameSound.WORD)
            else -> _sounds.tryEmit(GameSound.KEY)
        }
    }
    fun backspace() = play { it.backspace() }
    fun reveal() = play { it.revealCurrent() }
    fun revealFirstLetter() = play { it.revealFirstLetter() }
    fun revealWord() = play { it.revealWord() }
    fun eraseWord() = play { it.eraseWord() }
    fun erasePencil() = play { it.erasePencil() }
    fun togglePencil() = _ui.update { it?.copy(game = it.game.togglePencil()) }
    fun check() = _ui.update { it?.copy(showErrors = true) }
    fun dismissVictory() = _ui.update { it?.copy(victory = null) }

    /** Appelé chaque seconde tant que l'écran de jeu est visible. */
    fun tick() = _ui.update { ui -> if (ui == null || ui.zen || ui.game.isSolved) ui else ui.copy(game = ui.game.tick()) }

    override fun onCleared() {
        // Dernière sauvegarde (le debounce a pu ne pas se déclencher).
        _ui.value?.let { repo.saveInBackground(it.game) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                GameViewModel((this[APPLICATION_KEY] as MotsFlechesApp).repository, createSavedStateHandle())
            }
        }
    }
}

class RecordsViewModel(private val repo: PuzzleRepository) : ViewModel() {
    val progression: StateFlow<Progression?> = repo.observeScores().map { Progression.of(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun top(level: Int): Flow<List<ScoreEntity>> = repo.observeTopScores(level)
    val stats: StateFlow<List<LevelStats>> = repo.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory = viewModelFactory {
            initializer { RecordsViewModel((this[APPLICATION_KEY] as MotsFlechesApp).repository) }
        }
    }
}
