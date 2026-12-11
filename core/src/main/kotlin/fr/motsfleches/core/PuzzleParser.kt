package fr.motsfleches.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Format JSON d'une grille (le même pour les grilles embarquées et téléchargées) :
 *
 * ```json
 * {
 *   "id": "demo-001", "title": "Pour commencer", "difficulty": 1,
 *   "grid": ["#####", "#SOLE", "#ETES", "#LEST"],
 *   "clues": [ { "row": 0, "col": 1, "dir": "DOWN", "text": "Assaisonne" } ]
 * }
 * ```
 * `#` = case de définition. Le mot d'une définition commence à la case voisine dans son sens
 * (en dessous pour DOWN, à droite pour ACROSS), sauf si `startRow`/`startCol` sont donnés
 * (flèche coudée). Le mot s'arrête à la prochaine case `#` ou au bord.
 */
@Serializable
data class PuzzleDto(
    val id: String,
    val title: String,
    val difficulty: Int = 1,
    val grid: List<String>,
    val clues: List<ClueDto>,
    val mystery: MysteryDto? = null,
    /** Nom du thème ([Theme]), ou null pour une grille sans thème. */
    val theme: String? = null,
)

/** Mot mystère : `cells` = positions [ligne, colonne] de chaque lettre, dans l'ordre du mot. */
@Serializable
data class MysteryDto(val word: String, val hint: String, val cells: List<List<Int>>)

@Serializable
data class ClueDto(
    val row: Int,
    val col: Int,
    val dir: Direction,
    val text: String,
    val startRow: Int? = null,
    val startCol: Int? = null,
)

class PuzzleFormatException(message: String) : IllegalArgumentException(message)

object PuzzleParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): Puzzle = fromDto(json.decodeFromString(PuzzleDto.serializer(), text))

    fun toJson(dto: PuzzleDto): String = json.encodeToString(PuzzleDto.serializer(), dto)

    fun fromDto(dto: PuzzleDto): Puzzle {
        if (dto.difficulty !in Puzzle.DIFFICULTY_LEVELS) {
            throw PuzzleFormatException("Difficulté ${dto.difficulty} hors de 1 à 4")
        }
        val height = dto.grid.size
        if (height == 0) throw PuzzleFormatException("Grille vide")
        val width = dto.grid.first().length
        if (dto.grid.any { it.length != width }) throw PuzzleFormatException("Lignes de longueurs différentes")
        val grid = dto.grid.map { it.uppercase() }
        fun isLetter(p: Pos) = p.row in 0 until height && p.col in 0 until width && grid[p.row][p.col] != '#'

        val clues = dto.clues.map { c ->
            val cluePos = Pos(c.row, c.col)
            if (isLetter(cluePos) || c.row !in 0 until height || c.col !in 0 until width) {
                throw PuzzleFormatException("La définition « ${c.text} » n'est pas sur une case #")
            }
            val start = if (c.startRow != null && c.startCol != null) Pos(c.startRow, c.startCol)
            else cluePos.next(c.dir)
            if (!isLetter(start)) throw PuzzleFormatException("Le mot de « ${c.text} » ne commence pas sur une lettre")
            val answer = buildString {
                var p = start
                while (isLetter(p)) { append(grid[p.row][p.col]); p = p.next(c.dir) }
            }
            if (answer.length < 2) throw PuzzleFormatException("Mot trop court pour « ${c.text} »")
            Clue(c.text, cluePos, start, c.dir, answer)
        }

        val cells = grid.mapIndexed { r, line ->
            line.mapIndexed { col, ch ->
                if (ch == '#') Cell.ClueCell(clues.filter { it.clueCell == Pos(r, col) })
                else Cell.LetterCell(ch)
            }
        }
        val mystery = dto.mystery?.let { m ->
            val word = m.word.uppercase()
            val positions = m.cells.map { Pos(it[0], it[1]) }
            if (positions.size != word.length || positions.toSet().size != positions.size) {
                throw PuzzleFormatException("Mot mystère mal décrit")
            }
            positions.forEachIndexed { i, p ->
                if (!isLetter(p) || grid[p.row][p.col] != word[i]) {
                    throw PuzzleFormatException("La lettre ${i + 1} du mot mystère ne correspond pas à la grille")
                }
            }
            Mystery(word, m.hint, positions)
        }
        val theme = dto.theme?.let { name -> Theme.entries.firstOrNull { it.name == name } }
        val puzzle = Puzzle(dto.id, dto.title, dto.difficulty, width, height, cells, clues, mystery, theme)
        puzzle.letterPositions.firstOrNull { puzzle.cluesAt(it).isEmpty() }?.let {
            throw PuzzleFormatException("La case (${it.row}, ${it.col}) n'appartient à aucun mot")
        }
        return puzzle
    }
}
