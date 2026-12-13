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

    @Test fun `statistiques du générateur`() {
        for (level in Puzzle.DIFFICULTY_LEVELS) {
            val gen = PuzzleGenerator(dictionary, Random(100L + level))
            var words = 0; var short = 0; var ms = 0L; var maxMs = 0L
            val n = 15
            repeat(n) {
                val t0 = System.nanoTime()
                val p = gen.generate(level)
                val t = (System.nanoTime() - t0) / 1_000_000
                ms += t; maxMs = maxOf(maxMs, t)
                words += p.clues.size; short += p.clues.count { it.answer.length == 2 }
            }
            println("STAT niveau $level : ${words / n} mots/grille, ${100 * short / words} % de mots de 2 lettres, ${ms / n} ms en moyenne, max $maxMs ms")
        }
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
                    assertTrue(c.text in e.clues + e.hardClues)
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

class MysteryAndScoringTest {
    private val dictionary = Dictionary.loadDefault()

    @Test fun `chaque grille générée a un mot mystère cohérent`() {
        for (level in Puzzle.DIFFICULTY_LEVELS) {
            val dto = PuzzleGenerator(dictionary, Random(level.toLong())).generateDto(level, "x", "t")
            val p = PuzzleParser.fromDto(dto)
            val m = p.mystery ?: error("Pas de mot mystère au niveau $level")
            println("Niveau $level : mot mystère ${m.word} (« ${m.hint} »)")
            assertTrue(m.word.length >= 5)
            m.cells.forEachIndexed { i, pos ->
                assertEquals(m.word[i], (p[pos] as Cell.LetterCell).solution)
                assertEquals(i + 1, p.mysteryNumber(pos))
            }
            // Le mot mystère apparaît au fur et à mesure.
            var s = GameState(p)
            assertTrue(s.mysteryLetters.all { it == null })
            s = s.tap(m.cells[0]).revealCurrent()
            assertEquals(m.word[0], s.mysteryLetters[0])
            // Et il survit à la sauvegarde JSON.
            assertEquals(m, PuzzleParser.parse(PuzzleParser.toJson(dto)).mystery)
        }
    }

    @Test fun `score, étoiles et compte à rebours`() {
        val p = PuzzleGenerator(dictionary, Random(3)).generate(2)
        val solved = p.letterPositions.fold(GameState(p)) { s, pos ->
            s.copy(entries = s.entries + (pos to (p[pos] as Cell.LetterCell).solution))
        }
        val fast = solved.copy(elapsedSeconds = 60)
        assertEquals(Scoring.targetSeconds(2) - 60, Scoring.remainingSeconds(fast))
        assertEquals(2000 + (Scoring.targetSeconds(2) - 60) * 4, Scoring.result(fast).score)
        assertEquals(3, Scoring.result(fast).stars)
        val slowWithHelp = solved.copy(elapsedSeconds = 10_000, revealed = p.letterPositions.take(5).toSet())
        assertEquals(200, Scoring.result(slowWithHelp).score) // plancher : 100 × niveau
        assertEquals(1, Scoring.result(slowWithHelp).stars)
        // Sanction : 30 s de retard sans aide → 2000 − 30 × 4 points, et 2 étoiles au plus.
        val late = solved.copy(elapsedSeconds = Scoring.targetSeconds(2) + 30)
        assertEquals(2000 - 30 * 4, Scoring.result(late).score)
        assertEquals(2, Scoring.result(late).stars)
        // Le chrono s'arrête une fois la grille résolue.
        assertEquals(60, fast.tick().elapsedSeconds)
    }

    @Test fun `la progression garde le chrono et les aides`() {
        val p = PuzzleGenerator(dictionary, Random(4)).generate(1)
        val s = GameState(p).revealCurrent().tick().tick()
        val back = GameState.restore(p, s.encodeEntries(), s.elapsedSeconds, GameState.encodePositions(s.revealed))
        assertEquals(2, back.elapsedSeconds)
        assertEquals(s.revealed, back.revealed)
        assertEquals(s.entries, back.entries)
    }
}

class ThemeTest {
    private val dictionary = Dictionary.loadDefault()

    @Test fun `les ligatures sont dépliées`() {
        assertEquals("COEUR", Dictionary.normalizeWord("cœur"))
        val words = dictionary.entries.map { it.word }.toSet()
        assertTrue("OEUF" in words && "COEUR" in words && "SOEUR" in words)
        assertTrue("UF" !in words && "CUR" !in words)
    }

    @Test fun `chaque thème a des mots et donne des grilles thématiques`() {
        for (theme in Theme.entries) {
            assertTrue("Trop peu de mots pour $theme", dictionary.themeSize(theme) >= 60)
            for (level in if (theme == Theme.ADOS) Theme.ADOS_LEVELS else Puzzle.DIFFICULTY_LEVELS) {
                val gen = PuzzleGenerator(dictionary, Random(theme.ordinal * 10L + level))
                val t0 = System.nanoTime()
                val dto = gen.generateDto(level, "t", "t", theme)
                val ms = (System.nanoTime() - t0) / 1_000_000
                val p = PuzzleParser.fromDto(dto)
                val known = dictionary.entries.associateBy { it.word }
                val themed = p.clues.count { known.getValue(it.answer).inTheme(theme) }
                println("THEME ${theme.label} niveau $level ($ms ms) : $themed mots du thème sur ${p.clues.size}, mystère ${p.mystery?.word} (${p.mystery?.hint})")
                assertEquals(theme.name, dto.theme)
                assertTrue("Aucun mot du thème $theme au niveau $level", themed >= 2)
                // Un mot du thème porte sa définition « thème ».
                p.clues.filter { known.getValue(it.answer).inTheme(theme) }.forEach {
                    assertTrue(it.text in known.getValue(it.answer).cluesFor(theme))
                }
            }
        }
    }
}

class SeedTest {
    @Test fun `une même graine donne la même grille`() {
        val d = Dictionary.loadDefault()
        val a = PuzzleGenerator(d, Random(20261212)).generateDto(2, "x", "t", Theme.SPORT)
        val b = PuzzleGenerator(Dictionary.loadDefault(), Random(20261212)).generateDto(2, "x", "t", Theme.SPORT)
        assertEquals(a, b)
    }
}
