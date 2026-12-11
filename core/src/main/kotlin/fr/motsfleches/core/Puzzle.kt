package fr.motsfleches.core

/** Sens d'écriture d'un mot. */
enum class Direction { ACROSS, DOWN }

data class Pos(val row: Int, val col: Int) {
    fun next(direction: Direction, step: Int = 1) = when (direction) {
        Direction.ACROSS -> Pos(row, col + step)
        Direction.DOWN -> Pos(row + step, col)
    }
}

/**
 * Une définition. Elle est écrite dans la case [clueCell] et son mot commence en [start]
 * (case voisine par défaut, ou case décalée pour les flèches coudées).
 */
data class Clue(
    val text: String,
    val clueCell: Pos,
    val start: Pos,
    val direction: Direction,
    val answer: String,
) {
    val cells: List<Pos> get() = answer.indices.map { start.next(direction, it) }
}

sealed interface Cell {
    /** Case de définitions (une ou deux définitions, ou case noire si vide). */
    data class ClueCell(val clues: List<Clue>) : Cell
    /** Case à remplir. */
    data class LetterCell(val solution: Char) : Cell
}

/** Une grille de mots fléchés, immuable. */
class Puzzle(
    val id: String,
    val title: String,
    val difficulty: Int,
    val width: Int,
    val height: Int,
    private val cells: List<List<Cell>>,
    val clues: List<Clue>,
) {
    operator fun get(pos: Pos): Cell? = cells.getOrNull(pos.row)?.getOrNull(pos.col)
    fun isLetter(pos: Pos) = get(pos) is Cell.LetterCell

    val letterPositions: List<Pos> by lazy {
        (0 until height).flatMap { r -> (0 until width).map { c -> Pos(r, c) } }.filter(::isLetter)
    }

    /** Les définitions dont le mot passe par [pos]. */
    fun cluesAt(pos: Pos): List<Clue> = clues.filter { pos in it.cells }

    fun clueAt(pos: Pos, direction: Direction): Clue? =
        cluesAt(pos).firstOrNull { it.direction == direction }

    companion object {
        /** Niveaux de difficulté : 1 = facile … 4 = expert. */
        val DIFFICULTY_LEVELS = 1..4
    }
}
