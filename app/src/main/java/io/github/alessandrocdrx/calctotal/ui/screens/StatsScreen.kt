package io.github.alessandrocdrx.calctotal.ui.screens

import io.github.alessandrocdrx.calctotal.domain.Stage
import io.github.alessandrocdrx.calctotal.domain.Learning
import io.github.alessandrocdrx.calctotal.domain.Memory
import io.github.alessandrocdrx.calctotal.domain.Gamification
import io.github.alessandrocdrx.calctotal.domain.Tips
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.style.TextOverflow
import io.github.alessandrocdrx.calctotal.ui.components.icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import io.github.alessandrocdrx.calctotal.ui.components.brandChipColors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import io.github.alessandrocdrx.calctotal.ui.components.ScreenTopBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.data.SessionEntity
import io.github.alessandrocdrx.calctotal.domain.AllStats
import io.github.alessandrocdrx.calctotal.domain.Fact
import io.github.alessandrocdrx.calctotal.domain.FactStats
import io.github.alessandrocdrx.calctotal.domain.GroupStats
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mastery
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.StatsCalculator
import androidx.compose.material3.OutlinedButton
import io.github.alessandrocdrx.calctotal.domain.pct
import io.github.alessandrocdrx.calctotal.domain.secs
import io.github.alessandrocdrx.calctotal.ui.components.BarRow
import io.github.alessandrocdrx.calctotal.ui.components.ColumnChart
import io.github.alessandrocdrx.calctotal.ui.components.HistoryDots
import io.github.alessandrocdrx.calctotal.ui.components.LineChart
import io.github.alessandrocdrx.calctotal.ui.components.SectionTitle
import io.github.alessandrocdrx.calctotal.ui.components.StatTile
import io.github.alessandrocdrx.calctotal.ui.theme.Bad
import io.github.alessandrocdrx.calctotal.ui.theme.Good
import io.github.alessandrocdrx.calctotal.ui.theme.Untrained
import io.github.alessandrocdrx.calctotal.ui.theme.scoreColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onHome: () -> Unit, onTrain: () -> Unit, onOpenSession: (Long) -> Unit, onTrainFact: () -> Unit = {}, vm: StatsViewModel = viewModel()) {
    val stats by vm.stats.collectAsState()
    val sessions by vm.sessions.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<Fact?>(null) }
    val tabs = listOf("Jornada", "Resumo", "Mapa 10×10", "Evolução", "Histórico")

    Scaffold(
        topBar = {
            // Progresso é uma das abas de baixo, como no Início: o nome e as abas são os mesmos.
            ScreenTopBar("Progresso")
        },
        bottomBar = { MainTabs(selected = 2, onHome = onHome, onTrain = onTrain, onStats = {}) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            val s = stats
            if (s == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Calculando…") }
                return@Column
            }
            if (s.overview.attempts == 0 && tab in 1..3) {
                Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Nenhuma resposta ainda. Faça um treino e volte aqui!", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onTrain) { Text("Começar a treinar") }
                }
                return@Column
            }
            when (tab) {
                0 -> JourneyTab(s)
                1 -> SummaryTab(s) { detail = it }
                2 -> MapTab(s) { detail = it }
                3 -> EvolutionTab(s)
                4 -> HistoryTab(sessions, onOpenSession, onTrain)
            }
        }
    }
    detail?.let { f -> stats?.facts?.get(f)?.let { FactDialog(it, stats!!, onTrain = {
        vm.settings.config = vm.settings.config.copy(mode = Mode.PERSONALIZADO, customFacts = listOf(it.fact))
        detail = null; onTrainFact()
    }) { detail = null } } }
}

