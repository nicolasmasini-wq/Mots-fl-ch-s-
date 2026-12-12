package fr.motsfleches.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameStateTest {
    private val puzzle = PuzzleParser.parse(javaClass.getResource("/demo-001.json")!!.readText())

    @Test fun `la grille d'exemple est valide`() {
        assertEquals(5, puzzle.width)
        assertEquals(4, puzzle.height)
        assertEquals(
            listOf("SEL", "OTE", "LES", "EST", "SOLE", "ETES", "LEST"),
            puzzle.clues.map { it.answer },
        )
        // Chaque lettre appartient à un mot horizontal et à un mot vertical.
        puzzle.letterPositions.forEach { assertEquals(2, puzzle.cluesAt(it).size) }
    }

    @Test fun `saisir un mot avance le curseur et résout la grille`() {
        var s = GameState(puzzle)
        assertEquals(Pos(1, 1), s.cursor)
        "SOLEETESLEST".forEachIndexed { i, ch ->
            if (i % 4 == 0) s = s.tap(Pos(1 + i / 4, 1)).let { if (it.direction != Direction.ACROSS) it.tap(Pos(1 + i / 4, 1)) else it }
            s = s.type(ch)
        }
        assertTrue(s.isComplete)
        assertTrue(s.isSolved)
        assertTrue(s.errors().isEmpty())
    }

    @Test fun `les accents sont ignorés`() {
        val s = GameState(puzzle).type('é')
        assertEquals('E', s.entries[Pos(1, 1)])
        assertEquals(setOf(Pos(1, 1)), s.errors())
        assertEquals(null, GameState.normalize('1'))
    }

    @Test fun `toucher deux fois la même case change de sens`() {
        val s = GameState(puzzle).tap(Pos(2, 2))
        assertEquals(Direction.ACROSS, s.direction)
        assertEquals(Direction.DOWN, s.tap(Pos(2, 2)).direction)
        assertEquals("OTE", s.tap(Pos(2, 2)).currentClue?.answer)
    }

    @Test fun `toucher une définition sélectionne son mot`() {
        val s = GameState(puzzle).tap(Pos(0, 3))
        assertEquals(Pos(1, 3), s.cursor)
        assertEquals(Direction.DOWN, s.direction)
    }

    @Test fun `effacer revient en arrière`() {
        val s = GameState(puzzle).type('S').type('O')
        assertEquals(Pos(1, 3), s.cursor)
        val b = s.backspace()
        assertEquals(Pos(1, 2), b.cursor)
        assertFalse(b.entries.containsKey(Pos(1, 2)))
    }

    @Test fun `la progression se sauvegarde et se restaure`() {
        val s = GameState(puzzle).type('S').type('X')
        val encoded = s.encodeEntries()
        assertEquals("######SX..#....#....", encoded)
        assertEquals(s.entries, GameState.restore(puzzle, encoded).entries)
    }

    @Test fun `flèche coudée et case à deux définitions`() {
        // La case (0,0) porte plusieurs définitions, dont des flèches coudées qui descendent
        // depuis la ligne 0 (startRow/startCol).
        val p = PuzzleParser.parse(
            """
            {"id":"t","title":"t","grid":["#AB","#CD"],"clues":[
              {"row":0,"col":0,"dir":"ACROSS","text":"x"},
              {"row":0,"col":0,"dir":"DOWN","text":"y","startRow":0,"startCol":1},
              {"row":1,"col":0,"dir":"ACROSS","text":"z"},
              {"row":0,"col":0,"dir":"DOWN","text":"w","startRow":0,"startCol":2}
            ]}
            """.trimIndent(),
        )
        assertEquals(listOf("AB", "AC", "CD", "BD"), p.clues.map { it.answer })
        assertEquals(3, (p[Pos(0, 0)] as Cell.ClueCell).clues.size)
    }

    @Test(expected = PuzzleFormatException::class)
    fun `une lettre orpheline est refusée`() {
        PuzzleParser.parse("""{"id":"t","title":"t","grid":["#AB","CDE"],"clues":[{"row":0,"col":0,"dir":"ACROSS","text":"x"}]}""")
    }

    @Test(expected = PuzzleFormatException::class)
    fun `une difficulté hors de 1 à 4 est refusée`() {
        PuzzleParser.parse("""{"id":"t","title":"t","difficulty":5,"grid":["#AB"],"clues":[{"row":0,"col":0,"dir":"ACROSS","text":"x"}]}""")
    }
}

class HelpersTest {
    private val puzzle = PuzzleParser.parse(javaClass.getResource("/demo-001.json")!!.readText())

    @Test fun `crayon, gomme et aides`() {
        var s = GameState(puzzle).togglePencil().type('S').type('X')
        assertEquals(setOf(Pos(1, 1), Pos(1, 2)), s.pencil)
        s = s.togglePencil().type('L')
        assertEquals(setOf(Pos(1, 1), Pos(1, 2)), s.pencil)
        assertEquals(mapOf(Pos(1, 1) to 'S', Pos(1, 2) to 'X'), s.entries.filterKeys { it in s.pencil })
        assertTrue(s.erasePencil().pencil.isEmpty())
        assertEquals(setOf(Pos(1, 3)), s.erasePencil().entries.keys)
        // Gomme du mot en cours (SOLE).
        assertTrue(s.eraseWord().entries.isEmpty())
        // 1re lettre et mot entier.
        val first = GameState(puzzle).revealFirstLetter()
        assertEquals('S', first.entries[Pos(1, 1)])
        assertEquals(setOf(Pos(1, 1)), first.revealed)
        val word = GameState(puzzle).type('S').revealWord()
        assertEquals("SOLE", (1..4).map { word.entries[Pos(1, it)] }.joinToString(""))
        // La lettre déjà juste ne compte pas comme une aide.
        assertEquals(3, word.revealed.size)
        // Sauvegarde du crayon.
        val back = GameState.restore(puzzle, s.encodeEntries(), 0, "", GameState.encodePositions(s.pencil))
        assertEquals(s.pencil, back.pencil)
    }
}
