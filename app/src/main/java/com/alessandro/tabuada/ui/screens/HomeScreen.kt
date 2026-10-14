package com.alessandro.tabuada.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.alessandro.tabuada.ui.components.icon
import com.alessandro.tabuada.ui.theme.BrandOrange
import com.alessandro.tabuada.ui.theme.BrandPink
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
import androidx.compose.material3.MaterialTheme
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
                title = { Text("Tabuada", fontWeight = FontWeight.Black) },
                actions = { IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Ajustes") } },
            )
        },
        bottomBar = {
            Column(Modifier.padding(16.dp)) {
                Button(onClick = onTrain, modifier = Modifier.fillMaxWidth().height(60.dp)) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text("  Treinar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Cabeçalho com a meta do dia, nas cores do ícone
            val today = o?.todayAttempts ?: 0
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(BrandOrange, BrandPink)))
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Meta de hoje", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleSmall)
                        Text("$today / $goal", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                        val todayAcc = if (today == 0) "–" else pct((o?.todayCorrect ?: 0).toDouble() / today)
                        Text("Acerto hoje $todayAcc", color = Color.White.copy(alpha = 0.9f))
                        Text("🔥 ${o?.currentDayStreak ?: 0} dia(s) seguidos", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { (today / goal.toFloat()).coerceAtMost(1f) },
                            modifier = Modifier.size(84.dp), strokeWidth = 9.dp,
                            color = Color.White, trackColor = Color.White.copy(alpha = 0.3f),
                        )
                        Text("${(100 * today / goal).coerceAtMost(100)}%", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Dominadas", "${o?.mastered ?: 0}/100", Modifier.weight(1f))
                StatTile("Acerto", if ((o?.attempts ?: 0) == 0) "–" else pct(o!!.accuracy), Modifier.weight(1f))
                StatTile("Tempo médio", secs(o?.avgTimeMs ?: 0), Modifier.weight(1f))
            }

            Text("Treinos rápidos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("🔁", "Repetir último", vm.settings.config.mode.title, Modifier.weight(1f), onStartDirect)
                QuickCard(Mode.TREINO_INTELIGENTE.icon, "Inteligente", "foca no que precisa", Modifier.weight(1f)) { quick(Mode.TREINO_INTELIGENTE) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(Mode.CONTRA_O_RELOGIO.icon, "Contra o relógio", "quantas em 60 s?", Modifier.weight(1f)) { quick(Mode.CONTRA_O_RELOGIO, 0) }
                QuickCard(Mode.MAIS_ERRADOS_ALEATORIO.icon, "Mais errados", "revise os erros", Modifier.weight(1f)) { quick(Mode.MAIS_ERRADOS_ALEATORIO, 15) }
            }

            Card(Modifier.fillMaxWidth().clickable(onClick = onStats)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("📊", fontSize = 30.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Estatísticas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Forças, fraquezas, mapa 10×10 e evolução", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            val weak = stats?.weakest.orEmpty().take(5)
            if (weak.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("🎯 Para focar agora", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        weak.forEach {
                            Row {
                                Text("${it.fact.label} = ${it.fact.answer}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                Text("${pct(it.accuracy)} · ${secs(it.avgTimeMs)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FilledTonalButton(onClick = { quick(Mode.MAIS_ERRADOS_ALEATORIO, 15) }, modifier = Modifier.padding(top = 6.dp)) {
                            Text("Treinar esses agora")
                        }
                    }
                }
            }
            stats?.insights?.firstOrNull()?.let {
                Text("💡 $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QuickCard(icon: String, title: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Text(icon, fontSize = 26.sp)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f), maxLines = 1)
        }
    }
}
