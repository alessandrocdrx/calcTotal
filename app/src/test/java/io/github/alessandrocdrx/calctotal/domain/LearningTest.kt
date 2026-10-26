package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

class LearningTest {
    private val zone = ZoneOffset.UTC
    private val d0 = LocalDate.of(2026, 1, 1)

    private fun ans(f: Fact, day: LocalDate, correct: Boolean, ms: Long = 1500, mode: Mode = Mode.TODAS_ALEATORIAS, minute: Int = 0) =
        AnswerEntity(
            sessionId = 1, timestamp = day.atStartOfDay(zone).toInstant().toEpochMilli() + minute * 60_000L,
            a = f.a, b = f.b, expected = f.answer, given = if (correct) f.answer else 0, correct = correct,
            timeMs = ms, speechStartMs = null, inputMethod = "TECLADO", mode = mode.name, questionIndex = 0,
            isRetry = false, timedOut = false, skipped = false, transcript = null, voiceAttempts = 0, corrections = 0,
        )

    private val f = Fact(7, 8)

    @Test fun `acerto rapido espaca cada vez mais ate dominar`() {
        var m = Memory(f)
        m = Learning.step(m, true, 1200, d0) // primeira vez, rápido: já sabia
        assertEquals(3, m.box); assertEquals(d0.plusDays(3), m.due)
        m = Learning.step(m, true, 1200, d0.plusDays(3))
        assertEquals(4, m.box); assertEquals(d0.plusDays(10), m.due)
        m = Learning.step(m, true, 1200, d0.plusDays(10))
        assertEquals(Stage.DOMINADA, m.stage)
    }

    @Test fun `erro volta para o comeco e para hoje`() {
        var m = Learning.step(Memory(f), true, 1000, d0)
        m = Learning.step(m, false, 1000, d0.plusDays(3))
        assertEquals(1, m.box); assertEquals(d0.plusDays(3), m.due); assertEquals(1, m.lapses)
    }

    @Test fun `lento nunca chega a dominar`() {
        var m = Memory(f)
        var day = d0
        repeat(10) {
            m = Learning.step(m, true, 6000, day)
            day = m.due!!.coerceAtLeast(day.plusDays(1))
        }
        assertTrue(m.box <= 4)
        assertFalse(m.stage == Stage.DOMINADA)
    }

    @Test fun `repetir no mesmo dia nao pula etapas`() {
        var m = Learning.step(Memory(f), true, 1000, d0) // caixa 3, volta em 3 dias
        repeat(5) { m = Learning.step(m, true, 1000, d0) }
        assertEquals(3, m.box)
    }

    @Test fun `conta nova do treino do dia so sobe aos poucos`() {
        var m = Learning.step(Memory(f), true, 800, d0, Mode.TREINO_DO_DIA.name)
        assertEquals(1, m.box)
        m = Learning.step(m, true, 800, d0, Mode.TREINO_DO_DIA.name)
        assertEquals(2, m.box); assertEquals(d0.plusDays(1), m.due)
    }

    @Test fun `diagnostico vale para o par comutativo`() {
        val mem = Learning.replay(listOf(ans(Fact(3, 7), d0, true, 900, Mode.DIAGNOSTICO)), zone)
        assertEquals(4, mem.getValue(Fact(3, 7)).box)
        assertEquals(4, mem.getValue(Fact(7, 3)).box)
        assertTrue(Learning.UNIQUE.size == 55)
    }

    @Test fun `respostas marcadas como nao falei isso nao contam`() {
        val a = ans(f, d0, false).copy(recognitionIssue = true)
        assertEquals(0, Learning.replay(listOf(a), zone).getValue(f).box)
    }

