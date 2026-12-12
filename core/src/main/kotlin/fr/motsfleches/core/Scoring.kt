package fr.motsfleches.core

/**
 * Score d'une grille terminée.
 *
 * - Base : 1 000 points × niveau.
 * - Compte à rebours : chaque niveau a un temps cible ([targetSeconds]). Chaque seconde gagnée
 *   sur ce temps rapporte 2 points × niveau.
 * - Sanction du dépassement : chaque seconde au-delà du temps cible coûte 2 points × niveau
 *   (le score ne descend pas sous 100 × niveau), et la note est limitée à 2 étoiles.
 * - Aide : chaque lettre révélée coûte 100 points.
 * - Étoiles (la « note » du joueur) :
 *   dans le temps : 3 sans aide, 2 avec au plus 2 aides, 1 au-delà ;
 *   en retard (jusqu'à 1,5 × le temps) : 2 sans aide, 1 sinon ; au-delà : 1.
 */
object Scoring {
    data class Result(val score: Int, val stars: Int, val seconds: Int, val revealed: Int)

    fun targetSeconds(level: Int): Int = when (level) {
        1 -> 7 * 60
        2 -> 10 * 60
        3 -> 15 * 60
        else -> 20 * 60
    }

    /** Secondes restantes au compte à rebours (0 une fois le temps cible dépassé). */
    fun remainingSeconds(state: GameState): Int =
        (targetSeconds(state.puzzle.difficulty) - state.elapsedSeconds).coerceAtLeast(0)

    /** Secondes de retard sur le temps cible (0 si dans le temps). */
    fun overtimeSeconds(state: GameState): Int =
        (state.elapsedSeconds - targetSeconds(state.puzzle.difficulty)).coerceAtLeast(0)

    fun result(state: GameState): Result {
        val level = state.puzzle.difficulty
        val target = targetSeconds(level)
        val seconds = state.elapsedSeconds
        val revealed = state.revealed.size
        val score = (
            1000 * level +
                remainingSeconds(state) * 2 * level -
                overtimeSeconds(state) * 2 * level -
                100 * revealed
            ).coerceAtLeast(100 * level)
        val stars = when {
            seconds <= target -> when {
                revealed == 0 -> 3
                revealed <= 2 -> 2
                else -> 1
            }
            seconds <= target * 3 / 2 -> if (revealed == 0) 2 else 1
            else -> 1
        }
        return Result(score, stars, seconds, revealed)
    }
}
