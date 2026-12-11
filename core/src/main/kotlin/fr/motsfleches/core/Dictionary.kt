package fr.motsfleches.core

/** Un mot du dictionnaire, son niveau (1 courant … 4 rare) et ses définitions possibles. */
data class WordEntry(val word: String, val level: Int, val clues: List<String>)

/**
 * Dictionnaire du générateur. Format texte, une entrée par ligne, champs séparés par des tabulations :
 *
 *     MOT<TAB>niveau<TAB>définition 1|définition 2
 *
 * Les lignes vides et celles qui commencent par `#` sont ignorées. Les mots sont mis en majuscules
 * sans accents ; un même mot présent deux fois cumule ses définitions.
 */
class Dictionary(entries: List<WordEntry>) {
    val entries: List<WordEntry> = entries
        .groupBy { it.word }
        .map { (word, list) -> WordEntry(word, list.minOf { it.level }, list.flatMap { it.clues }.distinct()) }

    val size get() = entries.size

    companion object {
        /** Le dictionnaire français livré avec le module (resources/…/dictionnaire.tsv). */
        fun loadDefault(): Dictionary = parse(
            Dictionary::class.java.getResourceAsStream("dictionnaire.tsv")!!.bufferedReader().use { it.readText() },
        )

        fun parse(text: String): Dictionary = Dictionary(
            text.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .mapIndexed { i, line ->
                    val parts = line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
                    require(parts.size >= 3) { "Ligne ${i + 1} du dictionnaire invalide : « $line »" }
                    val word = parts[0].mapNotNull { GameState.normalize(it) }.joinToString("")
                    require(word.length >= 2) { "Mot trop court : « $line »" }
                    val level = parts[1].toIntOrNull()?.coerceIn(Puzzle.DIFFICULTY_LEVELS)
                        ?: error("Niveau invalide : « $line »")
                    WordEntry(word, level, parts[2].split('|').map { it.trim() }.filter { it.isNotEmpty() })
                }
                .toList(),
        )
    }
}
