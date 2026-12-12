package fr.motsfleches.app.data

import fr.motsfleches.core.Badge
import fr.motsfleches.core.Daily
import fr.motsfleches.core.FinishedGrid
import fr.motsfleches.core.Streak
import java.time.LocalDate

/** Badges et séries, calculés à partir des scores enregistrés (rien d'autre à stocker). */
data class Progression(
    val badges: Set<Badge>,
    val dailyDone: Set<LocalDate>,
    val currentStreak: Int,
    val bestStreak: Int,
    /** Score de la grille du jour d'aujourd'hui, si elle est faite. */
    val today: ScoreEntity?,
) {
    companion object {
        fun of(scores: List<ScoreEntity>, today: LocalDate = LocalDate.now()): Progression {
            val daily = scores.mapNotNull { s -> Daily.fromPuzzleId(s.puzzleId)?.let { it.date to s } }
            val days = daily.map { it.first }.toSet()
            val best = Streak.best(days)
            val grids = scores.map {
                FinishedGrid(it.level, it.seconds, it.stars, it.revealed, Badge.themeOf(it.puzzleId, it.puzzleTitle))
            }
            return Progression(
                badges = Badge.earned(grids, days.size, best),
                dailyDone = days,
                currentStreak = Streak.current(days, today),
                bestStreak = best,
                today = daily.firstOrNull { it.first == today }?.second,
            )
        }
    }
}
