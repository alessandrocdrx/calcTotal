package io.github.alessandrocdrx.calctotal.ui

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.alessandrocdrx.calctotal.CalcTotalApp
import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import io.github.alessandrocdrx.calctotal.data.SessionEntity
import io.github.alessandrocdrx.calctotal.domain.Fact
import io.github.alessandrocdrx.calctotal.domain.Learning
import io.github.alessandrocdrx.calctotal.domain.Mode
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.runBlocking
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.random.Random

val app: CalcTotalApp get() = ApplicationProvider.getApplicationContext<Context>() as CalcTotalApp

/** Deixa o tempo passar (atrasos do ViewModel, animações) e espera a tela assentar. */
fun ComposeTestRule.advance(ms: Long) {
    ShadowLooper.idleMainLooper(ms, TimeUnit.MILLISECONDS)
    mainClock.advanceTimeBy(ms)
    waitForIdle()
}

/**
 * Espera uma condição deixando o tempo correr de verdade: o Room e as estatísticas respondem em
 * outras threads, e a tela só recompõe quando o relógio do Compose avança.
 */
fun ComposeTestRule.waitFor(what: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
    val end = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < end) {
        advance(100)
        if (condition()) return
        Thread.sleep(30)
    }
    shot("FALHA_" + what.filter { it.isLetterOrDigit() }.take(30))
    throw AssertionError("Não apareceu na tela: $what")
}

fun ComposeTestRule.waitText(text: String, substring: Boolean = true, timeoutMs: Long = 10_000) =
    waitFor("\"$text\"", timeoutMs) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.waitTextMatching(regex: Regex, timeoutMs: Long = 10_000) =
    waitFor(regex.pattern, timeoutMs) {
        onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().any { n ->
            n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { regex.containsMatchIn(it.text) }
        }
    }

fun ComposeTestRule.waitTag(tag: String, timeoutMs: Long = 10_000) =
    waitFor("tag $tag", timeoutMs) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.click(text: String, substring: Boolean = false) {
    onNodeWithText(text, substring = substring).performScrollToSafe().performClick()
    advance(50)
}

fun SemanticsNodeInteraction.performScrollToSafe(): SemanticsNodeInteraction =
    runCatching { performScrollTo() }.getOrDefault(this)

fun ComposeTestRule.type(n: Int) {
    n.toString().forEach { onNodeWithTag("key_$it").performClick() }
    onNodeWithTag("key_OK").performClick()
    advance(50)
}

@OptIn(ExperimentalRoborazziApi::class)
fun ComposeTestRule.shot(name: String) {
    advance(400)
    // a tela inteira, inclusive diálogos
    captureScreenRoboImage("build/shots/$name.png")
}

/** Lê a conta que está na tela ("7 × 8"). */
fun ComposeTestRule.currentFact(): Fact {
    val regex = Regex("""^(\d+) × (\d+)$""")
    val node = onAllNodes(hasText("×", substring = true)).fetchSemanticsNodes()
        .flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        .firstNotNullOf { regex.matchEntire(it) }
    return Fact(node.groupValues[1].toInt(), node.groupValues[2].toInt())
}

/**
 * Histórico realista: diagnóstico há 14 dias e treinos quase diários depois,
 * com a tabuada do 7 e do 8 mais fracas.
 */
fun seedHistory(days: Int = 14, today: LocalDate = LocalDate.now()) = runBlocking {
    val repo = app.repository
    val rnd = Random(42)
    val zone = ZoneId.systemDefault()
    for (d in days downTo 1) {
        if (d % 5 == 3) continue // pula alguns dias
        val day = today.minusDays(d.toLong())
        val mode = if (d == days) Mode.DIAGNOSTICO else Mode.TREINO_DO_DIA
        val facts = if (mode == Mode.DIAGNOSTICO) Learning.UNIQUE else Fact.ALL.shuffled(rnd).take(25)
        val start = day.atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
        val sid = repo.startSession(SessionEntity(startedAt = start, mode = mode.name, tables = "1,2,3,4,5,6,7,8,9,10", inputMethod = "TECLADO", plannedQuestions = facts.size))
        var correctN = 0
        facts.forEachIndexed { i, f ->
            val hard = f.a in 7..8 || f.b in 7..8
            val correct = rnd.nextDouble() > (if (hard) 0.35 else 0.08)
            if (correct) correctN++
            val ms = if (hard) 2500L + rnd.nextLong(4000) else 900L + rnd.nextLong(2000)
            repo.saveAnswer(
                AnswerEntity(
                    sessionId = sid, timestamp = start + i * 5_000L, a = f.a, b = f.b, expected = f.answer,
                    given = if (correct) f.answer else f.answer + 1, correct = correct, timeMs = ms,
                    inputMethod = "TECLADO", mode = mode.name, questionIndex = i,
                ),
            )
        }
        repo.updateSession(
            SessionEntity(
                id = sid, startedAt = start, endedAt = start + facts.size * 5_000L, mode = mode.name, tables = "1,2,3,4,5,6,7,8,9,10",
                inputMethod = "TECLADO", plannedQuestions = facts.size, answered = facts.size, correctCount = correctN,
                wrongCount = facts.size - correctN, avgTimeMs = 2000, bestStreak = 8, activeMs = facts.size * 5_000L, completed = true,
            ),
        )
    }
}

/**
 * O AndroidViewModelFactory guarda numa variável estática o Application do primeiro teste. O
 * Robolectric cria um Application novo a cada teste, então os ViewModels dos testes seguintes
 * liam o banco do primeiro teste. No celular só existe um Application, por isso o app não sofre disso.
 */
fun resetViewModelFactory() {
    val f = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance")
    f.isAccessible = true
    f.set(null, null)
}
