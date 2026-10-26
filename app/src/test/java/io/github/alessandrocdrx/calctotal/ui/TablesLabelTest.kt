package io.github.alessandrocdrx.calctotal.ui

import io.github.alessandrocdrx.calctotal.domain.Game
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.ui.screens.tablesLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TablesLabelTest {
    @Test fun resume_as_tabuadas_do_jogar_de_novo() {
        assertEquals("todas as tabuadas", tablesLabel((1..10).toSet()))
        assertEquals("tabuada do 7", tablesLabel(setOf(7)))
        assertEquals("tabuadas 7, 8", tablesLabel(setOf(8, 7)))
        assertEquals("tabuadas 1 a 6, 8 a 10", tablesLabel(setOf(1, 2, 3, 4, 5, 6, 8, 9, 10)))
        assertEquals("tabuadas 2, 5, 9", tablesLabel(setOf(9, 2, 5)))
    }

    @Test fun jogos_do_inicio_abrem_modos_que_usam_as_tabuadas() {
        // O jogo do Início abre a escolha já no passo das tabuadas, então todo jogo precisa usá-las.
        Game.entries.forEach { assertTrue(it.title, it.mode.usesTables) }
        assertEquals(Mode.MAIS_ERRADOS_ALEATORIO, Game.PONTOS_FRACOS.mode)
    }
}
