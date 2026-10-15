package com.alessandro.tabuada.ui.screens

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextOverflow
import com.alessandro.tabuada.domain.Learning
import com.alessandro.tabuada.domain.Gamification
import com.alessandro.tabuada.domain.Stage
import com.alessandro.tabuada.domain.Fact
import com.alessandro.tabuada.domain.Memory
import java.time.LocalDate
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    val mem = stats?.memory.orEmpty()
    val diagnosed = Learning.diagnosed(mem)
    val plan = remember(mem) { if (mem.isEmpty()) null else Learning.dailyPlan(mem, LocalDate.now()) }
    val counts = Learning.stageCounts(mem.ifEmpty { Fact.ALL.associateWith { Memory(it) } })
    val xp = stats?.xp ?: 0
    val level = Gamification.level(xp)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tabuada", fontWeight = FontWeight.Black) },
                actions = { IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Ajustes") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Cartão principal: jornada até dominar as 100 contas + a ação do dia
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(BrandOrange, BrandPink)))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sua jornada", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleSmall)
                        Text("${counts[Stage.DOMINADA] ?: 0} de 100", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                        Text("contas dominadas", color = Color.White.copy(alpha = 0.9f))
                        Text(
                            "Nível $level · $xp XP · 🔥 ${o?.currentDayStreak ?: 0}",
                            color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { (counts[Stage.DOMINADA] ?: 0) / 100f },
                            modifier = Modifier.size(84.dp), strokeWidth = 9.dp,
                            color = Color.White, trackColor = Color.White.copy(alpha = 0.3f),
                        )
                        Text("${counts[Stage.DOMINADA] ?: 0}%", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                val (title, sub, action) = when {
                    !diagnosed -> Triple(
                        "Comece pelo diagnóstico",
                        "As 55 contas uma vez cada (~4 min) para descobrir o que você já sabe de cor.",
                        { quick(Mode.DIAGNOSTICO) },
                    )
                    plan != null && plan.items.isNotEmpty() -> Triple(
                        "Treino do dia",
                        listOfNotNull(
                            plan.due.takeIf { it > 0 }?.let { "$it para revisar" },
                            plan.new.takeIf { it > 0 }?.let { "$it novas" },
                            "~${plan.minutes} min",
                        ).joinToString(" · "),
                        { quick(Mode.TREINO_DO_DIA) },
                    )
                    else -> Triple("Tudo em dia! 🎉", "Nada para revisar hoje. Quer um treino extra?", { quick(Mode.TREINO_INTELIGENTE) })
                }
                Button(
                    onClick = action,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Column(Modifier.padding(start = 8.dp).weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(sub, style = MaterialTheme.typography.labelMedium, color = Color(0xFF5E5A6B))
                    }
                }
            }

            // Segunda ação mais usada: escolher o treino. Cartão com cara de botão, logo abaixo do principal.
            Card(
                Modifier.fillMaxWidth().clickable(onClick = onTrain),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🧭", fontSize = 30.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Escolher outro treino", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Misturado, em ordem, contra o relógio e mais", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Onde cada conta está no caminho: barra empilhada + legenda
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("As 100 contas", fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(14.dp).clip(RoundedCornerShape(7.dp))) {
                        Stage.entries.reversed().forEach { st ->
                            val n = counts[st] ?: 0
                            if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(stageColor(st)))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Stage.entries.reversed().forEach { st ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(st)))
                                Text(" ${st.label}: ${counts[st] ?: 0}", style = MaterialTheme.typography.bodySmall, softWrap = false)
                            }
                        }
                    }
                }
            }

            val today = o?.todayAttempts ?: 0
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row {
                        Text("Meta de hoje", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("$today / $goal contas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { (today / goal.toFloat()).coerceAtMost(1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            if ((o?.attempts ?: 0) > 0) ReminderInviteCard(vm.settings, Modifier.fillMaxWidth())

            Text("Treinos rápidos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("🔁", "Repetir último", vm.settings.config.mode.title, Modifier.weight(1f), onStartDirect)
                QuickCard(Mode.CONTRA_O_RELOGIO.icon, "Contra o relógio", "quantas em 60 s?", Modifier.weight(1f)) { quick(Mode.CONTRA_O_RELOGIO, 0) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(Mode.MAIS_ERRADOS_ALEATORIO.icon, "Mais errados", "revise os erros", Modifier.weight(1f)) { quick(Mode.MAIS_ERRADOS_ALEATORIO, 15) }
                QuickCard(Mode.DIAGNOSTICO.icon, "Diagnóstico", "refazer o raio-x", Modifier.weight(1f)) { quick(Mode.DIAGNOSTICO) }
            }

            Card(Modifier.fillMaxWidth().clickable(onClick = onStats)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("📊", fontSize = 30.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Estatísticas e conquistas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val got = stats?.achievements.orEmpty().count { it.unlocked }
                        Text("Jornada, mapa 10×10, evolução · $got/${stats?.achievements?.size ?: 12} conquistas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
