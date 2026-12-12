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
    /** Temps de jeu en secondes (le chrono s'arrête quand la grille est résolue). */
    val elapsedSeconds: Int = 0,
    /** Cases écrites « au crayon » (lettre incertaine), affichées en gris. */
    val pencil: Set<Pos> = emptySet(),
    /** Mode crayon actif : les lettres tapées sont marquées comme incertaines. */
    val pencilMode: Boolean = false,
) {
    /** Lettres du mot mystère trouvées jusqu'ici (null = case encore vide ou fausse). */
    val mysteryLetters: List<Char?>
        get() = puzzle.mystery?.cells?.map { p ->
            entries[p]?.takeIf { it == (puzzle[p] as Cell.LetterCell).solution }
        }.orEmpty()

    /** Une seconde de plus au chrono. */
    fun tick(): GameState = if (isSolved) this else copy(elapsedSeconds = elapsedSeconds + 1)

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
            pencil = if (pencilMode && cursor !in revealed) pencil + cursor else pencil - cursor,
            cursor = if (puzzle.isLetter(next)) next else cursor,
        )
    }

    fun backspace(): GameState {
        if (entries[cursor] != null) return copy(entries = entries - cursor, pencil = pencil - cursor)
        val prev = cursor.next(direction, -1)
        return if (puzzle.isLetter(prev)) copy(entries = entries - prev, pencil = pencil - prev, cursor = prev) else this
    }

    fun togglePencil(): GameState = copy(pencilMode = !pencilMode)

    /** Gomme : efface le mot en cours (sauf les lettres révélées par l'aide). */
    fun eraseWord(): GameState {
        val cells = currentClue?.cells.orEmpty().filter { it !in revealed }.toSet()
        return copy(entries = entries - cells, pencil = pencil - cells, cursor = currentClue?.start ?: cursor)
    }

    /** Gomme : efface toutes les lettres au crayon. */
    fun erasePencil(): GameState = copy(entries = entries - pencil, pencil = emptySet())

    private fun reveal(cells: Collection<Pos>): GameState = copy(
        entries = entries + cells.associateWith { (puzzle[it] as Cell.LetterCell).solution },
        revealed = revealed + cells.filter { entries[it] != (puzzle[it] as Cell.LetterCell).solution },
        pencil = pencil - cells.toSet(),
    )

    /** Aide : révèle la première lettre du mot en cours. */
    fun revealFirstLetter(): GameState = currentClue?.let { reveal(listOf(it.start)) } ?: this

    /** Aide : révèle tout le mot en cours (chaque lettre corrigée compte comme une aide). */
    fun revealWord(): GameState = currentClue?.let { reveal(it.cells) } ?: this

    /** Révèle la lettre de la case sélectionnée (aide). */
    fun revealCurrent(): GameState = reveal(listOf(cursor))

    /** Sérialisation compacte de la progression : une lettre ou '.' par case, ligne par ligne. */
    fun encodeEntries(): String = buildString {
        for (r in 0 until puzzle.height) for (c in 0 until puzzle.width) {
            val p = Pos(r, c)
            append(if (puzzle.isLetter(p)) entries[p] ?: '.' else '#')
        }
    }

    companion object {
        fun restore(
            puzzle: Puzzle,
            encoded: String?,
            elapsedSeconds: Int = 0,
            revealed: String? = null,
            pencil: String? = null,
        ): GameState {
            if (encoded == null || encoded.length != puzzle.width * puzzle.height) return GameState(puzzle)
            val revealedSet = decodePositions(revealed).filter(puzzle::isLetter).toSet()
            val entries = buildMap {
                encoded.forEachIndexed { i, ch ->
                    val p = Pos(i / puzzle.width, i % puzzle.width)
                    if (ch.isLetter() && puzzle.isLetter(p)) put(p, ch)
                }
            }
            val pencilSet = decodePositions(pencil).filter { it in entries }.toSet()
            return GameState(puzzle, entries, revealed = revealedSet, elapsedSeconds = elapsedSeconds, pencil = pencilSet)
        }

        /** "r,c;r,c;…" ⇄ positions (pour sauvegarder les lettres révélées). */
        fun encodePositions(positions: Set<Pos>): String = positions.joinToString(";") { "${it.row},${it.col}" }

        fun decodePositions(text: String?): List<Pos> = text.orEmpty().split(';').mapNotNull { part ->
            val (r, c) = part.split(',').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 } ?: return@mapNotNull null
            Pos(r, c)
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
