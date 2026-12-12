package fr.motsfleches.core

/** Une grille terminée, telle que les badges la voient. */
data class FinishedGrid(
    val level: Int,
    val seconds: Int,
    val stars: Int,
    val revealed: Int,
    val theme: Theme?,
)

enum class Badge(val emoji: String, val label: String, val description: String) {
    PREMIERE("🐣", "Premiers pas", "Terminer une grille"),
    DIX("📚", "Habitué", "Terminer 10 grilles"),
    CINQUANTE("🏅", "Passionné", "Terminer 50 grilles"),
    CENT("👑", "Légende", "Terminer 100 grilles"),
    SANS_AIDE("🧠", "Sans filet", "Finir une grille sans aide"),
    PARFAIT("🌟", "Parfait", "Obtenir 3 étoiles 10 fois"),
    ECLAIR("⚡", "Éclair", "Finir une grille en moins de la moitié du temps"),
    EXPERT("🎯", "Expert", "Terminer une grille Expert"),
    EXPERT_SANS_AIDE("💎", "Maître", "Terminer une grille Expert sans aide"),
    EXPLORATEUR("🧭", "Explorateur", "Finir une grille de chaque thème"),
    JOUR("📅", "Fidèle", "Réussir une grille du jour"),
    SERIE3("🔥", "En feu", "Série de 3 jours"),
    SERIE7("🚀", "Semaine parfaite", "Série de 7 jours"),
    SERIE30("🏆", "Inarrêtable", "Série de 30 jours"),
    ;

    companion object {
        /** Badges obtenus d'après les grilles terminées et la meilleure série de grilles du jour. */
        fun earned(grids: List<FinishedGrid>, dailySolved: Int, bestStreak: Int): Set<Badge> = buildSet {
            val n = grids.size
            if (n >= 1) add(PREMIERE)
            if (n >= 10) add(DIX)
            if (n >= 50) add(CINQUANTE)
            if (n >= 100) add(CENT)
            if (grids.any { it.revealed == 0 }) add(SANS_AIDE)
            if (grids.count { it.stars == 3 } >= 10) add(PARFAIT)
            if (grids.any { it.seconds * 2 <= Scoring.targetSeconds(it.level) }) add(ECLAIR)
            if (grids.any { it.level == 4 }) add(EXPERT)
            if (grids.any { it.level == 4 && it.revealed == 0 }) add(EXPERT_SANS_AIDE)
            if (grids.mapNotNull { it.theme }.toSet().size == Theme.entries.size) add(EXPLORATEUR)
            if (dailySolved >= 1) add(JOUR)
            if (bestStreak >= 3) add(SERIE3)
            if (bestStreak >= 7) add(SERIE7)
            if (bestStreak >= 30) add(SERIE30)
        }

        /** Thème d'une grille d'après son titre (« 🎬 Cinéma · ... ») ou son code. */
        fun themeOf(puzzleId: String, title: String): Theme? =
            PuzzleCode.fromPuzzleId(puzzleId)?.theme ?: Theme.entries.firstOrNull { title.startsWith(it.emoji) }
    }
}