    @Test fun `plano sem historico traz poucas novas, com dica e espacadas`() {
        val mem = Fact.ALL.associateWith { Memory(it) }
        val plan = Learning.dailyPlan(mem, d0, random = Random(1))
        assertEquals(Learning.MAX_NEW, plan.new)
        assertEquals(Learning.MAX_NEW, plan.items.count { it.intro })
        // começa pelas mais fáceis: tabuada do 1
        assertEquals(1, Learning.family(plan.items.first { it.intro }.fact))
        // cada nova aparece 3 vezes (apresentação + perguntas) e a apresentação vem antes
        plan.items.filter { it.intro }.forEach { intro ->
            val same = plan.items.filter { it.fact == intro.fact || it.fact == Learning.partner(intro.fact) }
            assertTrue(same.size >= 3)
            assertTrue(same.first().intro)
        }
    }

    @Test fun `revisoes vencidas vem primeiro e bloqueiam novas quando acumulam`() {
        val mem = Fact.ALL.associateWith { Memory(it) }.toMutableMap()
        Fact.ALL.take(20).forEach { mem[it] = Memory(it, box = 2, due = d0.minusDays(1)) }
        val plan = Learning.dailyPlan(mem, d0, random = Random(2))
        assertEquals(0, plan.new)
        assertEquals(20, plan.due)
        assertTrue(plan.items.all { it.kind == PlanKind.REVISAO || it.kind == PlanKind.REFORCO })
    }

    @Test fun `intercala sem repetir tabuada em sequencia quando possivel`() {
        val items = listOf(Fact(2, 3), Fact(2, 4), Fact(2, 5), Fact(6, 7), Fact(8, 9), Fact(3, 9)).map { PlanItem(it, PlanKind.REVISAO) }
        val out = Shuffle.mix(items, Random(1)) { it.fact }.map { it.fact }
        out.zipWithNext().forEach { (x, y) -> assertFalse("$x seguido de $y", x.a == y.a) }
    }

    @Test fun `ordem de aprendizagem cobre as 55 contas`() {
        assertEquals(55, Learning.LEARNING_ORDER.toSet().size)
        assertEquals(Fact(1, 1), Learning.LEARNING_ORDER.first())
    }

    @Test fun `toda conta tem dica e a dica traz a resposta`() {
        Fact.ALL.forEach { f -> assertTrue("${f.label}: ${Tips.forFact(f)}", Tips.forFact(f).contains(f.answer.toString())) }
    }

    @Test fun `previsao conta atrasadas hoje`() {
        val mem = mapOf(f to Memory(f, box = 2, due = d0.minusDays(2)), Fact(2, 2) to Memory(Fact(2, 2), box = 3, due = d0.plusDays(2)))
        val fc = Learning.forecast(mem, d0, 4)
        assertEquals(listOf(1, 0, 1, 0), fc)
    }

    @Test fun `vizinha e a conta cujo resultado foi respondido`() {
        assertEquals(Fact(6, 9), Learning.neighbor(Fact(7, 8), 54))
        assertEquals(null, Learning.neighbor(Fact(7, 8), 56))
        assertEquals(null, Learning.neighbor(Fact(7, 8), 57)) // 57 não é resultado de nenhuma conta
        assertTrue(Tips.afterMistake(Fact(7, 8), 54).startsWith("Cuidado: 54 é 6 × 9."))
    }

    @Test fun `erro com vizinha poe a vizinha logo depois no treino do dia`() {
        val wrong = ans(f, d0, false).copy(given = 54)
        val mem = Learning.replay(listOf(wrong), zone)
        assertEquals(Fact(6, 9), mem.getValue(f).confusedWith)
        val plan = Learning.dailyPlan(mem, d0, random = Random(3))
        val i = plan.items.indexOfFirst { it.fact == f && it.kind == PlanKind.REVISAO }
        assertTrue(i >= 0)
        assertEquals(PlanItem(Fact(6, 9), PlanKind.CONTRASTE), plan.items[i + 1])
    }

    @Test fun `acertar depois limpa a vizinha`() {
        val mem = Learning.replay(listOf(ans(f, d0, false).copy(given = 54), ans(f, d0, true, minute = 5)), zone)
        assertEquals(null, mem.getValue(f).confusedWith)
    }
}
