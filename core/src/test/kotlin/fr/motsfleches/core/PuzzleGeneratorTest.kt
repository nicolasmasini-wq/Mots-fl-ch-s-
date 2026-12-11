package fr.motsfleches.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PuzzleGeneratorTest {
    private val dictionary = Dictionary.loadDefault()

    private fun show(p: Puzzle) = (0 until p.height).joinToString("\n") { r ->
        (0 until p.width).joinToString("") { c ->
            when (val cell = p[Pos(r, c)]) { is Cell.LetterCell -> cell.solution.toString(); else -> "·" }
        }
    }

    @Test fun `le dictionnaire se charge`() {
        assertTrue(dictionary.size > 400)
        assertTrue(dictionary.entries.all { e -> e.word.all { it in 'A'..'Z' } && e.clues.isNotEmpty() })
    }

    @Test fun `chaque niveau produit des grilles valides`() {
        for (level in Puzzle.DIFFICULTY_LEVELS) {
            val gen = PuzzleGenerator(dictionary, Random(level * 7L))
            val cfg = PuzzleGenerator.configFor(level)
            repeat(5) { i ->
                val t0 = System.nanoTime()
                val p = gen.generate(level)
                val ms = (System.nanoTime() - t0) / 1_000_000
                if (i == 0) println("Niveau $level (${ms} ms, ${p.clues.size} mots):\n${show(p)}\n")
                assertEquals(level, p.difficulty)
                assertEquals(cfg.width, p.width)
                // Mots uniques, tous dans le dictionnaire, toutes les lettres dans un mot.
                assertEquals(p.clues.size, p.clues.map { it.answer }.toSet().size)
                val known = dictionary.entries.associateBy { it.word }
                p.clues.forEach { c ->
                    val e = known.getValue(c.answer)
                    assertTrue(e.level in cfg.wordLevels)
                    assertTrue(c.text in e.clues)
                }
                assertTrue(GameState(p).puzzle.letterPositions.isNotEmpty())
            }
        }
    }

    @Test fun `une grille générée se relit depuis son JSON`() {
        val dto = PuzzleGenerator(dictionary, Random(1)).generateDto(2, id = "x", title = "t")
        val p = PuzzleParser.parse(PuzzleParser.toJson(dto))
        assertEquals("x", p.id)
        assertEquals(2, p.difficulty)
    }
}