@Composable
private fun TabColumn(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryTab(s: AllStats, onFact: (Fact) -> Unit) = TabColumn {
    val o = s.overview
    var more by rememberSaveable { mutableStateOf(false) }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile("Respostas", "${o.attempts}", Modifier.weight(1f), "${o.sessions} sessões")
        StatTile("Acerto", pct(o.accuracy), Modifier.weight(1f), "${o.attempts - o.correct} erros")
        // mediana: uma resposta muito demorada (distração) não estraga o número
        StatTile("Tempo por conta", secs(o.medianTimeMs), Modifier.weight(1f), "média ${secs(o.avgTimeMs)}")
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile("Dominadas", "${o.mastered}/100", Modifier.weight(1f))
        StatTile("Dias seguidos", "${o.currentDayStreak}", Modifier.weight(1f), "recorde ${o.bestDayStreak}")
        StatTile("Tempo treinando", formatDuration(o.trainingMs), Modifier.weight(1f), "${o.daysTrained} dias")
    }

    SectionTitle("Esta semana × semana passada")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val lw = s.lastWeek; val pw = s.prevWeek
        val both = lw.attempts > 0 && pw.attempts > 0
        StatTile("Contas", "${lw.attempts}", Modifier.weight(1f), (if (lw.attempts > pw.attempts) "▲ " else if (lw.attempts < pw.attempts) "▼ " else "") + "antes ${pw.attempts}")
        StatTile("Acerto", if (lw.attempts == 0) "–" else pct(lw.accuracy), Modifier.weight(1f),
            if (pw.attempts == 0) "antes –" else (if (both) trend(lw.accuracy, pw.accuracy, true) else "") + "antes ${pct(pw.accuracy)}")
        StatTile("Tempo", secs(lw.medianTimeMs), Modifier.weight(1f),
            (if (both && lw.medianTimeMs > 0 && pw.medianTimeMs > 0) trend(lw.medianTimeMs.toDouble(), pw.medianTimeMs.toDouble(), false) else "") + "antes ${secs(pw.medianTimeMs)}")
    }

    if (s.retention.attempts > 0) {
        SectionTitle("Memória")
        BarRow("Lembrou", s.retention.accuracy.toFloat(), "${pct(s.retention.accuracy)} • ${s.retention.correct} de ${s.retention.attempts}", scoreColor(s.retention.accuracy), labelWidth = 72)
        Text(
            "Contas que voltaram para revisão dias depois e foram lembradas. É o número que mostra se está ficando na memória." +
                if (s.retention.attempts < StatsCalculator.MIN_SAMPLE) " Ainda são poucas revisões: o número vai ficar mais confiável." else "",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    SectionTitle("O que os dados dizem")
    s.insights.forEach { Text("💡 $it", Modifier.padding(vertical = 3.dp), style = MaterialTheme.typography.bodyMedium) }

    SectionTitle("Pontos fracos")
    if (s.weakest.isEmpty()) Text("Nenhum por enquanto!")
    s.weakest.forEach { FactRow(it, s.stageOf(it.fact), onFact) }
    SectionTitle("Pontos fortes")
    s.strongest.forEach { FactRow(it, s.stageOf(it.fact), onFact) }

    if (s.confusions.isNotEmpty()) {
        SectionTitle("Erros mais comuns")
        s.confusions.forEach {
            Text("${it.fact.label} = ${it.fact.answer}, respondeu ${it.given} — ${it.count}×", Modifier.fillMaxWidth().clickable { onFact(it.fact) }.padding(vertical = 6.dp))
        }
    }

    Spacer(Modifier.height(16.dp))
    OutlinedButton(onClick = { more = !more }, modifier = Modifier.fillMaxWidth()) {
        Text(if (more) "Menos detalhes ▴" else "Mais detalhes ▾")
    }
    if (!more) return@TabColumn

    SectionTitle("Recordes")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile("Mais rápida", s.fastest?.let { secs(it.timeMs) } ?: "–", Modifier.weight(1f), s.fastest?.let { "${it.a} × ${it.b}" })
        StatTile("Melhor sessão", if (s.bestSessionAccuracy == 0.0) "–" else pct(s.bestSessionAccuracy), Modifier.weight(1f), "10+ contas")
        StatTile("Acertos seguidos", "${o.bestAnswerStreak}", Modifier.weight(1f), "maior sessão ${s.longestSession}")
    }

    if (s.byInput.size > 1 || s.byInput.containsKey(InputMethod.VOZ.name)) {
        SectionTitle("Teclado × Voz")
        InputMethod.entries.forEach { m ->
            s.byInput[m.name]?.let { g -> GroupLine(m.label, g) }
        }
    }

    if (s.byPosition.size > 1) {
        SectionTitle("Cansaço (acerto ao longo da sessão)")
        s.byPosition.forEach { g ->
            val label = if (g.key >= 30) "31+" else "${g.key + 1}-${g.key + 10}"
            GroupLine(label, g)
        }
    }

    val modes = Mode.entries.mapNotNull { m -> s.byMode[m.name]?.takeIf { it.attempts > 0 }?.let { m to it } }
    if (modes.isNotEmpty()) {
        SectionTitle("Por tipo de treino")
        modes.forEach { (m, g) -> GroupLine(m.icon, g) }
        Text(modes.joinToString("  ") { (m, _) -> "${m.icon} ${m.title}" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (s.byWeekday.any { it.attempts > 0 }) {
        SectionTitle("Dia da semana")
        val names = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
        s.byWeekday.filter { it.attempts > 0 }.forEach { g -> GroupLine(names[g.key - 1], g) }
    }

    val hours = s.byHour.filter { it.attempts > 0 }
    if (hours.isNotEmpty()) {
        SectionTitle("Horário do treino (respostas por hora)")
        ColumnChart(
            s.byHour.map { it.attempts.toFloat() },
            (0..23).map { if (it % 3 == 0) "$it" else "" },
            MaterialTheme.colorScheme.primary,
        )
        hours.filter { it.reliable }.maxByOrNull { it.accuracy }?.let {
            Text("Melhor acerto às ${it.key}h (${pct(it.accuracy)})", style = MaterialTheme.typography.bodySmall)
        }
    }
    Text(
        "Barras em cinza têm menos de ${StatsCalculator.MIN_SAMPLE} respostas: ainda é cedo para confiar na porcentagem.",
        Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Em palavras, porque no tempo "subir" é piorar: "melhor, " / "pior, " / "" se igual. */
private fun trend(now: Double, before: Double, higherIsBetter: Boolean): String = when {
    now == before -> ""
    (now > before) == higherIsBetter -> "melhor, "
    else -> "pior, "
}

/** Acerto e tempo típico de um grupo; em cinza quando ainda há poucas respostas para confiar. */
@Composable
private fun GroupLine(label: String, g: GroupStats, extra: String = "") {
    if (g.attempts == 0) BarRow(label, 0f, "sem treino", Untrained)
    else BarRow(label, g.accuracy.toFloat(), "${pct(g.accuracy)} • ${secs(g.medianTimeMs)}$extra", if (g.reliable) scoreColor(g.accuracy) else Untrained)
}

@Composable
private fun FactRow(f: FactStats, stage: Stage, onFact: (Fact) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onFact(f.fact) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${f.fact.label} = ${f.fact.answer}", Modifier.width(120.dp), fontWeight = FontWeight.SemiBold)
        Text("${pct(f.accuracy)} de ${f.attempts}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(secs(f.medianTimeMs), Modifier.width(52.dp), style = MaterialTheme.typography.bodySmall)
        Text(stage.label, color = stageColor(stage), style = MaterialTheme.typography.labelMedium)
    }
}

fun AllStats.stageOf(f: Fact): Stage = memory[f]?.stage ?: Stage.NOVA

fun stageColor(s: Stage): Color = when (s) {
    Stage.NOVA -> Color(0xFF9E9AA8)
    Stage.APRENDENDO -> Color(0xFFE08A1E)
    Stage.REVISANDO -> Color(0xFF3F7FD9)
    Stage.DOMINADA -> Good
}

@Composable
private fun JourneyTab(s: AllStats) = TabColumn {
    val counts = Learning.stageCounts(s.memory.ifEmpty { Fact.ALL.associateWith { Memory(it) } })
    val mastered = counts[Stage.DOMINADA] ?: 0
    Spacer(Modifier.height(12.dp))
    Text("$mastered de 100 contas dominadas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    LinearProgressIndicator(
        progress = { mastered / 100f },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(10.dp).clip(RoundedCornerShape(5.dp)),
        color = Good,
    )
    val level = Gamification.level(s.xp)
    val from = Gamification.levelStart(level)
    val to = Gamification.levelStart(level + 1)
    Text("Nível $level · ${s.xp} XP · faltam ${to - s.xp} XP para o nível ${level + 1}", style = MaterialTheme.typography.bodyMedium)
    LinearProgressIndicator(
        progress = { (s.xp - from).toFloat() / (to - from) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    )

    s.daysToMasterAll?.takeIf { it > 0 }?.let {
        Text(
            "🏁 No ritmo das últimas 2 semanas: cerca de $it ${if (it == 1) "dia" else "dias"} para dominar as 100.",
            Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
        )
    }

    SectionTitle("Onde cada conta está")
    Stage.entries.forEach { st -> BarRow(st.label, (counts[st] ?: 0) / 100f, "${counts[st] ?: 0}", stageColor(st), labelWidth = 112) }
    Text(
        "Nova → Aprendendo → Revisando → Dominada. Cada acerto rápido (até 3 s) no dia certo leva a conta adiante; um erro faz ela recomeçar.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SectionTitle("Revisões dos próximos dias")
    val fc = Learning.forecast(s.memory, LocalDate.now(), 7)
    ColumnChart(fc.map { it.toFloat() }, listOf("Hoje", "Am.", "+2", "+3", "+4", "+5", "+6"), MaterialTheme.colorScheme.primary)
    Text("Hoje: ${fc[0]} · amanhã: ${fc[1]}", style = MaterialTheme.typography.bodySmall)

    SectionTitle("Conquistas (${s.achievements.count { it.unlocked }}/${s.achievements.size})")
    s.achievements.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            pair.forEach { a ->
                Card(
                    Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (a.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (a.unlocked) a.icon else "🔒", fontSize = 24.sp)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(a.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(a.description, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    SectionTitle("Como o método funciona")
    listOf(
        "🧠 Lembrar fixa mais do que reler: toda conta é perguntada, nunca só mostrada.",
        "📆 Revisões espaçadas (1, 3, 7, 14, 30 dias) no momento em que você está quase esquecendo.",
        "🌱 Poucas contas novas por vez, cada uma com um truque para entender, não só decorar.",
        "🔀 Tabuadas misturadas: obriga o cérebro a buscar a resposta certa, não a seguir o ritmo.",
        "⚡ Dominar é responder em até 3 s, sem precisar calcular.",
        "😴 Treinos curtos todo dia rendem mais que um longo: o sono consolida a memória.",
    ).forEach { Text(it, Modifier.padding(vertical = 3.dp), style = MaterialTheme.typography.bodyMedium) }
}

fun masteryColor(m: Mastery): Color = when (m) {
    Mastery.NAO_TREINADO -> Color.Gray
    Mastery.FRACO -> Bad
    Mastery.APRENDENDO -> Color(0xFFE08A1E)
    Mastery.BOM -> Color(0xFF7CB342)
    Mastery.DOMINADO -> Good
}

private enum class MapMetric(val label: String) { DOMINIO("Etapa"), ACERTO("Acerto"), TEMPO("Tempo"), VOLUME("Treinos") }

@Composable
private fun MapTab(s: AllStats, onFact: (Fact) -> Unit) = TabColumn {
    var metric by rememberSaveable { mutableStateOf(MapMetric.DOMINIO) }
    Row(Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MapMetric.entries.forEach { m -> FilterChip(colors = brandChipColors(), selected = metric == m, onClick = { metric = m }, label = { Text(m.label) }) }
    }
    val maxAttempts = s.facts.values.maxOf { it.attempts }.coerceAtLeast(1)
    Text("Linhas = tabuada, colunas = multiplicador. Toque numa conta para detalhes.", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(8.dp))
    Row {
        Box(Modifier.weight(1f))
        (1..10).forEach { b -> Text("×$b", Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 10.sp) }
    }
    (1..10).forEach { a ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$a", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            (1..10).forEach { b ->
                val f = s.facts.getValue(Fact(a, b))
                val color = when {
                    f.attempts == 0 -> Untrained
                    metric == MapMetric.ACERTO -> scoreColor(f.accuracy)
                    // escala fixa: até 3 s é fluente (verde); 8 s ou mais é contar nos dedos (vermelho)
                    metric == MapMetric.TEMPO -> if (f.medianTimeMs == 0L) Bad else
                        scoreColor(1.0 - ((f.medianTimeMs - Learning.FLUENT_MS).toDouble() / 5000).coerceIn(0.0, 1.0))
                    metric == MapMetric.DOMINIO -> stageColor(s.stageOf(f.fact))
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f + 0.85f * f.attempts / maxAttempts)
                }
                val text = when {
                    f.attempts == 0 -> ""
                    metric == MapMetric.ACERTO -> "${(f.accuracy * 100).toInt()}"
                    metric == MapMetric.TEMPO -> if (f.medianTimeMs == 0L) "–" else "%.1f".format(f.medianTimeMs / 1000.0)
                    metric == MapMetric.DOMINIO -> "${f.fact.answer}"
                    else -> "${f.attempts}"
                }
                Box(
                    Modifier.weight(1f).aspectRatio(1f).padding(1.dp).clip(RoundedCornerShape(4.dp))
                        .background(color).clickable(onClickLabel = "Ver detalhes") { onFact(f.fact) }
                        .semantics { contentDescription = "${f.fact.label} = ${f.fact.answer}" }.testTag("celula_mapa"),
                    contentAlignment = Alignment.Center,
                ) { Text(text, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        when (metric) {
            MapMetric.ACERTO -> "% de acerto: vermelho = erra muito, verde = acerta sempre."
            MapMetric.TEMPO -> "Segundos por resposta certa (tempo típico): verde = até 3 s, de cor; vermelho = 8 s ou mais."
            MapMetric.DOMINIO -> "Verde = dominada, azul = revisando, laranja = aprendendo, cinza = nova."
            MapMetric.VOLUME -> "Quantas vezes cada conta já foi respondida."
        },
        style = MaterialTheme.typography.bodySmall,
    )
    SectionTitle("Por tabuada (acerto • tempo • dominadas)")
    s.tables.forEach { g -> GroupLine("do ${g.key}", g, " • ${g.mastered}/10") }
    SectionTitle("Por multiplicador (×1 a ×10)")
    s.multipliers.forEach { g -> GroupLine("×${g.key}", g, " • ${g.mastered}/10") }
    Text(
        "Barras em cinza têm menos de ${StatsCalculator.MIN_SAMPLE} respostas: ainda é cedo para confiar na porcentagem.",
        Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EvolutionTab(s: AllStats) = TabColumn {
    var range by rememberSaveable { mutableIntStateOf(30) }
    Row(Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(7, 30, 90, 0).forEach { r ->
            FilterChip(colors = brandChipColors(), selected = range == r, onClick = { range = r }, label = { Text(if (r == 0) "Tudo" else "$r dias") })
        }
    }
    val today = LocalDate.now()
    val days = if (range == 0) s.days else s.days.filter { !it.date.isBefore(today.minusDays(range.toLong() - 1)) }
    val fmt = DateTimeFormatter.ofPattern("dd/MM")
    val labels = days.map { fmt.format(it.date) }
    val curve = if (range == 0) s.masteredByDay else s.masteredByDay.filter { !it.first.isBefore(today.minusDays(range.toLong() - 1)) }
    SectionTitle("Contas dominadas")
    LineChart(curve.map { it.second.toFloat() }, curve.map { fmt.format(it.first) }, Good, minY = 0f, maxY = 100f) { "${it.toInt()}" }
    if (curve.size >= 2) {
        val gain = curve.last().second - curve.first().second
        Text(
            "De ${curve.first().second} para ${curve.last().second} no período (${if (gain >= 0) "+" else ""}$gain). É a linha que mais importa: ela só sobe com acerto rápido em dias diferentes.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    SectionTitle("Acerto por dia")
    LineChart(days.map { it.accuracy.toFloat() * 100 }, labels, Good, minY = 0f, maxY = 100f) { "${it.toInt()}%" }
    SectionTitle("Tempo por dia (respostas certas)")
    LineChart(days.map { if (it.avgTimeMs > 0) it.avgTimeMs / 1000f else null }, labels, MaterialTheme.colorScheme.primary, minY = 0f) {
        "%.1fs".format(it)
    }
    SectionTitle("Contas respondidas por dia")
    ColumnChart(days.map { it.attempts.toFloat() }, days.mapIndexed { i, d -> if (i % ((days.size + 4) / 5) == 0) fmt.format(d.date) else "" }, MaterialTheme.colorScheme.secondary)
    if (days.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        val best = days.filter { it.attempts >= 10 }.maxByOrNull { it.accuracy }
        best?.let { Text("Melhor dia: ${fmt.format(it.date)} com ${pct(it.accuracy)} em ${it.attempts} contas") }
        Text("Total no período: ${days.sumOf { it.attempts }} contas em ${days.size} dias")
    }
}

@Composable
private fun HistoryTab(sessions: List<SessionEntity>, onOpen: (Long) -> Unit, onTrain: () -> Unit) {
    val fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
    val list = sessions.filter { it.answered > 0 }
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Nenhuma sessão ainda")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onTrain) { Text("Começar a treinar") }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(list, key = { it.id }) { s ->
            val acc = s.correctCount.toDouble() / s.answered
            Column(Modifier.fillMaxWidth().clickable { onOpen(s.id) }.padding(vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fmt.format(Instant.ofEpochMilli(s.startedAt)), Modifier.width(96.dp), style = MaterialTheme.typography.bodySmall)
                    Text(
                        runCatching { Mode.valueOf(s.mode).title }.getOrDefault(s.mode),
                        Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1,
                    )
                    Text(pct(acc), color = scoreColor(acc), fontWeight = FontWeight.Bold)
                }
                Text(
                    "${s.answered} contas • ${secs(s.avgTimeMs)} • ${if (s.inputMethod == "VOZ") "🎤" else "⌨️"} • tabuadas ${s.tables}" +
                        (if (!s.completed) " • interrompida" else ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun FactDialog(f: FactStats, s: AllStats, onTrain: () -> Unit, onDismiss: () -> Unit) {
    val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onTrain) { Text("Treinar esta conta") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        title = { Text("${f.fact.label} = ${f.fact.answer}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val m = s.memory[f.fact]
                val st = s.stageOf(f.fact)
                Text(st.label, color = stageColor(st), fontWeight = FontWeight.Bold)
                if (m != null && m.lapses > 0) Text("Esquecida ${m.lapses}× depois de aprendida")
                m?.due?.let { d -> if (m.box > 0) Text("Próxima revisão: ${if (!d.isAfter(LocalDate.now())) "hoje" else DateTimeFormatter.ofPattern("dd/MM").format(d)}") }
                Text("💡 ${Tips.forFact(f.fact)}", style = MaterialTheme.typography.bodySmall)
                if (f.attempts == 0) {
                    Text("Nunca respondida.")
                    return@Column
                }
                Text("Tentativas: ${f.attempts} (${f.correct} certas, ${f.wrong} erradas)")
                Text("Acerto geral: ${pct(f.accuracy)} • últimas 10: ${pct(f.recentAccuracy)}")
                Text("Tempo típico: ${secs(f.medianTimeMs)} • média: ${secs(f.avgTimeMs)}")
                Text("Melhor tempo: ${secs(f.bestTimeMs)} • última: ${secs(f.lastTimeMs)}")
                Text("Acertos seguidos agora: ${f.currentStreak}")
                if (f.timeouts > 0) Text("Tempo esgotado: ${f.timeouts}×")
                Text("Última vez: ${fmt.format(Instant.ofEpochMilli(f.lastSeen))}")
                if (f.wrongAnswers.isNotEmpty()) {
                    Text("Respostas erradas: " + f.wrongAnswers.entries.sortedByDescending { it.value }
                        .joinToString { "${it.key} (${it.value}×)" })
                }
                Spacer(Modifier.height(4.dp))
                Text("Histórico (recente à direita):", style = MaterialTheme.typography.labelMedium)
                HistoryDots(f.history, Good, Bad)
                val inverse = s.facts[Fact(f.fact.b, f.fact.a)]
                if (inverse != null && inverse.fact != f.fact && inverse.attempts > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("Comparação com ${inverse.fact.label}: ${pct(inverse.accuracy)} • ${secs(inverse.avgTimeMs)}")
                }
            }
        },
    )
}
