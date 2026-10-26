package io.github.alessandrocdrx.calctotal.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShuffleTest {
    private fun shares(x: Fact, y: Fact) = x.a == y.a || x.a == y.b || x.b == y.a || x.b == y.b

    /** Quantas vezes duas contas seguidas repetem tabuada, conta ou resultado. */
    private fun clumps(q: List<Fact>) = q.zipWithNext().count { (x, y) -> shares(x, y) || x.answer == y.answer }

    private fun gen(config: TrainingConfig, seed: Int, recent: List<Fact> = emptyList(), stats: Map<Fact, FactStats> = emptyMap()) =
        QuestionGenerator.generate(config, stats, random = Random(seed), recent = recent)

    @Test fun `todas aleatorias nao junta tabuada nem resultado em seguida`() {
        repeat(30) { seed ->
            val q = gen(TrainingConfig(mode = Mode.TODAS_ALEATORIAS, questionCount = 0), seed)
            assertEquals(100, q.distinct().size)
            assertTrue("seed $seed: ${clumps(q)} grudadas", clumps(q) <= 3)
        }
    }

    @Test fun `cada sessao comeca diferente`() {
        val firsts = (0 until 200).map { gen(TrainingConfig(mode = Mode.TODAS_ALEATORIAS, questionCount = 20), it).first() }
        assertTrue("só ${firsts.distinct().size} começos diferentes", firsts.distinct().size >= 60)
    }

    @Test fun `jogar de novo nao comeca igual e traz outras contas`() {
        val config = TrainingConfig(mode = Mode.TODAS_ALEATORIAS, questionCount = 20)
        repeat(20) { seed ->
            val first = gen(config, seed)
            val again = gen(config, seed + 1000, recent = first)
            assertTrue(again.intersect(first.toSet()).isEmpty())
            assertTrue(again.take(Shuffle.OPENING).intersect(first.take(Shuffle.OPENING).toSet()).isEmpty())
        }
    }

    @Test fun `jogar de novo sem limite muda a abertura`() {
        listOf(Mode.TODAS_ALEATORIAS, Mode.DIAGNOSTICO, Mode.TREINO_INTELIGENTE).forEach { mode ->
            repeat(10) { seed ->
                val first = gen(TrainingConfig(mode = mode), seed)
                val again = gen(TrainingConfig(mode = mode), seed + 1, recent = first)
                val opening = first.take(Shuffle.OPENING).flatMap { listOf(it, Learning.partner(it)) }.toSet()
                assertTrue("$mode seed $seed", again.take(Shuffle.OPENING).none { it in opening })
            }
        }
    }

    @Test fun `diagnostico bem misturado`() {
        repeat(20) { seed ->
            val q = gen(TrainingConfig(mode = Mode.DIAGNOSTICO), seed)
            assertEquals(55, q.map { if (it.a <= it.b) it else Learning.partner(it) }.distinct().size)
            assertTrue("seed $seed: ${clumps(q)}", clumps(q) <= 3)
        }
    }

    @Test fun `uma tabuada por vez sem sequencia e sem abrir com a mesma`() {
        repeat(20) { seed ->
            val config = TrainingConfig(mode = Mode.CADA_TABUADA_ALEATORIA, tables = setOf(3, 7, 9))
            val q = gen(config, seed)
            q.chunked(10).forEach { block ->
                assertEquals(1, block.map { it.a }.distinct().size)
                assertTrue("seed $seed $block", block.zipWithNext().none { (x, y) -> kotlin.math.abs(x.b - y.b) == 1 })
            }
            assertTrue(gen(config, seed + 1, recent = q).first().a != q.first().a)
        }
    }

    @Test fun `contra o relogio emenda os lotes sem repetir`() {
        repeat(10) { seed ->
            val q = gen(TrainingConfig(mode = Mode.CONTRA_O_RELOGIO, tables = setOf(2, 3, 4, 5, 6, 7, 8, 9)), seed)
            assertTrue(q.zipWithNext().none { (x, y) -> x == y || x == Learning.partner(y) })
            assertTrue("seed $seed: ${clumps(q)}", clumps(q) <= q.size / 20)
        }
    }

    @Test fun `treino do dia nao comeca sempre igual`() {
        val d0 = java.time.LocalDate.of(2026, 10, 15)
        val mem = Fact.ALL.associateWith { Memory(it) }.toMutableMap()
        Fact.ALL.filter { it.a in 2..6 }.forEach { mem[it] = Memory(it, box = 2, due = d0) }
        val firsts = (0 until 40).map { Learning.dailyPlan(mem, d0, random = Random(it)).items.first().fact }
        assertTrue(firsts.distinct().size >= 10)
    }

    @Test fun `erro volta mais adiante, nunca logo em seguida`() {
        repeat(200) { seed ->
            val r = Random(seed)
            val size = r.nextInt(3, 40)
            val i = Shuffle.retryIndex(size, r)
            assertTrue("size $size i $i", i in 2..size)
        }
        assertEquals(0, Shuffle.retryIndex(0, Random(1)))
    }
}
