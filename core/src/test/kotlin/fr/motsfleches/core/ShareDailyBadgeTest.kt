package fr.motsfleches.core

import java.time.LocalDate
import kotlin.random.Random
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class ShareDailyBadgeTest {
    private val dictionary = Dictionary.loadDefault()

    @Test fun `un code se relit et redonne la même grille`() {
        val rnd = Random(7)
        repeat(50) {
            val code = PuzzleCode.random(rnd.nextInt(1, 5), (listOf(null) + Theme.entries).random(rnd), rnd)
            assertEquals(code, PuzzleCode.parse(code.text))
            assertEquals(code, PuzzleCode.parse(" " + code.text.lowercase().replace("-", " ") + " "))
            assertEquals(code, PuzzleCode.fromPuzzleId(code.puzzleId))
        }
        val code = PuzzleCode(3, Theme.SPORT, 123_456_789)
        println("CODE ${code.text}")
        assertEquals(code.generate(dictionary), code.generate(dictionary))
        assertNull(PuzzleCode.parse("5X-ABCDEF"))
        assertNull(PuzzleCode.parse("21-ABC"))
        assertNull(PuzzleCode.parse("29-ABCDEF"))
    }

    @Test fun `grille du jour stable et différente chaque jour`() {
        val d = LocalDate.of(2026, 12, 12)
        assertEquals(Daily(d).generate(dictionary), Daily(d).generate(dictionary))
        assertNotEquals(Daily(d).code, Daily(d.plusDays(1)).code)
        assertEquals(Daily(d), Daily.fromPuzzleId(Daily(d).puzzleId))
        println("DAILY ${Daily(d).title} ${Daily(d).code}")
        // Une semaine de grilles du jour se génère sans erreur.
        repeat(7) { Daily(d.plusDays(it.toLong())).generate(dictionary) }
    }

    @Test fun `séries`() {
        val today = LocalDate.of(2026, 12, 12)
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3), today.minusDays(10))
        assertEquals(3, Streak.current(days, today))
        assertEquals(4, Streak.current(days + today, today))
        assertEquals(0, Streak.current(setOf(today.minusDays(2)), today))
        assertEquals(3, Streak.best(days))
    }

    @Test fun `badges`() {
        assertTrue(Badge.earned(emptyList(), 0, 0).isEmpty())
        val grids = Theme.entries.map { FinishedGrid(4, 100, 3, 0, it) }
        val b = Badge.earned(grids, 1, 3)
        assertTrue(Badge.PREMIERE in b && Badge.EXPLORATEUR in b && Badge.EXPERT_SANS_AIDE in b && Badge.ECLAIR in b)
        assertTrue(Badge.SERIE3 in b && Badge.SERIE7 !in b && Badge.DIX !in b)
        assertEquals(Theme.CINEMA, Badge.themeOf("x", "🎬 Cinéma n° 12"))
        assertEquals(Theme.GEO, Badge.themeOf(PuzzleCode(1, Theme.GEO, 5).puzzleId, "?"))
    }
}
