package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class StatsCalculatorTest {
    private val day = 86_400_000L

    private fun ans(a: Int, b: Int, given: Int, time: Long, ts: Long, issue: Boolean = false) = AnswerEntity(
        sessionId = 1, timestamp = ts, a = a, b = b, expected = a * b, given = given, correct = given == a * b,
        timeMs = time, inputMethod = "TECLADO", mode = "CRESCENTE", questionIndex = 0, recognitionIssue = issue,
    )

    @Test fun factStatsBasics() {
        val list = listOf(
            ans(7, 8, 54, 4000, 1),
            ans(7, 8, 56, 3000, 2),
            ans(7, 8, 56, 2000, 3),
            ans(7, 8, 12, 9000, 4, issue = true), // ignorada
        )
        val s = StatsCalculator.factStats(list).getValue(Fact(7, 8))
        assertEquals(3, s.attempts)
        assertEquals(2, s.correct)
        assertEquals(2500, s.avgTimeMs)
        assertEquals(2000, s.bestTimeMs)
        assertEquals(2, s.currentStreak)
        assertEquals(mapOf(54 to 1), s.wrongAnswers)
    }

    @Test fun dayStreaks() {
        val today = LocalDate.of(2026, 10, 14)
        val dates = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(5), today.minusDays(6))
        assertEquals(3 to 3, StatsCalculator.dayStreaks(dates, today))
        assertEquals(2 to 2, StatsCalculator.dayStreaks(dates - today, today)) // ontem ainda conta
        assertEquals(0 to 0, StatsCalculator.dayStreaks(emptySet(), today))
    }

    @Test fun weakestComesFirst() {
        val list = buildList {
            repeat(5) { add(ans(2, 2, 4, 1000, it.toLong())) }
            repeat(5) { add(ans(7, 8, if (it < 3) 54 else 56, 5000, 10L + it)) }
        }
        val all = StatsCalculator.compute(list, emptyList(), ZoneOffset.UTC, LocalDate.of(1970, 1, 1))
        assertEquals(Fact(7, 8), all.weakest.first().fact)
        assertEquals(Fact(2, 2), all.strongest.first().fact)
        assertEquals(Mastery.DOMINADO, all.facts.getValue(Fact(2, 2)).mastery)
        assertTrue(all.insights.isNotEmpty())
        assertEquals(1, all.confusions.size)
        assertEquals(54, all.confusions.first().given)
        assertEquals(1, all.days.size)
        assertTrue(day > 0)
    }
}
