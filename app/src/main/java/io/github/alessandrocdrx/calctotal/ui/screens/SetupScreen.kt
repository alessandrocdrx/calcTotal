package io.github.alessandrocdrx.calctotal.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.domain.Game
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.QuestionGenerator
import io.github.alessandrocdrx.calctotal.domain.TrainingConfig
import io.github.alessandrocdrx.calctotal.domain.pct
import io.github.alessandrocdrx.calctotal.ui.components.FitText
import io.github.alessandrocdrx.calctotal.ui.components.ScreenTopBar
import io.github.alessandrocdrx.calctotal.ui.components.SectionTitle
import io.github.alessandrocdrx.calctotal.ui.components.brandChipColors
import io.github.alessandrocdrx.calctotal.ui.components.icon
import kotlin.math.roundToInt

/** As variações de "Pontos fracos": o mesmo jogo, mudando só o que entra nele. */
private val WEAK_CHOICES = listOf(
    Mode.MAIS_ERRADOS_ALEATORIO to "Mais errei",
    Mode.MAIS_LENTOS to "Mais lentas",
    Mode.SO_ERROS_EM_ORDEM to "Erradas, em ordem",
    Mode.TREINO_INTELIGENTE to "Sorteio esperto",
)

/**
 * Escolha do treino em dois passos: (0) qual treino; (1) tabuadas, como responder e Começar.
 * O resto (ordem, quantidade, tempo limite…) já vem com um padrão bom e fica em "Mais opções".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(onBack: () -> Unit, onStart: () -> Unit, fromGame: Boolean = false, vm: StatsViewModel = viewModel()) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(vm.settings.config.let { if (it.mode == Mode.PERSONALIZADO) it.copy(mode = Mode.CRESCENTE) else it }) }
    var step by rememberSaveable { mutableIntStateOf(if (fromGame) 1 else 0) }
    var more by rememberSaveable { mutableStateOf(false) }
    val stats by vm.stats.collectAsState()
    val sessions by vm.sessions.collectAsState()
    var voiceDenied by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.animateScrollTo(0) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) config = config.copy(inputMethod = InputMethod.VOZ) else voiceDenied = true
    }
    val pickVoice = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            config = config.copy(inputMethod = InputMethod.VOZ)
        } else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    val preview = remember(config, stats) {
        if (config.mode == Mode.CONTRA_O_RELOGIO) -1
        else QuestionGenerator.plan(config, stats?.facts.orEmpty(), memory = stats?.memory.orEmpty()).count { !it.intro }
    }
    val noTables = config.mode.usesTables && config.tables.isEmpty()

    // Vindo de um jogo do Início, "voltar" volta para o Início; senão, volta para a lista de treinos.
    val back: () -> Unit = { if (step == 0 || fromGame) onBack() else step = 0 }
    BackHandler(onBack = back)

    Scaffold(
        topBar = { ScreenTopBar("Treinar", onBack) },
        bottomBar = {
            if (step == 1) {
                val label = when {
                    noTables -> "Escolha uma tabuada"
                    preview == -1 -> "▶ Começar (${duration(config.sprintSeconds)})"
                    preview == 0 -> "Nada para treinar aqui"
                    else -> "▶ Começar · $preview ${if (preview == 1) "pergunta" else "perguntas"}"
                }
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = back, modifier = Modifier.weight(1f).height(56.dp)) { Text("← Voltar", maxLines = 1) }
                    Button(
                        onClick = { vm.settings.config = config; onStart() },
                        enabled = !noTables && preview != 0,
                        modifier = Modifier.weight(2f).height(56.dp),
                    ) { FitText(label, MaterialTheme.typography.titleMedium) } // encolhe a letra em vez de cortar o texto
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            if (step == 0) {
                Title("Qual treino?", "Toque para escolher.")
                SectionTitle("Recomendado para dominar tudo")
                listOf(Mode.TREINO_DO_DIA, Mode.DIAGNOSTICO).forEach { m ->
                    PickCard(m.icon, m.title, m.description, config.mode == m, null) { config = config.copy(mode = m); step = 1 }
                }
                SectionTitle("Jogos")
                Game.entries.forEach { g ->
                    val played = sessions.filter { s -> s.answered > 0 && runCatching { Game.of(Mode.valueOf(s.mode)) }.getOrNull() == g }
                    PickCard(
                        g.icon, g.title, g.description, Game.of(config.mode) == g,
                        if (played.isEmpty()) null
                        else "Jogado ${played.size}× · melhor: ${pct(played.maxOf { it.correctCount.toDouble() / it.answered })}",
                    ) {
                        // quem já estava numa variação deste jogo (ex.: "10 → 1") continua nela
                        if (Game.of(config.mode) != g) config = config.copy(mode = g.mode)
                        step = 1
                    }
                }
            } else {
                ReadyStep(
                    config, preview, more, voiceDenied,
                    onChange = { config = it }, onPickMode = { step = 0 }, onMore = { more = !more }, onVoice = pickVoice,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun duration(seconds: Int) = if (seconds < 60) "${seconds}s" else "${seconds / 60} min"

@Composable
private fun Title(text: String, sub: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ReadyStep(
    config: TrainingConfig,
    preview: Int,
    more: Boolean,
    voiceDenied: Boolean,
    onChange: (TrainingConfig) -> Unit,
    onPickMode: () -> Unit,
    onMore: () -> Unit,
    onVoice: () -> Unit,
) {
    val mode = config.mode
    SummaryRow("${mode.icon} Treino", mode.title, onPickMode)
    when (mode) {
        Mode.DIAGNOSTICO -> Note("Até 10 s por conta, sem dicas e sem repetir: o objetivo é medir o que já está de cor.")
        Mode.TREINO_DO_DIA -> Note("O app escolhe as contas: as que estão na hora de revisar e poucas novas, com dica.")
        else -> Unit
    }
    if (preview == 0 && Game.of(mode) == Game.PONTOS_FRACOS) {
        Note("Ainda não há erros ou demoras registrados nessas tabuadas. Faça o Treino do dia ou um jogo Misturado primeiro.")
    }

    if (mode.usesTables) {
        Title("Quais tabuadas?", "Toque nos números para ligar ou desligar.")
        TablesGrid(config, onChange)
    }
    if (mode == Mode.CONTRA_O_RELOGIO) {
        SectionTitle("Quanto tempo?")
        ChipChoice(listOf(30, 60, 120, 300), config.sprintSeconds, ::duration) { onChange(config.copy(sprintSeconds = it)) }
    }

    SectionTitle("Como você vai responder?")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InputChoice("⌨️ Digitar", config.inputMethod == InputMethod.TECLADO, Modifier.weight(1f)) { onChange(config.copy(inputMethod = InputMethod.TECLADO)) }
        InputChoice("🎤 Falar", config.inputMethod == InputMethod.VOZ, Modifier.weight(1f), onVoice)
    }
    if (config.inputMethod == InputMethod.VOZ) Note("Fale só o número (\"cinquenta e seis\"). Diga \"pular\" para passar. Digitar também vale.")
    if (voiceDenied) Text("Sem permissão do microfone não dá para responder falando.", color = MaterialTheme.colorScheme.error)

    Spacer(Modifier.height(4.dp))
    OutlinedButton(onClick = onMore, modifier = Modifier.fillMaxWidth()) { Text(if (more) "Menos opções ▴" else "Mais opções ▾") }
    if (!more) {
        Note(optionsSummary(config))
        return
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            // As variações de cada jogo ficam aqui: eram modos separados que só mudavam um detalhe.
            when (Game.of(mode)) {
                Game.EM_ORDEM -> {
                    SectionTitle("Em que ordem?")
                    ChipChoice(listOf(Mode.CRESCENTE, Mode.DECRESCENTE), mode, { if (it == Mode.CRESCENTE) "1 → 10" else "10 → 1" }) { onChange(config.copy(mode = it)) }
                }
                Game.MISTURADO -> ToggleRow(
                    "Uma tabuada de cada vez", "Termina uma tabuada antes de passar para a próxima",
                    mode == Mode.CADA_TABUADA_ALEATORIA,
                ) { onChange(config.copy(mode = if (it) Mode.CADA_TABUADA_ALEATORIA else Mode.TODAS_ALEATORIAS)) }
                Game.PONTOS_FRACOS -> {
                    SectionTitle("Quais contas entram?")
                    ChipChoice(WEAK_CHOICES.map { it.first }, mode, { m -> WEAK_CHOICES.first { it.first == m }.second }) { onChange(config.copy(mode = it)) }
                }
                else -> Unit
            }
            if (mode.usesTables) {
                SectionTitle("Multiplicar de ${config.minMultiplier} a ${config.maxMultiplier}")
                RangeSlider(
                    value = config.minMultiplier.toFloat()..config.maxMultiplier.toFloat(),
                    onValueChange = { r -> onChange(config.copy(minMultiplier = r.start.roundToInt(), maxMultiplier = r.endInclusive.roundToInt())) },
                    valueRange = 1f..10f,
                    steps = 8,
                )
            }
            if (mode.usesQuestionCount) {
                SectionTitle("Quantas perguntas?")
                ChipChoice(listOf(10, 20, 30, 50, 0), config.questionCount, { if (it == 0) "Todas" else "$it" }) { onChange(config.copy(questionCount = it)) }
            }
            ToggleRow("Ler a pergunta em voz alta", "O cronômetro só começa quando a leitura termina", config.readAloud) {
                onChange(config.copy(readAloud = it))
            }
            if (mode != Mode.CONTRA_O_RELOGIO && mode != Mode.DIAGNOSTICO) {
                ToggleRow(
                    "Refazer os erros",
                    if (mode == Mode.TREINO_DO_DIA) "A conta errada volta 3 perguntas depois" else "Cada conta errada volta até 2 vezes, mais adiante",
                    config.repeatMistakes,
                ) { onChange(config.copy(repeatMistakes = it)) }
            }
            if (mode != Mode.DIAGNOSTICO) {
                SectionTitle("Tempo limite por pergunta")
                ChipChoice(listOf(0, 3, 5, 8, 10, 15), config.timeLimitSeconds, { if (it == 0) "Sem limite" else "${it}s" }) {
                    onChange(config.copy(timeLimitSeconds = it))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** O que está valendo nas opções recolhidas, numa linha. */
