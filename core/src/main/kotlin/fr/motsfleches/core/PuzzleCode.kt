package fr.motsfleches.core

import kotlin.random.Random

/**
 * Code de partage d'une grille, par exemple « 21-K7Q2M9 » :
 * 1er chiffre = niveau (1 à 4), 2e caractère = thème (0 = sans thème, puis 1 à 9, A, B… = ordre de [Theme] dans l'alphabet du code),
 * puis 6 caractères = la graine du générateur. Le même code donne la même grille sur tous les
 * téléphones qui ont la même version de l'appli (même dictionnaire).
 */
data class PuzzleCode(val level: Int, val theme: Theme?, val seed: Long) {
    init {
        require(level in Puzzle.DIFFICULTY_LEVELS) { "Niveau $level hors de 1 à 4" }
        require(seed in 0 until SEED_COUNT) { "Graine hors limites" }
    }

    val text: String
        get() {
            val chars = CharArray(SEED_LENGTH)
            var s = seed
            for (i in SEED_LENGTH - 1 downTo 0) {
                chars[i] = ALPHABET[(s % 32).toInt()]
                s /= 32
            }
            return "$level${ALPHABET[theme?.let { it.ordinal + 1 } ?: 0]}-${String(chars)}"
        }

    /** Identifiant de la grille en base : rejouer un code rouvre la même partie. */
    val puzzleId: String get() = "$ID_PREFIX$text"

    /** Génère la grille de ce code (toujours la même). */
    fun generate(dictionary: Dictionary, id: String = puzzleId, title: String? = null): PuzzleDto =
        PuzzleGenerator(dictionary, Random(seed)).generateDto(level, id = id, title = title ?: defaultTitle(), theme = theme)

    fun defaultTitle(): String = (if (theme == null) "Grille" else "${theme.emoji} ${theme.label}") + " · $text"

    override fun toString() = text

    companion object {
        /** Alphabet sans I, L, O, U pour éviter les confusions à la lecture. */
        private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        private const val SEED_LENGTH = 6
        const val SEED_COUNT = 1L shl 30
        const val ID_PREFIX = "code-"

        fun random(level: Int, theme: Theme?, random: Random = Random.Default) =
            PuzzleCode(level, theme, random.nextLong(SEED_COUNT))

        /** Lit un code tapé par le joueur (espaces, minuscules, O/I/L tolérés). Null s'il est invalide. */
        fun parse(input: String): PuzzleCode? {
            val clean = input.uppercase().filter { it.isLetterOrDigit() }
                .replace('O', '0').replace('I', '1').replace('L', '1')
            if (clean.length != 2 + SEED_LENGTH) return null
            val level = clean[0].digitToIntOrNull() ?: return null
            if (level !in Puzzle.DIFFICULTY_LEVELS) return null
            val themeIndex = ALPHABET.indexOf(clean[1]).takeIf { it >= 0 } ?: return null
            val theme = when (themeIndex) {
                0 -> null
                in 1..Theme.entries.size -> Theme.entries[themeIndex - 1]
                else -> return null
            }
            var seed = 0L
            for (c in clean.substring(2)) {
                val v = ALPHABET.indexOf(c)
                if (v < 0) return null
                seed = seed * 32 + v
            }
            if (theme == Theme.ADOS && level !in Theme.ADOS_LEVELS) return null
            return PuzzleCode(level, theme, seed)
        }

        /** Le code d'une grille d'après son identifiant, s'il en a un (grilles générées depuis la v0.7). */
        fun fromPuzzleId(id: String): PuzzleCode? =
            if (id.startsWith(ID_PREFIX)) parse(id.removePrefix(ID_PREFIX)) else Daily.fromPuzzleId(id)?.code
    }
}
