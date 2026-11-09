package io.github.alessandrocdrx.calctotal.ui.screens

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.secs
import io.github.alessandrocdrx.calctotal.ui.theme.Bad
import io.github.alessandrocdrx.calctotal.ui.theme.Good

@Composable
fun TrainingScreen(onFinished: (Long) -> Unit, vm: TrainingViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    val finished by vm.finished.collectAsState()
    var confirmQuit by remember { mutableStateOf(false) }

    LaunchedEffect(finished) { finished?.let(onFinished) }

    // Mantém a tela acesa durante o treino (na voz ninguém toca na tela).
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) vm.pause() }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    BackHandler { vm.pause(); confirmQuit = true }

    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("Encerrar o treino?") },
            text = { Text("As respostas dadas até agora ficam salvas nas estatísticas.") },
            confirmButton = { TextButton(onClick = { confirmQuit = false; vm.quit() }) { Text("Encerrar") } },
            dismissButton = { TextButton(onClick = { confirmQuit = false; vm.resume() }) { Text("Continuar treinando") } },
        )
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
            when (st.phase) {
                Phase.LOADING, Phase.FINISHED -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (st.phase == Phase.LOADING) "Preparando…" else "Salvando…")
                }
                Phase.EMPTY -> Column(
                    Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(st.emptyMessage, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { onFinished(-1) }) { Text("Voltar") }
                }
                else -> TrainingContent(st, vm, onClose = { vm.pause(); confirmQuit = true })
            }
        }
    }
}

@Composable
private fun ColumnScope.TrainingContent(st: TrainingUiState, vm: TrainingViewModel, onClose: () -> Unit) {
    // Barra superior
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Encerrar") }
        Text(
            if (st.mode == Mode.CONTRA_O_RELOGIO) "⏱ ${st.sprintRemainingMs / 1000}s"
            else "${st.index + 1}/${st.total}",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        Text("✓ ${st.correctCount}", color = Good, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(12.dp))
        Text("✗ ${st.wrongCount}", color = Bad, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(12.dp))
        Text("🔥 ${st.streak}")
        IconButton(onClick = { if (st.phase == Phase.PAUSED) vm.resume() else vm.pause() }) {
            if (st.phase == Phase.PAUSED) Icon(Icons.Default.PlayArrow, "Continuar")
            else Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "Pausar" }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // ícone de pausa desenhado (o emoji ⏸ vira um quadrado laranja em muitos aparelhos)
                repeat(2) { Box(Modifier.size(width = 5.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onSurface)) }
            }
        }
    }
    LinearProgressIndicator(
        progress = {
            if (st.mode == Mode.CONTRA_O_RELOGIO) st.sprintRemainingMs / maxOf(1L, st.sprintTotalMs).toFloat()
            else (st.index.toFloat() / maxOf(1, st.total))
        },
        modifier = Modifier.fillMaxWidth(),
    )

    if (st.phase == Phase.PAUSED) {
        Column(
            Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Pausado", style = MaterialTheme.typography.headlineMedium)
            Text("O tempo da pergunta é zerado ao voltar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Button(onClick = vm::resume) { Text("Continuar") }
            TextButton(onClick = vm::quit) { Text("Encerrar e ver resultado") }
        }
        return
    }

    val fact = st.fact ?: return
    if (st.phase == Phase.INTRO) {
        IntroContent(fact, st.introTip, vm::introDone)
        return
    }
    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        if (st.isRetry) Text("Revisão de erro", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
        Text(
            "${fact.a} × ${fact.b}",
            fontSize = 64.sp, fontWeight = FontWeight.Bold,
        )
        val fb = st.feedback
        Box(
            Modifier
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        fb == null -> MaterialTheme.colorScheme.surfaceVariant
                        fb.correct -> Good.copy(alpha = 0.12f)
                        else -> Bad.copy(alpha = 0.12f)
                    }
                )
                .padding(horizontal = 32.dp, vertical = 4.dp),
        ) {
            val shown = when {
                fb != null && fb.given != null -> fb.given.toString()
                fb != null -> "—"
                st.typed.isNotEmpty() -> st.typed
                st.voice.heard != null -> st.voice.heard.toString()
                else -> "?"
            }
            Text(shown, fontSize = 52.sp, fontWeight = FontWeight.Bold)
        }
        // Cronômetro
        val limit = st.questionLimitMs
        Text(
            secs(st.elapsedMs.coerceAtLeast(1)).let { if (st.elapsedMs == 0L) "0,0s" else it },
            style = MaterialTheme.typography.titleMedium,
            color = if (limit > 0 && st.elapsedMs > limit * 0.7) Bad else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (limit > 0 && fb == null) {
            LinearProgressIndicator(progress = { 1f - st.elapsedMs / limit.toFloat() }, modifier = Modifier.fillMaxWidth(0.5f))
        }

        if (fb != null) FeedbackCard(fb, vm, st.streak)
        else if (st.voice.enabled) VoicePanel(st.voice, vm::onMicTap)
        else if (st.voice.message.isNotEmpty()) Text(st.voice.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
    }

    Keypad(
        enabled = st.phase == Phase.QUESTION,
        onDigit = vm::onDigit,
        onBackspace = vm::onBackspace,
        onOk = vm::submitTyped,
        onSkip = vm::skip,
    )
    Spacer(Modifier.height(8.dp))
}

