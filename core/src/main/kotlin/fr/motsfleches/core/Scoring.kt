package fr.motsfleches.core

/**
 * Score d'une grille terminée.
 *
 * - Base : 1 000 points × niveau.
 * - Compte à rebours : chaque niveau a un temps cible ([targetSeconds]). Chaque seconde gagnée
 *   sur ce temps rapporte 2 points × niveau.
 * - Aide : chaque lettre révélée coûte 100 points.
 * - Étoiles (la « note » du joueur) : 3 sans aide et dans le temps, 2 avec au plus 2 aides
 *   ou dans 1,5 × le temps, 1 sinon.
 */
object Scoring {
    data class Result(val score: Int, val stars: Int, val seconds: Int, val revealed: Int)

    fun targetSeconds(level: Int): Int = when (level) {
        1 -> 4 * 60
        2 -> 7 * 60
        3 -> 10 * 60
        else -> 14 * 60
    }

    /** Secondes restantes au compte à rebours (0 une fois le temps cible dépassé). */
    fun remainingSeconds(state: GameState): Int =
        (targetSeconds(state.puzzle.difficulty) - state.elapsedSeconds).coerceAtLeast(0)

    fun result(state: GameState): Result {
        val level = state.puzzle.difficulty
        val target = targetSeconds(level)
        val seconds = state.elapsedSeconds
        val revealed = state.revealed.size
        val score = (1000 * level + remainingSeconds(state) * 2 * level - 100 * revealed).coerceAtLeast(0)
        val stars = when {
            revealed == 0 && seconds <= target -> 3
            revealed <= 2 || seconds <= target * 3 / 2 -> 2
            else -> 1
        }
        return Result(score, stars, seconds, revealed)
    }
}
