package io.github.alessandrocdrx.calctotal.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import io.github.alessandrocdrx.calctotal.domain.NumberParser.Result
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberParserTest {
    private fun n(text: String) = (NumberParser.parse(text) as? Result.Number)?.value

    @Test fun digits() {
        assertEquals(54, n("54"))
        assertEquals(100, n("100"))
    }

    @Test fun words() {
        assertEquals(0, n("zero"))
        assertEquals(6, n("seis"))
        assertEquals(14, n("quatorze"))
        assertEquals(14, n("catorze"))
        assertEquals(16, n("dezesseis"))
        assertEquals(30, n("trinta"))
        assertEquals(54, n("cinquenta e quatro"))
        assertEquals(56, n("Cinqüenta e seis"))
        assertEquals(81, n("oitenta e um"))
        assertEquals(72, n("setenta e dois"))
        assertEquals(100, n("cem"))
        assertEquals(3, n("três"))
    }

    @Test fun lastNumberWins() {
        assertEquals(56, n("sete vezes oito cinquenta e seis"))
        assertEquals(56, n("7 x 8 = 56"))
        assertEquals(42, n("é 42"))
    }

    @Test fun skipAndNothing() {
        assertEquals(Result.Skip, NumberParser.parse("não sei"))
        assertEquals(Result.Skip, NumberParser.parse("pular"))
        assertEquals(Result.Nothing, NumberParser.parse("hmm"))
    }

    @Test
    fun `palavras extras e mistura de palavra com digito`() {
        assertTrue(NumberParser.matches("isso cinquenta e seis", 56, 7, 8))
        assertTrue(NumberParser.matches("56 isso", 56, 7, 8))
        assertTrue(NumberParser.matches("cinquenta e 6", 56, 7, 8))
        assertFalse(NumberParser.matches("sete vezes oito", 7, 1, 7))
    }

    @Test fun `erro cravado no meio da fala`() {
        assertEquals(15, NumberParser.wrongSoFar("15", 21, 3, 7))
        assertEquals(15, NumberParser.wrongSoFar("quinze", 21, 3, 7))
        assertEquals(null, NumberParser.wrongSoFar("vinte", 21, 3, 7)) // pode virar vinte e um
        assertEquals(null, NumberParser.wrongSoFar("20", 21, 3, 7))
        assertEquals(30, NumberParser.wrongSoFar("trinta", 21, 3, 7))
        assertEquals(null, NumberParser.wrongSoFar("três", 21, 3, 7)) // fator: pode ser a pergunta
        assertEquals(null, NumberParser.wrongSoFar("vinte e um", 21, 3, 7))
        assertEquals(null, NumberParser.wrongSoFar("cem", 100, 10, 10))
        assertEquals(null, NumberParser.wrongSoFar("", 21, 3, 7))
    }

    @Test fun `teclado envia sozinho, sem OK`() {
        assertEquals(false, NumberParser.typedReady("", 56))
        assertEquals(false, NumberParser.typedReady("5", 56)) // ainda pode ser 56
        assertEquals(true, NumberParser.typedReady("56", 56))
        assertEquals(true, NumberParser.typedReady("57", 56))
        assertEquals(false, NumberParser.typedReady("4", 56)) // já errado, mas espera o segundo dígito
        assertEquals(true, NumberParser.typedReady("42", 56))
        assertEquals(true, NumberParser.typedReady("9", 9))
        assertEquals(false, NumberParser.typedReady("10", 100))
        assertEquals(true, NumberParser.typedReady("100", 100))
    }
}
