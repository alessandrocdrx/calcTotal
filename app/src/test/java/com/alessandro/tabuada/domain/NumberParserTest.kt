package com.alessandro.tabuada.domain

import com.alessandro.tabuada.domain.NumberParser.Result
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
}
