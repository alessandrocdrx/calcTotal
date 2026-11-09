package io.github.alessandrocdrx.calctotal.ui.screens

import io.github.alessandrocdrx.calctotal.ui.components.icon
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import io.github.alessandrocdrx.calctotal.ui.components.brandChipColors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.QuestionGenerator
import io.github.alessandrocdrx.calctotal.domain.TrainingConfig
import io.github.alessandrocdrx.calctotal.domain.pct
import io.github.alessandrocdrx.calctotal.ui.components.SectionTitle
import io.github.alessandrocdrx.calctotal.ui.components.ScreenTopBar
import kotlin.math.roundToInt

private val STEPS = listOf("Tipo", "Tabuadas", "Resposta", "Começar")

/** Escolha do treino em passos: nível → tabuadas → como responder → resumo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(onBack: () -> Unit, onStart: () -> Unit, fromGame: Boolean = false, vm: StatsViewModel = viewModel()) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(vm.settings.config.let { if (it.mode == Mode.PERSONALIZADO) it.copy(mode = Mode.CRESCENTE) else it }) }
    var step by rememberSaveable { mutableIntStateOf(if (fromGame) 1 else 0) }
    val stats by vm.stats.collectAsState()
    val sessions by vm.sessions.collectAsState()
    var voiceDenied by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.animateScrollTo(0) }

    var pendingRead by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { config = config.copy(inputMethod = InputMethod.VOZ, readAloud = pendingRead); step = 3 } else voiceDenied = true
    }
    val preview = remember(config, stats) {
        if (config.mode == Mode.CONTRA_O_RELOGIO) -1
        else QuestionGenerator.plan(config, stats?.facts.orEmpty(), memory = stats?.memory.orEmpty()).count { !it.intro }
    }

    // Modos que montam as contas sozinhos pulam o passo "Tabuadas".
    val back: () -> Unit = {
        when {
            step == 0 -> onBack()
            step == 2 && !config.mode.usesTables -> step = 0
            else -> step -= 1
        }
    }
    val pickMode: (Mode) -> Unit = { m -> config = config.copy(mode = m); step = if (m.usesTables) 1 else 2 }
    BackHandler(onBack = back)

    Scaffold(
        topBar = {
            // A seta do topo sempre leva ao Início; o "← Voltar" de baixo volta um passo.
            ScreenTopBar("Treinar", onBack)
        },
        bottomBar = {
            val label = when (step) {
                1 -> if (config.tables.isEmpty()) "Escolha pelo menos uma tabuada" else "Próximo →"
                3 -> when (preview) {
                    -1 -> "▶ Começar (${config.sprintSeconds}s)"
                    0 -> "Nada para treinar com essa escolha"
                    else -> "▶ Começar · $preview perguntas"
                }
                else -> null
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    OutlinedButton(onClick = back, modifier = Modifier.weight(1f).height(56.dp)) { Text("← Voltar") }
                }
                if (label != null) {
                    Button(
                        onClick = {
                            if (step == 1) step = 2 else { vm.settings.config = config; onStart() }
                        },
                        enabled = if (step == 1) config.tables.isNotEmpty() else preview != 0,
                        modifier = Modifier.weight(2f).height(56.dp),
                    ) { Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1) }
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Stepper(step, skipTables = !config.mode.usesTables, canGoAhead = !config.mode.usesTables || config.tables.isNotEmpty()) { step = it }
            HorizontalDivider()
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                when (step) {
                    0 -> {
                        Title("Qual treino?", "Toque para escolher e seguir.")
                        SectionTitle("Recomendado para dominar tudo")
                        listOf(Mode.TREINO_DO_DIA, Mode.DIAGNOSTICO).forEach { m ->
                            ModeCard(m, config.mode == m, null) { pickMode(m) }
                        }
                        SectionTitle("Desafios")
                        Mode.selectable.filter { it.isLevel }.forEach { m ->
                            val played = sessions.filter { it.mode == m.name && it.answered > 0 }
                            ModeCard(
                                m, config.mode == m,
                                if (played.isEmpty()) null
                                else "Jogado ${played.size}× · melhor: ${pct(played.maxOf { it.correctCount.toDouble() / it.answered })}",
                            ) { pickMode(m) }
                        }
                        SectionTitle("Extras")
                        Mode.selectable.filter { !it.isLevel && it.usesTables }.forEach { m ->
                            ModeCard(m, config.mode == m, null) { pickMode(m) }
                        }
                    }
                    1 -> TablesStep(config) { config = it }
                    2 -> {
                        Title("Como você vai responder?", "Toque para escolher e seguir.")
                        ChoiceCard("⌨️ Digitando", "Teclado numérico na tela.", config.inputMethod == InputMethod.TECLADO) {
                            config = config.copy(inputMethod = InputMethod.TECLADO); step = 3
                        }
                        fun pickVoice(read: Boolean) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                config = config.copy(inputMethod = InputMethod.VOZ, readAloud = read); step = 3
                            } else { pendingRead = read; permission.launch(Manifest.permission.RECORD_AUDIO) }
                        }
                        ChoiceCard(
                            "🎤 Falando · na hora",
                            "Responda assim que a conta aparecer. O cronômetro começa junto com a conta.",
                            config.inputMethod == InputMethod.VOZ && !config.readAloud,
                        ) { pickVoice(false) }
                        ChoiceCard(
                            "🔊 Falando · o app lê antes",
                            "O app lê a conta em voz alta e o cronômetro só começa quando a leitura termina.",
                            config.inputMethod == InputMethod.VOZ && config.readAloud,
                        ) { pickVoice(true) }
                        Text(
                            "Fale só o número (\"cinquenta e seis\"). Diga \"pular\" para passar. Digitar também vale.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (voiceDenied) Text("Sem permissão do microfone não dá para responder falando.", color = MaterialTheme.colorScheme.error)
                    }
                    else -> SummaryStep(config, onEdit = { step = it }) { config = it }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** As etapas também são botões: dá para voltar ou pular para frente, se a escolha já permite. */
