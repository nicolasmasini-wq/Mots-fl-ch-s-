package fr.motsfleches.core

/**
 * État d'une partie : lettres saisies, case sélectionnée et sens de saisie.
 * Immuable : chaque action renvoie un nouvel état (facile à exposer dans un StateFlow).
 */
data class GameState(
    val puzzle: Puzzle,
    val entries: Map<Pos, Char> = emptyMap(),
    val cursor: Pos = puzzle.letterPositions.first(),
    val direction: Direction = Direction.ACROSS,
    val revealed: Set<Pos> = emptySet(),
) {
    val currentClue: Clue?
        get() = puzzle.clueAt(cursor, direction) ?: puzzle.cluesAt(cursor).firstOrNull()

    val isComplete: Boolean get() = puzzle.letterPositions.all { entries[it] != null }

    val isSolved: Boolean
        get() = puzzle.letterPositions.all { entries[it] == (puzzle[it] as Cell.LetterCell).solution }

    /** Cases remplies avec une mauvaise lettre. */
    fun errors(): Set<Pos> = entries.filter { (p, ch) ->
        (puzzle[p] as? Cell.LetterCell)?.solution != ch
    }.keys

    /** Touche une case : la sélectionne, ou change de sens si elle l'était déjà. */
    fun tap(pos: Pos): GameState {
        if (!puzzle.isLetter(pos)) {
            // Toucher une case de définition sélectionne le début du premier mot qu'elle définit.
            val clue = (puzzle[pos] as? Cell.ClueCell)?.clues?.firstOrNull() ?: return this
            return copy(cursor = clue.start, direction = clue.direction)
        }
        if (pos == cursor) {
            val other = if (direction == Direction.ACROSS) Direction.DOWN else Direction.ACROSS
            return if (puzzle.clueAt(pos, other) != null) copy(direction = other) else this
        }
        val dir = if (puzzle.clueAt(pos, direction) != null) direction
        else puzzle.cluesAt(pos).first().direction
        return copy(cursor = pos, direction = dir)
    }

    fun type(letter: Char): GameState {
        val ch = normalize(letter) ?: return this
        val next = cursor.next(direction)
        return copy(
            entries = entries + (cursor to ch),
            cursor = if (puzzle.isLetter(next)) next else cursor,
        )
    }

    fun backspace(): GameState {
        if (entries[cursor] != null) return copy(entries = entries - cursor)
        val prev = cursor.next(direction, -1)
        return if (puzzle.isLetter(prev)) copy(entries = entries - prev, cursor = prev) else this
    }

    /** Révèle la lettre de la case sélectionnée (aide). */
    fun revealCurrent(): GameState {
        val sol = (puzzle[cursor] as Cell.LetterCell).solution
        return copy(entries = entries + (cursor to sol), revealed = revealed + cursor)
    }

    /** Sérialisation compacte de la progression : une lettre ou '.' par case, ligne par ligne. */
    fun encodeEntries(): String = buildString {
        for (r in 0 until puzzle.height) for (c in 0 until puzzle.width) {
            val p = Pos(r, c)
            append(if (puzzle.isLetter(p)) entries[p] ?: '.' else '#')
        }
    }

    companion object {
        fun restore(puzzle: Puzzle, encoded: String?): GameState {
            if (encoded == null || encoded.length != puzzle.width * puzzle.height) return GameState(puzzle)
            val entries = buildMap {
                encoded.forEachIndexed { i, ch ->
                    val p = Pos(i / puzzle.width, i % puzzle.width)
                    if (ch.isLetter() && puzzle.isLetter(p)) put(p, ch)
                }
            }
            return GameState(puzzle, entries)
        }

        /** Majuscule sans accent : É → E, Ç → C… (les mots fléchés s'écrivent sans accents). */
        fun normalize(letter: Char): Char? {
            val base = java.text.Normalizer.normalize(letter.toString(), java.text.Normalizer.Form.NFD)
                .firstOrNull() ?: return null
            val up = base.uppercaseChar()
            return if (up in 'A'..'Z') up else null
        }
    }
}
