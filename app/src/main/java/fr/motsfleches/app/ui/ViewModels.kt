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
import fr.motsfleches.core.Scoring
import fr.motsfleches.app.data.ScoreEntity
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

class PuzzleListViewModel(private val repo: PuzzleRepository, private val handle: SavedStateHandle) : ViewModel() {
    /** Niveau choisi (1 à 4), ou null pour tous les niveaux. Conservé si l'écran est recréé. */
    val level: StateFlow<Int?> = handle.getStateFlow<Int?>(KEY_LEVEL, null)

    fun selectLevel(level: Int?) {
        handle[KEY_LEVEL] = level
    }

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

    /** Génère une grille aléatoire du niveau [level] puis appelle [onReady] avec son identifiant. */
    fun generate(level: Int, onReady: (String) -> Unit) {
        if (_generating.value) return
        _generating.value = true
        viewModelScope.launch {
            try {
                onReady(repo.generate(level))
            } catch (e: GenerationException) {
                _error.value = "La génération a échoué, réessaie."
            } finally {
                _generating.value = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PuzzleListViewModel((this[APPLICATION_KEY] as MotsFlechesApp).repository, createSavedStateHandle())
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
)

@OptIn(FlowPreview::class)
class GameViewModel(private val repo: PuzzleRepository, handle: SavedStateHandle) : ViewModel() {
    private val puzzleId: String = checkNotNull(handle["puzzleId"])
    private val _ui = MutableStateFlow<GameUi?>(null)
    val ui: StateFlow<GameUi?> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            _ui.value = repo.loadGame(puzzleId)?.let { GameUi(it) }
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
            viewModelScope.launch { repo.recordScore(after, result) }
        } else {
            _ui.value = before.copy(game = after, showErrors = false)
        }
    }

    fun tap(pos: Pos) = play { it.tap(pos) }
    fun type(letter: Char) = play { it.type(letter) }
    fun backspace() = play { it.backspace() }
    fun reveal() = play { it.revealCurrent() }
    fun check() = _ui.update { it?.copy(showErrors = true) }
    fun dismissVictory() = _ui.update { it?.copy(victory = null) }

    /** Appelé chaque seconde tant que l'écran de jeu est visible. */
    fun tick() = _ui.update { ui -> if (ui == null || ui.game.isSolved) ui else ui.copy(game = ui.game.tick()) }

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
    fun top(level: Int): Flow<List<ScoreEntity>> = repo.observeTopScores(level)

    companion object {
        val Factory = viewModelFactory {
            initializer { RecordsViewModel((this[APPLICATION_KEY] as MotsFlechesApp).repository) }
        }
    }
}
