package io.github.alessandrocdrx.calctotal.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrocdrx.calctotal.MainActivity
import io.github.alessandrocdrx.calctotal.domain.Fact
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.TrainingConfig
import org.junit.Rule
import io.github.alessandrocdrx.calctotal.ui.components.TourSpot
import io.github.alessandrocdrx.calctotal.data.DB_NAME
import io.github.alessandrocdrx.calctotal.data.PREFS_NAME
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import io.github.alessandrocdrx.calctotal.domain.ThemeMode
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Passa por todas as telas, grava uma screenshot de cada uma e roda as verificações de layout.
 * As subclasses repetem tudo em outros aparelhos/configurações.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
open class ScreensTest {
    @get:Rule val rule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    open val prefix = "phone"
    open val fontScale = 1f

    /** Começa do zero (banco e preferências apagados), prepara os dados e só então abre o app. */
    private fun launch(seed: Boolean = false, config: TrainingConfig? = null, welcome: Boolean = false) {
        resetViewModelFactory()
        if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.deleteDatabase(DB_NAME)
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        config?.let { app.settings.config = it }
        // as boas-vindas da primeira vez só aparecem no teste delas
        app.settings.welcomeSeen = !welcome
        if (seed) seedHistory()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.advance(300)
    }

    @After fun close() {
        scenario?.close()
        rule.advance(300)
        app.database.close()
    }

    private fun capture(name: String) {
        rule.shot("${prefix}_$name")
        LayoutChecks.check(rule, "${prefix}_$name")
    }

    private fun startWith(config: TrainingConfig) {
        launch(config = config)
        rule.waitText("Jogar de novo")
        rule.click("Jogar de novo")
    }

    @Test fun home_vazio() {
        launch()
        rule.waitText("Diagnóstico")
        capture("01_inicio_vazio")
    }

    @Test fun home_com_historico() {
        launch(seed = true)
        rule.waitTextMatching(Regex("""Nível \d+ · [1-9]\d* XP"""))
        capture("02_inicio_historico")
    }

    @Test fun escolha_do_treino() {
        launch()
        rule.waitText("Montar meu treino ›")
        rule.click("Montar meu treino ›")
        rule.waitText("Qual treino?")
        capture("03_escolha_treino")
        // um toque escolhe o jogo e já mostra tudo o que falta: tabuadas, como responder e Começar
        rule.click("Em ordem")
        rule.waitText("Quais tabuadas?")
        rule.waitText("Como você vai responder?")
        assertTrue(rule.onAllNodesWithText("Em que ordem?").fetchSemanticsNodes().isEmpty())
        capture("04_escolha_pronto")
        // a direção, que era outro modo, agora é uma opção do mesmo jogo
        rule.click("Mais opções ▾")
        rule.waitText("Em que ordem?")
        capture("05_escolha_mais_opcoes")
        rule.click("10 → 1")
        rule.click("▶ Começar", substring = true)
        rule.waitTag("key_OK")
        assertEquals(Mode.DECRESCENTE, app.settings.config.mode)
        assertEquals(Fact(10, 10), rule.currentFact())
    }

    @Test fun treinar_volta_e_exige_tabuada() {
        launch()
        rule.click("Montar meu treino ›")
        rule.waitText("Qual treino?")
        rule.click("Misturado")
        rule.waitText("Quais tabuadas?")
        // sem nenhuma tabuada escolhida, o botão explica o que falta e não começa
        rule.click("Nenhuma")
        rule.waitText("Escolha uma tabuada")
        rule.click("Escolha uma tabuada")
        rule.advance(300)
        assertTrue(rule.onAllNodesWithTag("key_OK").fetchSemanticsNodes().isEmpty())
        capture("06_escolha_sem_tabuada")
        // "Voltar" leva para a lista de treinos
        rule.click("← Voltar")
        rule.waitText("Qual treino?")
    }

