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

    @Test fun tempoTipicoNaoEDistorcidoPorUmaRespostaDemorada() {
        // 9 respostas de 2 s e uma de 60 s (a criança se distraiu): a média engana, a mediana não
        val list = (0 until 10).map { ans(2, 3, 6, if (it == 9) 60_000 else 2_000, it.toLong()) }
        val all = StatsCalculator.compute(list, emptyList(), ZoneOffset.UTC, LocalDate.of(1970, 1, 1))
        val t = all.tables[1]
        assertEquals(2_000, t.medianTimeMs)
        assertTrue(t.avgTimeMs > 7_000)
        assertTrue(t.reliable)
        assertTrue(!all.tables[2].reliable)
    }

    @Test fun retencaoContaSoRevisoesEmOutroDia() {
        // dia 0: aprende (repetir no mesmo dia não é revisão); dia 1: ainda não venceu, não conta;
        // dia 3: venceu e lembrou; dia 10: venceu e esqueceu
        val list = listOf(
            ans(6, 7, 42, 2000, 1), ans(6, 7, 42, 2000, 2),
            ans(6, 7, 42, 2000, day + 1),
            ans(6, 7, 42, 2000, 3 * day + 1),
            ans(6, 7, 40, 2000, 10 * day + 1),
        )
        val all = StatsCalculator.compute(list, emptyList(), ZoneOffset.UTC, LocalDate.of(1970, 1, 12))
        assertEquals(2, all.retention.attempts)
        assertEquals(1, all.retention.correct)
    }

    @Test fun dominadasPorDiaEProjecao() {
        val today = LocalDate.of(2026, 3, 20)
        // nada dominado: sem estimativa
        assertEquals(null, StatsCalculator.daysToMasterAll(listOf(today.minusDays(5) to 0, today to 0), today))
        // 20 dominadas em 10 dias de histórico: faltam 80 -> 40 dias
        assertEquals(40, StatsCalculator.daysToMasterAll(listOf(today.minusDays(9) to 0, today to 20), today))
        // histórico longo: só as últimas 2 semanas contam (de 30 para 44 = 1 por dia; faltam 56)
        assertEquals(56, StatsCalculator.daysToMasterAll(listOf(today.minusDays(40) to 10, today.minusDays(14) to 30, today to 44), today))
        assertEquals(0, StatsCalculator.daysToMasterAll(listOf(today to 100), today))
        // a curva é registrada por dia treinado e as tabuadas usam a mesma definição de "dominada"
        val list = (0 until 6).map { ans(2, 2, 4, 1000, it * day * 8) }
        val all = StatsCalculator.compute(list, emptyList(), ZoneOffset.UTC, LocalDate.of(1970, 3, 1))
        assertEquals(6, all.masteredByDay.size)
        assertEquals(all.overview.mastered, all.masteredByDay.last().second)
        assertEquals(all.overview.mastered, all.tables.sumOf { it.mastered })
    }
}
