package io.github.alessandrocdrx.calctotal.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionGeneratorTest {
    private val rnd = Random(42)

    @Test fun crescente() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.CRESCENTE), emptyMap(), random = rnd)
        assertEquals(100, q.size)
        assertEquals(Fact(1, 1), q.first())
        assertEquals(Fact(1, 2), q[1])
        assertEquals(Fact(10, 10), q.last())
    }

    @Test fun decrescente() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.DECRESCENTE), emptyMap(), random = rnd)
        assertEquals(Fact(10, 10), q.first())
        assertEquals(Fact(10, 9), q[1])
        assertEquals(Fact(1, 1), q.last())
    }

    @Test fun umaTabuadaPorVezEmbaralhada() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.CADA_TABUADA_ALEATORIA, tables = setOf(3, 7)), emptyMap(), random = rnd)
        assertEquals(20, q.size)
        // cada bloco de 10 é de uma única tabuada
        assertEquals(1, q.take(10).map { it.a }.distinct().size)
        assertEquals(1, q.drop(10).map { it.a }.distinct().size)
    }

    @Test fun todasAleatoriasRespeitaQuantidade() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.TODAS_ALEATORIAS, questionCount = 15), emptyMap(), random = rnd)
        assertEquals(15, q.size)
        assertEquals(15, q.distinct().size)
    }

    @Test fun soErrosEmOrdem() {
        val stats = mapOf(
            Fact(7, 8) to FactStats(Fact(7, 8), attempts = 3, correct = 1, currentStreak = 0),
            Fact(2, 3) to FactStats(Fact(2, 3), attempts = 5, correct = 4, currentStreak = 1),
            Fact(4, 4) to FactStats(Fact(4, 4), attempts = 5, correct = 4, currentStreak = 3), // já recuperado
            Fact(5, 5) to FactStats(Fact(5, 5), attempts = 5, correct = 5, currentStreak = 5),
        )
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.SO_ERROS_EM_ORDEM), stats, random = rnd)
        assertEquals(listOf(Fact(2, 3), Fact(7, 8)), q)
    }

    @Test fun maisErrados() {
        val stats = (1..10).associate { b ->
            Fact(6, b) to FactStats(Fact(6, b), attempts = 10, correct = 10 - b)
        }
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.MAIS_ERRADOS_ALEATORIO, questionCount = 3), stats, random = rnd)
        assertEquals(setOf(Fact(6, 10), Fact(6, 9), Fact(6, 8)), q.toSet())
    }

    @Test fun inteligenteSemRepetir() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.TREINO_INTELIGENTE, questionCount = 30), emptyMap(), random = rnd)
        assertEquals(30, q.size)
        assertEquals(30, q.distinct().size)
    }

    @Test fun contraRelogioNaoAcaba() {
        val q = QuestionGenerator.generate(TrainingConfig(mode = Mode.CONTRA_O_RELOGIO, tables = setOf(2)), emptyMap(), random = rnd)
        assertTrue(q.size >= 100)
        assertTrue(q.zipWithNext().none { (x, y) -> x == y })
    }

    @Test fun faixaDeMultiplicadores() {
        val q = QuestionGenerator.generate(
            TrainingConfig(mode = Mode.CRESCENTE, tables = setOf(9), minMultiplier = 3, maxMultiplier = 5), emptyMap(), random = rnd,
        )
        assertEquals(listOf(Fact(9, 3), Fact(9, 4), Fact(9, 5)), q)
    }
}