    @Test fun uma_tabuada_de_cada_vez_e_opcao_do_misturado() {
        launch()
        rule.waitText("Montar meu treino ›")
        rule.click("Montar meu treino ›")
        rule.waitText("Qual treino?")
        rule.click("Misturado")
        rule.click("Mais opções ▾")
        rule.waitText("Termina uma tabuada antes de passar para a próxima")
        rule.click("Termina uma tabuada antes de passar para a próxima")
        rule.advance(200)
        capture("06b_misturado_uma_de_cada_vez")
        rule.click("▶ Começar", substring = true)
        rule.waitTag("key_OK")
        assertEquals(Mode.CADA_TABUADA_ALEATORIA, app.settings.config.mode)
    }

    @Test fun da_para_comecar_sem_o_diagnostico() {
        launch()
        rule.waitText("Prefiro começar aprendendo aos poucos ›")
        rule.click("Prefiro começar aprendendo aos poucos ›")
        rule.waitText("Conta nova")
        assertEquals(Mode.TREINO_DO_DIA, app.settings.config.mode)
    }

    @Test fun acerto_rapido_ganha_elogio() {
        startWith(TrainingConfig(mode = Mode.CRESCENTE, tables = setOf(2), inputMethod = InputMethod.TECLADO))
        rule.waitTag("key_OK")
        rule.type(rule.currentFact().answer)
        rule.waitText("De cor!")
        capture("08b_treino_acerto_de_cor")
    }

    @Test fun treino_do_dia_apresentacao_e_erro_com_dica() {
        startWith(TrainingConfig(mode = Mode.TREINO_DO_DIA, inputMethod = InputMethod.TECLADO))
        rule.waitText("Conta nova")
        capture("07_treino_conta_nova")
        rule.click("Entendi! Pode perguntar")
        rule.waitTag("key_OK")
        capture("08_treino_pergunta")
        val f = rule.currentFact()
        rule.type(f.answer + 1)
        rule.waitText("Errou")
        capture("09_treino_erro_dica")
        rule.onNodeWithContentDescription("Pausar").performClick()
        rule.advance(100)
        rule.waitText("Pausado")
        capture("10_treino_pausado")
        rule.click("Continuar")
        rule.onNodeWithContentDescription("Encerrar").performClick()
        rule.advance(100)
        capture("11_treino_encerrar")
        rule.click("Encerrar")
        rule.waitText("de acerto")
        capture("12_resultado")
    }

    @Test fun estatisticas() {
        launch(seed = true)
        rule.waitText("Progresso")
        rule.click("Progresso")
        // o topo da tela tem o mesmo nome da aba
        rule.waitFor("aba Progresso marcada") { rule.onAllNodesWithText("Progresso").fetchSemanticsNodes().size >= 2 }
        rule.waitTextMatching(Regex("""· [1-9]\d* XP · faltam"""))
        rule.advance(1500)
        capture("13_stats_jornada")
        listOf("Resumo" to "14_stats_resumo", "Mapa 10×10" to "15_stats_mapa",
            "Evolução" to "17_stats_evolucao", "Histórico" to "18_stats_historico").forEach { (tab, name) ->
            rule.click(tab)
            capture(name)
        }
        // os detalhes do Resumo ficam recolhidos até a pessoa pedir
        rule.click("Resumo")
        assertTrue(rule.onAllNodesWithText("Recordes").fetchSemanticsNodes().isEmpty())
        rule.click("Mais detalhes ▾")
        rule.waitText("Recordes")
        capture("14b_stats_resumo_detalhes")
        // a curva de contas dominadas abre a Evolução
        rule.click("Evolução")
        rule.waitText("Contas dominadas")
    }

    @Test fun progresso_vazio_tem_saida_para_treinar() {
        launch()
        rule.waitText("Progresso")
        rule.click("Progresso")
        rule.click("Resumo")
        rule.waitText("Nenhuma resposta ainda")
        rule.click("Começar a treinar")
        rule.waitText("Qual treino?")
    }