@Composable
private fun Stepper(step: Int, skipTables: Boolean, canGoAhead: Boolean, onStep: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp)) {
        STEPS.forEachIndexed { i, t ->
            val skipped = skipTables && i == 1
            val done = i < step && !skipped
            val current = i == step
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(enabled = i != step && !skipped && (i < step || i <= 1 || canGoAhead)) { onStep(i) }.padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(
                        when {
                            current -> MaterialTheme.colorScheme.primary
                            done -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when { skipped -> "–"; done -> "✓"; else -> "${i + 1}" }, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        color = if (current) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(t, style = MaterialTheme.typography.labelSmall, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun Title(text: String, sub: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TablesStep(config: TrainingConfig, onChange: (TrainingConfig) -> Unit) {
    Title("Quais tabuadas?", "Toque nos números para ligar ou desligar.")
    (0..1).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).map { row * 5 + it }.forEach { t ->
                val on = t in config.tables
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onChange(config.copy(tables = if (on) config.tables - t else config.tables + t)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$t", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onChange(config.copy(tables = (1..10).toSet())) }, modifier = Modifier.weight(1f)) { Text("Todas") }
        OutlinedButton(onClick = { onChange(config.copy(tables = emptySet())) }, modifier = Modifier.weight(1f)) { Text("Nenhuma") }
    }
    SectionTitle("Multiplicar de ${config.minMultiplier} a ${config.maxMultiplier}")
    RangeSlider(
        value = config.minMultiplier.toFloat()..config.maxMultiplier.toFloat(),
        onValueChange = { r -> onChange(config.copy(minMultiplier = r.start.roundToInt(), maxMultiplier = r.endInclusive.roundToInt())) },
        valueRange = 1f..10f,
        steps = 8,
    )
    if (config.mode.usesQuestionCount) {
        SectionTitle("Quantas perguntas?")
        ChipChoice(listOf(10, 20, 30, 50, 0), config.questionCount, { if (it == 0) "Todas" else "$it" }) {
            onChange(config.copy(questionCount = it))
        }
    }
    if (config.mode == Mode.CONTRA_O_RELOGIO) {
        SectionTitle("Duração")
        ChipChoice(listOf(30, 60, 120, 300), config.sprintSeconds, { if (it < 60) "${it}s" else "${it / 60} min" }) {
            onChange(config.copy(sprintSeconds = it))
        }
    }
}

@Composable
private fun SummaryStep(config: TrainingConfig, onEdit: (Int) -> Unit, onChange: (TrainingConfig) -> Unit) {
    Title("Tudo pronto")
    val tables = if (config.tables.size == 10) "todas" else config.tables.sorted().joinToString(", ")
    SummaryRow("Treino", config.mode.title) { onEdit(0) }
    if (config.mode.usesTables) SummaryRow(
        "Tabuadas",
        "$tables · ×${config.minMultiplier} a ×${config.maxMultiplier}" +
            (if (config.mode.usesQuestionCount) " · ${if (config.questionCount == 0) "todas as" else config.questionCount} perguntas" else "") +
            (if (config.mode == Mode.CONTRA_O_RELOGIO) " · ${config.sprintSeconds}s" else ""),
    ) { onEdit(1) }
    if (config.mode == Mode.DIAGNOSTICO) {
        Text(
            "Até 10 s por conta, sem dicas e sem repetir: o objetivo é medir o que já está de cor.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    SummaryRow(
        "Resposta",
        when {
            config.inputMethod == InputMethod.TECLADO -> "⌨️ Digitando"
            config.readAloud -> "🔊 Falando · o app lê antes"
            else -> "🎤 Falando · na hora"
        },
    ) { onEdit(2) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            run {
                // Liga/desliga a mistura sem voltar ao passo "Tipo" (os dois modos só diferem nisso).
                if (config.mode == Mode.CADA_TABUADA_ALEATORIA || config.mode == Mode.TODAS_ALEATORIAS) {
                    val mixed = config.mode == Mode.TODAS_ALEATORIAS
                    ToggleRow(
                        "Misturar as tabuadas",
                        if (mixed) "Ligado: as tabuadas vêm todas misturadas" else "Desligado: termina uma tabuada antes da próxima",
                        mixed,
                    ) {
                        onChange(config.copy(mode = if (it) Mode.TODAS_ALEATORIAS else Mode.CADA_TABUADA_ALEATORIA, questionCount = 0))
                    }
                }
                // Na voz, ler ou não a pergunta já foi escolhido no passo "Resposta".
                if (config.inputMethod == InputMethod.TECLADO) {
                    ToggleRow("Ler a pergunta em voz alta", "O cronômetro começa ao terminar a leitura", config.readAloud) {
                        onChange(config.copy(readAloud = it))
                    }
                }
                if (config.mode != Mode.CONTRA_O_RELOGIO && config.mode != Mode.DIAGNOSTICO) {
                    ToggleRow(
                        "Refazer os erros",
                        if (config.mode == Mode.TREINO_DO_DIA) "A conta errada volta 3 perguntas depois" else "Cada conta errada volta até 2 vezes, mais adiante",
                        config.repeatMistakes,
                    ) {
                        onChange(config.copy(repeatMistakes = it))
                    }
                }
                if (config.mode != Mode.DIAGNOSTICO) SectionTitle("Tempo limite por pergunta")
                if (config.mode != Mode.DIAGNOSTICO) ChipChoice(listOf(0, 3, 5, 8, 10, 15), config.timeLimitSeconds, { if (it == 0) "Sem limite" else "${it}s" }) {
                    onChange(config.copy(timeLimitSeconds = it))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, fontWeight = FontWeight.Bold)
            }
            Text("Mudar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ChoiceCard(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ModeCard(mode: Mode, selected: Boolean, info: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) { Text(mode.icon, fontSize = 24.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                mode.level?.let {
                    Text("DESAFIO $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(mode.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(mode.description, style = MaterialTheme.typography.bodySmall)
                if (info != null) Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text("›", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipChoice(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o -> FilterChip(colors = brandChipColors(), selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
