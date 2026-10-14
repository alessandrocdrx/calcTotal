package com.alessandro.tabuada.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alessandro.tabuada.data.AnswerEntity
import com.alessandro.tabuada.data.SessionEntity
import com.alessandro.tabuada.domain.Fact
import com.alessandro.tabuada.domain.InputMethod
import com.alessandro.tabuada.domain.Mode
import com.alessandro.tabuada.domain.averageOrZero
import com.alessandro.tabuada.domain.pct
import com.alessandro.tabuada.domain.secs
import com.alessandro.tabuada.ui.components.BarRow
import com.alessandro.tabuada.ui.components.SectionTitle
import com.alessandro.tabuada.ui.components.StatTile
import com.alessandro.tabuada.ui.theme.Bad
import com.alessandro.tabuada.ui.theme.scoreColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class ResultData(val session: SessionEntity, val answers: List<AnswerEntity>, val previous: SessionEntity?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    sessionId: Long,
    onBack: () -> Unit,
    onTrainAgain: () -> Unit,
    onStats: () -> Unit,
    vm: StatsViewModel = viewModel(),
) {
    var data by remember { mutableStateOf<ResultData?>(null) }
    LaunchedEffect(sessionId) {
        val s = vm.repository.session(sessionId) ?: return@LaunchedEffect
        val answers = vm.repository.answersForSession(sessionId).filter { !it.recognitionIssue }
        val previous = vm.repository.sessions()
            .filter { it.mode == s.mode && it.id != s.id && it.startedAt < s.startedAt && it.answered > 0 }
            .maxByOrNull { it.startedAt }
        data = ResultData(s, answers, previous)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resultado") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { pad ->
        val d = data ?: return@Scaffold
        val s = d.session
        val acc = if (s.answered == 0) 0.0 else s.correctCount.toDouble() / s.answered
        val mode = runCatching { Mode.valueOf(s.mode) }.getOrNull()
        val wrong = d.answers.filter { !it.correct }
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            val emoji = when {
                acc >= 0.95 -> "🏆"
                acc >= 0.8 -> "🎉"
                acc >= 0.6 -> "👍"
                else -> "💪"
            }
            Text("$emoji ${pct(acc)} de acerto", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())
            Text(
                "${mode?.title ?: s.mode} • tabuadas ${s.tables} • ${fmt.format(Instant.ofEpochMilli(s.startedAt))}" +
                    if (!s.completed) " • interrompido" else "",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Respostas", "${s.answered}", Modifier.weight(1f), "${s.correctCount} ✓  ${s.wrongCount} ✗")
                StatTile("Tempo médio", secs(s.avgTimeMs), Modifier.weight(1f), "nas certas")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Melhor sequência", "${s.bestStreak}", Modifier.weight(1f))
                StatTile("Duração", formatDuration(s.activeMs), Modifier.weight(1f))
            }

            d.previous?.let { p ->
                SectionTitle("Comparado com o treino anterior deste modo")
                val pAcc = p.correctCount.toDouble() / p.answered
                val dAcc = ((acc - pAcc) * 100).toInt()
                Text("Acerto: ${pct(pAcc)} → ${pct(acc)} (${if (dAcc >= 0) "+" else ""}$dAcc pontos)")
                if (p.avgTimeMs > 0 && s.avgTimeMs > 0) {
                    val faster = s.avgTimeMs < p.avgTimeMs
                    Text("Tempo: ${secs(p.avgTimeMs)} → ${secs(s.avgTimeMs)} " + if (faster) "(mais rápido ⚡)" else "(mais lento)")
                }
                if (mode == Mode.CONTRA_O_RELOGIO) Text("Contas certas: ${p.correctCount} → ${s.correctCount}")
            }

            if (wrong.isNotEmpty()) {
                SectionTitle("Erros (${wrong.size})")
                wrong.forEach { a ->
                    val what = when {
                        a.timedOut -> "tempo esgotado"
                        a.skipped -> "pulou"
                        else -> "você: ${a.given}"
                    }
                    Text("• ${a.a} × ${a.b} = ${a.expected}   ($what)", color = Bad)
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    val facts = wrong.map { Fact(it.a, it.b) }.distinct()
                    vm.settings.config = vm.settings.config.copy(mode = Mode.PERSONALIZADO, customFacts = facts)
                    onTrainAgain()
                }, modifier = Modifier.fillMaxWidth()) { Text("Treinar só estes erros agora") }
            } else if (s.answered > 0) {
                SectionTitle("Nenhum erro! 👏")
            }

            val slow = d.answers.filter { it.correct }.sortedByDescending { it.timeMs }.take(5)
            if (slow.isNotEmpty()) {
                SectionTitle("Acertou, mas demorou")
                slow.forEach { Text("• ${it.a} × ${it.b} = ${it.expected}   ${secs(it.timeMs)}") }
            }

            val byTable = d.answers.groupBy { it.a }.toSortedMap()
            if (byTable.size > 1) {
                SectionTitle("Por tabuada nesta sessão")
                byTable.forEach { (t, l) ->
                    val a = l.count { it.correct }.toDouble() / l.size
                    BarRow("do $t", a.toFloat(), "${pct(a)} • ${secs(l.filter { it.correct }.map { it.timeMs }.averageOrZero())}", scoreColor(a))
                }
            }

            val voice = d.answers.filter { it.inputMethod == InputMethod.VOZ.name }
            if (voice.isNotEmpty()) {
                SectionTitle("Voz")
                val reaction = voice.mapNotNull { it.speechStartMs }.averageOrZero()
                Text("Tempo médio até começar a falar: ${secs(reaction)}")
                Text("Reaberturas do microfone: ${voice.sumOf { it.voiceAttempts }}")
            }

            Spacer(Modifier.height(16.dp))
            if (mode != null && mode != Mode.PERSONALIZADO) {
                FilledTonalButton(onClick = {
                    vm.settings.config = vm.settings.config.copy(mode = mode)
                    onTrainAgain()
                }, modifier = Modifier.fillMaxWidth()) { Text("Repetir este treino") }
            }
            OutlinedButton(onClick = onStats, modifier = Modifier.fillMaxWidth()) { Text("Ver estatísticas gerais") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "${s / 3600}h${(s % 3600) / 60}min" else if (s >= 60) "${s / 60}min ${s % 60}s" else "${s}s"
}