/** Apresentação de uma conta nova: ver a resposta e a dica antes de ter que lembrar. */
@Composable
private fun ColumnScope.IntroContent(fact: io.github.alessandrocdrx.calctotal.domain.Fact, tip: String, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("✨ Conta nova", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text("${fact.a} × ${fact.b} = ${fact.answer}", fontSize = 52.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Text("💡 $tip", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Text(
            "Olhe, entenda o truque e guarde. Daqui a pouco ela é perguntada.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 0.dp)) {
        Text("Entendi! Pode perguntar", style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun FeedbackCard(fb: AnswerFeedback, vm: TrainingViewModel, streak: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clickable { vm.continueNow() },
        colors = CardDefaults.cardColors(containerColor = (if (fb.correct) Good else Bad).copy(alpha = 0.10f)),
    ) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when {
                    fb.correct -> "✓  Acertou · ${secs(fb.timeMs)}"
                    fb.timedOut -> "⏱  Tempo esgotado"
                    fb.skipped -> "→  Pulou"
                    else -> "✗  Errou"
                },
                color = if (fb.correct) Good else Bad, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge,
            )
            if (!fb.correct) {
                Text("${fb.fact.label} = ${fb.fact.answer}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            } else {
                // o que o método premia: responder de cor (até 3 s) e manter a sequência
                praise(fb.timeMs, streak)?.let { Text(it, color = Good, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
            }
            if (fb.tip != null) {
                Text("💡 ${fb.tip}", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            if (fb.byVoice && fb.transcript != null) {
                Text("Ouvi: \"${fb.transcript}\"", style = MaterialTheme.typography.bodySmall)
            }
            if (!fb.correct) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    if (fb.byVoice && !fb.skipped) {
                        OutlinedButton(onClick = vm::reportRecognitionIssue) { Text("Não falei isso · rever no final") }
                    }
                    FilledTonalButton(onClick = vm::continueNow) { Text("Continuar") }
                }
            }
        }
    }
}

/** Elogio curto depois de um acerto: sequência redonda primeiro, depois a rapidez. */
internal fun praise(timeMs: Long, streak: Int): String? = when {
    streak >= 5 && streak % 5 == 0 -> "🔥 $streak seguidas!"
    timeMs in 1..io.github.alessandrocdrx.calctotal.domain.Learning.FLUENT_MS -> "⚡ De cor!"
    else -> null
}

@Composable
private fun VoicePanel(voice: VoiceUi, onTap: () -> Unit) {
    val scale by animateFloatAsState(1f + voice.level * 0.5f, label = "nivel")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 12.dp)) {
        Box(
            Modifier
                .size(64.dp)
                .scale(if (voice.listening) scale else 1f)
                .clip(CircleShape)
                .background(if (voice.listening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = "Microfone" }
                .clickable(role = Role.Button, onClick = onTap),
            contentAlignment = Alignment.Center,
        ) { Text("🎤", fontSize = 28.sp) }
        Text(
            when {
                voice.speaking -> "Lendo a pergunta…"
                voice.needsTap -> "Toque no microfone"
                voice.listening -> "Ouvindo…"
                else -> "…"
            },
            style = MaterialTheme.typography.labelLarge,
        )
        if (voice.partial.isNotEmpty()) Text("\"${voice.partial}\"", style = MaterialTheme.typography.bodyMedium)
        if (voice.message.isNotEmpty()) {
            Text(voice.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Keypad(enabled: Boolean, onDigit: (Int) -> Unit, onBackspace: () -> Unit, onOk: () -> Unit, onSkip: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    val isOk = k == "OK"
                    Box(
                        Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("key_$k")
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isOk -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }.copy(alpha = if (enabled) 1f else 0.5f)
                            )
                            .semantics { contentDescription = when (k) { "⌫" -> "Apagar"; "OK" -> "Responder"; else -> k } }
                            .clickable(enabled = enabled, role = Role.Button) {
                                when (k) {
                                    "⌫" -> onBackspace()
                                    "OK" -> onOk()
                                    else -> onDigit(k.toInt())
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            k, fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                            color = if (isOk) MaterialTheme.colorScheme.onPrimary else Color.Unspecified,
                        )
                    }
                }
            }
        }
        TextButton(onClick = onSkip, enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Não sei / pular")
        }
    }
}
