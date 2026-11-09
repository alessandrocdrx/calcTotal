package io.github.alessandrocdrx.calctotal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.CalcTotalApp
import io.github.alessandrocdrx.calctotal.domain.Fact
import io.github.alessandrocdrx.calctotal.domain.Game
import io.github.alessandrocdrx.calctotal.domain.Gamification
import io.github.alessandrocdrx.calctotal.domain.Learning
import io.github.alessandrocdrx.calctotal.domain.Memory
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.Stage
import io.github.alessandrocdrx.calctotal.ui.components.AboutDialog
import io.github.alessandrocdrx.calctotal.ui.components.BrandTitle
import io.github.alessandrocdrx.calctotal.ui.components.HowItWorksDialog
import io.github.alessandrocdrx.calctotal.ui.components.MenuButton
import io.github.alessandrocdrx.calctotal.ui.components.MenuSheet
import io.github.alessandrocdrx.calctotal.ui.components.TourOverlay
import io.github.alessandrocdrx.calctotal.ui.components.TourSpot
import io.github.alessandrocdrx.calctotal.ui.components.WelcomeDialog
import io.github.alessandrocdrx.calctotal.ui.components.rememberTourState
import io.github.alessandrocdrx.calctotal.ui.components.tourSpot
import java.time.LocalDate

/**
 * Início: progresso compacto, o Treino do dia em destaque (a ação principal), os jogos à vista
 * e "Jogar de novo". Embaixo, as abas Início · Treinar · Progresso.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onTrain: () -> Unit,
    onGame: (Mode) -> Unit,
    onStartDirect: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    vm: StatsViewModel = viewModel(),
) {
    val app = LocalContext.current.applicationContext as CalcTotalApp
    val stats by vm.stats.collectAsState()
    val o = stats?.overview
    val goal = vm.settings.dailyGoal
    var menu by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }

    fun quick(mode: Mode, count: Int = 20) {
        vm.settings.config = vm.settings.config.copy(mode = mode, questionCount = count, tables = (1..10).toSet(), minMultiplier = 1, maxMultiplier = 10)
        onStartDirect()
    }

    val mem = stats?.memory.orEmpty()
    val diagnosed = Learning.diagnosed(mem)
    val plan = remember(mem) { if (mem.isEmpty()) null else Learning.dailyPlan(mem, LocalDate.now()) }
    val counts = Learning.stageCounts(mem.ifEmpty { Fact.ALL.associateWith { Memory(it) } })
    val mastered = counts[Stage.DOMINADA] ?: 0
    val xp = stats?.xp ?: 0
    val level = Gamification.level(xp)
    val streak = o?.currentDayStreak ?: 0

    val tour = rememberTourState()
    var welcomeSeen by rememberSaveable { mutableStateOf(vm.settings.welcomeSeen) }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(title = { BrandTitle() }, actions = { MenuButton(Modifier.tourSpot(tour, TourSpot.MENU)) { menu = true } })
        },
        bottomBar = {
            Box(Modifier.tourSpot(tour, TourSpot.ABAS)) { MainTabs(selected = 0, onHome = {}, onTrain = onTrain, onStats = onStats) }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(0.dp))
            // Progresso compacto: contas dominadas, sequência, nível e a meta de hoje
            Column(
                Modifier.fillMaxWidth().tourSpot(tour, TourSpot.PROGRESSO).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$mastered de 100 dominadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Pill("🔥 $streak ${if (streak == 1) "dia" else "dias"}", Color(0xFFE8642C))
                            Pill("Nível $level · $xp XP", MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { mastered / 100f }, modifier = Modifier.size(54.dp), strokeWidth = 6.dp,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Text("$mastered%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                val today = o?.todayAttempts ?: 0
                Text(
                    "Meta de hoje: $today de $goal contas${if (today >= goal) " ✓" else ""}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { (today / goal.toFloat()).coerceAtMost(1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }

            // A ação principal da tela: diagnóstico, treino do dia ou treino extra
            val (tag, title, sub) = when {
                !diagnosed -> Triple("Comece aqui", "Diagnóstico", "As 55 contas diferentes, uma vez cada (~4 min). 6×7 e 7×6 contam como 2 das 100")
                plan != null && plan.items.isNotEmpty() -> Triple(
                    "Recomendado hoje", "Treino do dia",
                    listOfNotNull(
                        plan.due.takeIf { it > 0 }?.let { "$it para revisar" },
                        plan.new.takeIf { it > 0 }?.let { "$it ${if (it == 1) "nova" else "novas"}" },
                        "~${plan.minutes} min",
                    ).joinToString(" · "),
                )
                else -> Triple("Tudo em dia hoje 🎉", "Treino extra", "Um treino rápido nos seus pontos fracos")
            }
            val dailyMode = when { !diagnosed -> Mode.DIAGNOSTICO; plan != null && plan.items.isNotEmpty() -> Mode.TREINO_DO_DIA; else -> Mode.TREINO_INTELIGENTE }
            Row(
                Modifier.fillMaxWidth().tourSpot(tour, TourSpot.TREINO_DO_DIA).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF5B2BE0), Color(0xFF8A3FD6), Color(0xFFC2479E))))
                    .clickable { quick(dailyMode) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tag.uppercase(), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    Text(sub, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall)
                }
                Box(Modifier.padding(start = 12.dp).size(52.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, "Começar", tint = Color(0xFF5B2BE0), modifier = Modifier.size(30.dp))
                }
            }

            // O diagnóstico é recomendado, não obrigatório: quem prefere já começa aprendendo.
            if (!diagnosed) {
                TextButton(onClick = { quick(Mode.TREINO_DO_DIA) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Prefiro começar aprendendo aos poucos ›", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }

            // Os jogos ficam à vista; "Montar meu treino" leva à escolha completa
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "JOGOS", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onTrain, modifier = Modifier.tourSpot(tour, TourSpot.MONTAR)) { Text("Montar meu treino ›", fontWeight = FontWeight.Bold) }
            }
            Column(Modifier.tourSpot(tour, TourSpot.JOGOS), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Game.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { g -> GameTile(g, Modifier.weight(1f).fillMaxHeight()) { onGame(g.mode) } }
                    }
                }
            }

            if (vm.settings.hasLastConfig) {
                val c = vm.settings.config
                Card(
                    onClick = onStartDirect, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🔁", fontSize = 22.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text("Jogar de novo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                c.mode.title + if (c.mode.usesTables) " · " + tablesLabel(c.tables) else "",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("›", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if ((o?.attempts ?: 0) > 0) ReminderInviteCard(vm.settings, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
    }
        TourOverlay(tour) {}
    }

    // Primeira vez no app (sem nenhuma resposta ainda): boas-vindas com o diagnóstico, só olhar ou o tour
    if (!welcomeSeen && !tour.running && stats != null && (o?.attempts ?: 0) == 0) {
        fun seen() { welcomeSeen = true; vm.settings.welcomeSeen = true }
        WelcomeDialog(
            onDiagnosis = { seen(); quick(Mode.DIAGNOSTICO) },
            onExplore = { seen() },
            onTour = { seen(); tour.start() },
        )
    }

    if (menu) {
        MenuSheet(
            theme = app.theme.value,
            onTheme = { app.setTheme(it) },
            onSettings = { menu = false; onSettings() },
            onHow = { menu = false; dialog = "how" },
            onTour = { menu = false; tour.start() },
            onAbout = { menu = false; dialog = "about" },
            onDismiss = { menu = false },
        )
    }
    when (dialog) {
        "how" -> HowItWorksDialog { dialog = null }
        "about" -> AboutDialog(appVersion(app)) { dialog = null }
    }
}

private fun appVersion(app: CalcTotalApp): String =
    runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull() ?: "1.0"

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text, Modifier.clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 10.dp, vertical = 2.dp),
        color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
    )
}

@Composable
private fun GameTile(g: Game, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier.heightIn(min = 96.dp), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Text(g.icon, fontSize = 19.sp)
            }
            Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(g.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** "1 a 6, 8 a 10" em vez de "1, 2, 3, 4, 5, 6, 8, 9, 10". */
