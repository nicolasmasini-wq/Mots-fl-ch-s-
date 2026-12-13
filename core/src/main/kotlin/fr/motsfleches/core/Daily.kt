package fr.motsfleches.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Grille du jour : la même pour tout le monde, calculée hors ligne à partir de la date.
 * Niveau « Moyen », et le thème change chaque jour (sans thème, puis les 5 thèmes à tour de rôle).
 */
data class Daily(val date: LocalDate) {
    val code: PuzzleCode
        get() {
            val day = date.toEpochDay()
            val themes = DAILY_THEMES
            val theme = themes[Math.floorMod(day, themes.size.toLong()).toInt()]
            // Graine mélangée pour que deux jours voisins ne se ressemblent pas.
            var x = day * -0x61c8864680b583ebL + 0x5DEECE66DL
            x = (x xor (x ushr 31)) * -0x40a7b892e31b1a47L
            val seed = Math.floorMod(x xor (x ushr 29), PuzzleCode.SEED_COUNT)
            return PuzzleCode(LEVEL, theme, seed)
        }

    val puzzleId: String get() = "$ID_PREFIX$date"

    val title: String
        get() = "📅 Grille du jour · " + date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH))

    fun generate(dictionary: Dictionary): PuzzleDto = code.generate(dictionary, id = puzzleId, title = title)

    companion object {
        const val LEVEL = 2

        /** Rotation des thèmes, figée pour que la grille d'un jour ne change jamais d'une version à l'autre. */
        private val DAILY_THEMES = listOf(null, Theme.CINEMA, Theme.SPORT, Theme.GEO, Theme.CUISINE, Theme.CULTURE)
        const val ID_PREFIX = "daily-"

        fun fromPuzzleId(id: String): Daily? =
            if (id.startsWith(ID_PREFIX)) runCatching { Daily(LocalDate.parse(id.removePrefix(ID_PREFIX))) }.getOrNull() else null
    }
}

/** Série de grilles du jour réussies d'affilée. */
object Streak {
    /**
     * Série en cours : jours consécutifs réussis jusqu'à aujourd'hui, ou jusqu'à hier si la
     * grille du jour n'est pas encore faite (la série n'est pas perdue avant minuit).
     */
    fun current(solved: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in solved) today else today.minusDays(1)
        var count = 0
        while (day in solved) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    /** Meilleure série de tous les temps. */
    fun best(solved: Set<LocalDate>): Int {
        var best = 0
        for (d in solved) {
            if (d.minusDays(1) in solved) continue // pas un début de série
            var n = 0
            var day = d
            while (day in solved) { n++; day = day.plusDays(1) }
            best = maxOf(best, n)
        }
        return best
    }
}
