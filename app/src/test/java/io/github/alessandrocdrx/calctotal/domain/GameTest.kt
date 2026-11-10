package io.github.alessandrocdrx.calctotal.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GameTest {
    @Test fun `todo modo que usa tabuadas e variacao de um jogo`() {
        // senão o modo ficaria sem caminho na tela Treinar
        Mode.selectable.filter { it.usesTables }.forEach { assertNotNull(it.name, Game.of(it)) }
        Game.entries.forEach { assertEquals(it, Game.of(it.mode)) }
    }

    @Test fun `treino do dia e diagnostico nao sao jogos`() {
        assertNull(Game.of(Mode.TREINO_DO_DIA))
        assertNull(Game.of(Mode.DIAGNOSTICO))
        assertEquals(Game.EM_ORDEM, Game.of(Mode.DECRESCENTE))
        assertEquals(Game.MISTURADO, Game.of(Mode.CADA_TABUADA_ALEATORIA))
        assertEquals(Game.PONTOS_FRACOS, Game.of(Mode.MAIS_LENTOS))
    }
}