private fun optionsSummary(c: TrainingConfig): String = listOfNotNull(
    "×${c.minMultiplier} a ×${c.maxMultiplier}".takeIf { c.mode.usesTables },
    (if (c.questionCount == 0) "todas as perguntas" else "${c.questionCount} perguntas").takeIf { c.mode.usesQuestionCount },
    "lê em voz alta".takeIf { c.readAloud },
    (if (c.repeatMistakes) "refaz os erros" else "não refaz os erros").takeIf { c.mode != Mode.CONTRA_O_RELOGIO && c.mode != Mode.DIAGNOSTICO },
    (if (c.timeLimitSeconds == 0) "sem limite de tempo" else "${c.timeLimitSeconds}s por pergunta").takeIf { c.mode != Mode.DIAGNOSTICO },
).joinToString(" · ")

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TablesGrid(config: TrainingConfig, onChange: (TrainingConfig) -> Unit) {
    (0..1).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).map { row * 5 + it }.forEach { t ->
                val on = t in config.tables
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .semantics { selected = on }
                        .clickable(role = Role.Checkbox, onClickLabel = "Tabuada do $t") { onChange(config.copy(tables = if (on) config.tables - t else config.tables + t)) },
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
}

@Composable
private fun InputChoice(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.heightIn(min = 56.dp).semantics { this.selected = selected }.clickable(role = Role.RadioButton, onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(8.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
private fun PickCard(icon: String, title: String, description: String, selected: Boolean, info: String?, onClick: () -> Unit) {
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
            ) { Text(icon, fontSize = 24.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall)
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