    @Test fun detalhe_da_conta_treina_so_ela() {
        launch(seed = true)
        rule.waitText("Progresso")
        rule.click("Progresso")
        rule.waitTextMatching(Regex("""· [1-9]\d* XP · faltam"""))
        rule.click("Mapa 10×10")
        rule.advance(500)
        rule.onAllNodesWithTag("celula_mapa")[0].performClick()
        rule.waitText("Treinar esta conta")
        rule.click("Treinar esta conta")
        rule.waitFor("config só com a conta") {
            app.settings.config.mode == Mode.PERSONALIZADO && app.settings.config.customFacts.size == 1
        }
    }

    @Test fun ajustes() {
        launch()
        rule.waitText("Menu")
        rule.click("Menu")
        rule.waitText("Ajustes")
        rule.click("Ajustes")
        rule.waitText("Meta diária de contas")
        capture("19_ajustes")
    }

    @Test fun menu_tema_e_sobre() {
        launch()
        rule.waitText("Menu")
        rule.click("Menu")
        rule.waitText("Sobre o calcTotal")
        capture("20_menu")
        // Escolhe o tema oposto ao do aparelho: a escolha fica guardada e vale na hora.
        val oposto = if (prefix == "escuro") ThemeMode.CLARO else ThemeMode.ESCURO
        rule.click(if (oposto == ThemeMode.CLARO) "☀ Claro" else "☾ Escuro")
        rule.advance(300)
        assertEquals(oposto, app.settings.theme)
        assertEquals(oposto, app.theme.value)
        capture("21_menu_tema_trocado")
        rule.click("Como funciona")
        rule.waitText("Entendi")
        capture("22_como_funciona")
        rule.click("Entendi")
        rule.click("Menu")
        rule.waitText("Sobre o calcTotal")
        rule.click("Sobre o calcTotal")
        rule.waitText("alessandrocdrx", substring = true)
        capture("23_sobre")
        app.setTheme(ThemeMode.AUTO)
    }

    @Test fun boas_vindas_e_tour() {
        launch(welcome = true)
        rule.waitText("Como você quer começar?")
        capture("25_boas_vindas")
        rule.click("👀 Fazer um tour rápido (30 segundos)")
        TourSpot.entries.forEachIndexed { i, spot ->
            rule.waitText(spot.text)
            rule.advance(400)
            capture("26_tour_${i + 1}")
            rule.click(if (i == TourSpot.entries.lastIndex) "Começar! 🚀" else "Próximo →")
        }
        rule.advance(300)
        assertTrue(rule.onAllNodesWithText("Próximo →").fetchSemanticsNodes().isEmpty())
        assertTrue(app.settings.welcomeSeen)
        // o tour também abre pelo Menu, e "Pular" fecha
        rule.click("Menu")
        rule.waitText("Tour rápido")
        rule.click("Tour rápido")
        rule.waitText(TourSpot.PROGRESSO.text)
        rule.click("Pular")
        rule.advance(300)
        assertTrue(rule.onAllNodesWithText(TourSpot.PROGRESSO.text).fetchSemanticsNodes().isEmpty())
    }

    @Test fun boas_vindas_nao_aparecem_para_quem_ja_treinou() {
        launch(seed = true, welcome = true)
        rule.waitTextMatching(Regex("""Nível \d+ · [1-9]\d* XP"""))
        rule.advance(500)
        assertTrue(rule.onAllNodesWithText("Como você quer começar?").fetchSemanticsNodes().isEmpty())
    }

    @Test fun jogo_do_inicio_ja_vem_escolhido() {
        launch()
        rule.waitText("Pontos fracos")
        rule.click("Pontos fracos")
        rule.waitText("Quais tabuadas?")
        assertEquals(Mode.MAIS_ERRADOS_ALEATORIO, app.settings.config.mode)
        capture("24_jogo_pontos_fracos")
    }
}

@Config(sdk = [34], qualifiers = "w320dp-h568dp-xhdpi")
class SmallPhoneScreensTest : ScreensTest() { override val prefix = "pequeno" }

@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LargeFontScreensTest : ScreensTest() {
    override val prefix = "fonte_grande"
    override val fontScale = 1.3f
}

@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xxhdpi")
class DarkScreensTest : ScreensTest() { override val prefix = "escuro" }
