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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alessandro.tabuada.domain.Mode
import com.alessandro.tabuada.domain.pct
import com.alessandro.tabuada.domain.secs
import com.alessandro.tabuada.ui.components.StatTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onTrain: () -> Unit,
    onStartDirect: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    vm: StatsViewModel = viewModel(),
) {
    val stats by vm.stats.collectAsState()
    val o = stats?.overview
    val goal = vm.settings.dailyGoal

    fun quick(mode: Mode, count: Int = 20) {
        vm.settings.config = vm.settings.config.copy(mode = mode, questionCount = count, tables = (1..10).toSet(), minMultiplier = 1, maxMultiplier = 10)
        onStartDirect()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tabuada", fontWeight = FontWeight.Bold) },
                actions = { IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Ajustes") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Meta de hoje", style = MaterialTheme.typography.titleMedium)
                    val today = o?.todayAttempts ?: 0
                    Text("$today de $goal contas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { today / goal.toFloat() }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    val todayAcc = if (today == 0) "–" else pct((o?.todayCorrect ?: 0).toDouble() / today)
                    Text("Acerto hoje: $todayAcc  •  Sequência: ${o?.currentDayStreak ?: 0} dia(s) 🔥")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Dominadas", "${o?.mastered ?: 0}/100", Modifier.weight(1f))
                StatTile("Acerto geral", if ((o?.attempts ?: 0) == 0) "–" else pct(o!!.accuracy), Modifier.weight(1f))
                StatTile("Tempo médio", secs(o?.avgTimeMs ?: 0), Modifier.weight(1f))
            }

            Button(onClick = onTrain, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Default.PlayArrow, null)
                Text("  Escolher treino", style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(onClick = onStartDirect, modifier = Modifier.fillMaxWidth()) {
                Text("Repetir última configuração (${vm.settings.config.mode.title})")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { quick(Mode.TREINO_INTELIGENTE) }, modifier = Modifier.weight(1f)) {
                    Text("Treino inteligente")
                }
                OutlinedButton(onClick = { quick(Mode.CONTRA_O_RELOGIO, 0) }, modifier = Modifier.weight(1f)) {
                    Text("Contra o relógio")
                }
            }
            OutlinedButton(onClick = onStats, modifier = Modifier.fillMaxWidth()) { Text("📊  Estatísticas, forças e fraquezas") }

            val weak = stats?.weakest.orEmpty().take(5)
            if (weak.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Para focar agora", style = MaterialTheme.typography.titleMedium)
                        weak.forEach {
                            Text("• ${it.fact.label} = ${it.fact.answer}   (${pct(it.accuracy)}, ${secs(it.avgTimeMs)})")
                        }
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(onClick = { quick(Mode.MAIS_ERRADOS_ALEATORIO, 15) }) { Text("Treinar os que mais errei") }
                    }
                }
            }
            stats?.insights?.firstOrNull()?.let {
                Text("💡 $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
