package io.github.alessandrocdrx.calctotal.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrocdrx.calctotal.MainActivity
import io.github.alessandrocdrx.calctotal.data.DB_NAME
import io.github.alessandrocdrx.calctotal.data.PREFS_NAME
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.ThemeMode
import io.github.alessandrocdrx.calctotal.domain.TrainingConfig
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas da Play Store, no tamanho que a loja pede (1080×1920: 360×640 dp em xxhdpi).
 * Saem em app/build/shots/loja_*.png; as escolhidas vão para playstore/capturas/.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
class StoreShotsTest {
    @get:Rule val rule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun launch(seed: Boolean, theme: ThemeMode = ThemeMode.CLARO, welcome: Boolean = false, config: TrainingConfig? = null) {
        resetViewModelFactory()
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.deleteDatabase(DB_NAME)
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        app.settings.welcomeSeen = !welcome
        app.settings.theme = theme
        config?.let { app.settings.config = it }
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
        rule.shot("loja_$name")
        LayoutChecks.check(rule, "loja_$name")
    }

    @Test fun treino_resultado_e_progresso() {
        launch(seed = true, config = TrainingConfig(mode = Mode.MAIS_ERRADOS_ALEATORIO, questionCount = 6, inputMethod = InputMethod.TECLADO, repeatMistakes = false))
        rule.waitTextMatching(Regex("""Nível \d+ · [1-9]\d* XP"""))
        capture("1_inicio")
        rule.click("Jogar de novo")
        var answered = 0
        while (answered < 6) {
            rule.waitTag("key_OK")
            rule.waitFor("pergunta") { rule.onAllNodesWithText("?").fetchSemanticsNodes().isNotEmpty() }
            val f = rule.currentFact()
            if (answered == 0) capture("2_pergunta")
            // a segunda conta sai errada, para mostrar a dica
            rule.type(if (answered == 1) f.answer + 1 else f.answer)
            if (answered == 1) { rule.waitText("Errou"); capture("3_erro_com_dica") }
            answered++
            rule.advance(4000)
        }
        rule.waitText("de acerto")
        capture("4_resultado")
    }

    @Test fun progresso() {
        launch(seed = true)
        rule.waitText("Progresso")
        rule.click("Progresso")
        rule.waitTextMatching(Regex("""· [1-9]\d* XP · faltam"""))
        rule.advance(1500)
        capture("5_jornada")
        rule.click("Mapa 10×10")
        capture("6_mapa")
    }

    @Test fun boas_vindas() {
        launch(seed = false, welcome = true)
        rule.waitText("Como você quer começar?")
        capture("7_boas_vindas")
    }

    @Test fun inicio_escuro() {
        launch(seed = true, theme = ThemeMode.ESCURO)
        rule.waitTextMatching(Regex("""Nível \d+ · [1-9]\d* XP"""))
        capture("8_inicio_escuro")
    }
}