fun tablesLabel(tables: Set<Int>): String {
    val t = tables.sorted()
    if (t.size == 10) return "todas as tabuadas"
    if (t.isEmpty()) return "nenhuma tabuada"
    val parts = mutableListOf<String>()
    var i = 0
    while (i < t.size) {
        var j = i
        while (j + 1 < t.size && t[j + 1] == t[j] + 1) j++
        parts += when { j - i >= 2 -> "${t[i]} a ${t[j]}"; j > i -> "${t[i]}, ${t[j]}"; else -> "${t[i]}" }
        i = j + 1
    }
    return (if (t.size == 1) "tabuada do " else "tabuadas ") + parts.joinToString(", ")
}

private val ChartIcon: ImageVector = ImageVector.Builder("progresso", 24.dp, 24.dp, 24f, 24f).path(
    stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
) {
    moveTo(4f, 20f); lineTo(4f, 10f); moveTo(10f, 20f); lineTo(10f, 4f); moveTo(16f, 20f); lineTo(16f, 12f); moveTo(22f, 20f); lineTo(2f, 20f)
}.build()

/** Abas de baixo: Início · Treinar · Progresso. */
@Composable
fun MainTabs(selected: Int, onHome: () -> Unit, onTrain: () -> Unit, onStats: () -> Unit) {
    // O destaque da aba usa o roxo da marca (o padrão do Material puxaria o laranja secundário).
    val colors = NavigationBarItemDefaults.colors(
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    NavigationBar {
        NavigationBarItem(selected = selected == 0, onClick = onHome, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Início") }, colors = colors)
        NavigationBarItem(selected = selected == 1, onClick = onTrain, icon = { Icon(Icons.Default.PlayArrow, null) }, label = { Text("Treinar") }, colors = colors)
        NavigationBarItem(selected = selected == 2, onClick = onStats, icon = { Icon(ChartIcon, null) }, label = { Text("Progresso") }, colors = colors)
    }
}
