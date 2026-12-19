package fr.motsfleches.core

/** Thèmes de grilles. `null` (hors de cette énumération) = sans thème. */
enum class Theme(val label: String, val emoji: String) {
    CINEMA("Cinéma", "🎬"),
    SPORT("Sport", "⚽"),
    GEO("Géographie", "🌍"),
    CUISINE("Cuisine", "🍳"),
    CULTURE("Culture générale", "🎓"),
    // Nouveaux thèmes : toujours à la fin (l'ordre sert aux codes de partage).
    ANIMAUX("Animaux", "🐾"),
    /** Espace Ados : 3 niveaux, vocabulaire du collège et du lycée, sans mots rares ni pièges. */
    ADOS("Ados 13-16 ans", "🎒"),
    MUSIQUE("Musique", "🎵"),
    FRANCE("France et régions", "🇫🇷"),
    NATURE("Nature", "🌿"),
    ;

    companion object {
        /** Niveaux proposés dans l'espace Ados. */
        val ADOS_LEVELS = 1..3
    }
}

/**
 * Un mot du dictionnaire, son niveau (1 courant … 4 rare), ses définitions générales et
 * ses définitions propres à certains thèmes.
 */
data class WordEntry(
    val word: String,
    val level: Int,
    val clues: List<String>,
    val themeClues: Map<Theme, List<String>> = emptyMap(),
    /** Définitions plus subtiles, pour les niveaux Difficile et Expert. */
    val hardClues: List<String> = emptyList(),
) {
    /**
     * Définitions à utiliser pour une grille du thème donné (générales si le mot n'en a pas).
     * Avec [hard], les définitions difficiles passent devant les définitions générales.
     */
    fun cluesFor(theme: Theme?, hard: Boolean = false): List<String> =
        theme?.let { themeClues[it] }?.takeIf { it.isNotEmpty() }
            ?: hardClues.takeIf { hard && it.isNotEmpty() }
            ?: clues

    fun inTheme(theme: Theme?) = theme != null && themeClues.containsKey(theme)
}

/**
 * Dictionnaire du générateur. Deux fichiers texte, champs séparés par des tabulations :
 *
 *     dictionnaire.tsv :  MOT<TAB>niveau<TAB>définition 1|définition 2
 *     themes.tsv       :  THÈME<TAB>MOT<TAB>niveau<TAB>définition 1|définition 2
 *
 * Les lignes vides et celles qui commencent par `#` sont ignorées. Les mots sont mis en majuscules
 * sans accents (Œ → OE) ; un même mot présent plusieurs fois cumule ses définitions.
 */
class Dictionary(entries: List<WordEntry>) {
    val entries: List<WordEntry> = entries
        .groupBy { it.word }
        .map { (word, list) ->
            val themes = list.flatMap { it.themeClues.entries }.groupBy({ it.key }, { it.value })
                .mapValues { (_, v) -> v.flatten().distinct() }
            val hard = list.flatMap { it.hardClues }.distinct()
            WordEntry(
                word,
                list.minOf { it.level },
                list.flatMap { it.clues }.distinct().ifEmpty { hard }.ifEmpty { themes.values.flatten().distinct() },
                themes,
                hard,
            )
        }

    val size get() = entries.size

    fun themeSize(theme: Theme) = entries.count { it.inTheme(theme) }

    companion object {
        /** Le dictionnaire français livré avec le module (resources/…/dictionnaire.tsv + themes.tsv). */
        fun loadDefault(): Dictionary {
            fun read(name: String) =
                Dictionary::class.java.getResourceAsStream(name)!!.bufferedReader().use { it.readText() }
            val hard = parseEntries(read("difficile.tsv")).map { WordEntry(it.word, it.level, emptyList(), hardClues = it.clues) }
            return Dictionary(parseEntries(read("dictionnaire.tsv")) + parseThemeEntries(read("themes.tsv")) + hard)
        }

        fun parse(text: String): Dictionary = Dictionary(parseEntries(text))

        /** Majuscules sans accents, ligatures dépliées : « cœur » → « COEUR ». */
        fun normalizeWord(raw: String): String = raw
            .replace("Œ", "OE").replace("œ", "OE").replace("Æ", "AE").replace("æ", "AE")
            .mapNotNull { GameState.normalize(it) }.joinToString("")

        private fun lines(text: String) = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }

        private fun parseEntries(text: String): List<WordEntry> = lines(text).map { line ->
            val parts = line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
            require(parts.size >= 3) { "Ligne du dictionnaire invalide : « $line »" }
            entry(parts[0], parts[1], parts[2], line)
        }.toList()

        private fun parseThemeEntries(text: String): List<WordEntry> = lines(text).map { line ->
            val parts = line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
            require(parts.size >= 4) { "Ligne de thème invalide : « $line »" }
            val theme = Theme.valueOf(parts[0])
            val e = entry(parts[1], parts[2], parts[3], line)
            WordEntry(e.word, e.level, emptyList(), mapOf(theme to e.clues))
        }.toList()

        private fun entry(rawWord: String, rawLevel: String, rawClues: String, line: String): WordEntry {
            val word = normalizeWord(rawWord)
            require(word.length >= 2) { "Mot trop court : « $line »" }
            val level = rawLevel.toIntOrNull()?.coerceIn(Puzzle.DIFFICULTY_LEVELS)
                ?: error("Niveau invalide : « $line »")
            return WordEntry(word, level, rawClues.split('|').map { it.trim() }.filter { it.isNotEmpty() })
        }
    }
}
