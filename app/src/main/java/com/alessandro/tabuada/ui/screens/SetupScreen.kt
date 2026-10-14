package com.alessandro.tabuada.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alessandro.tabuada.domain.InputMethod
import com.alessandro.tabuada.domain.Mode
import com.alessandro.tabuada.domain.QuestionGenerator
import com.alessandro.tabuada.domain.pct
import com.alessandro.tabuada.ui.components.SectionTitle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(onBack: () -> Unit, onStart: () -> Unit, vm: StatsViewModel = viewModel()) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(vm.settings.config.let { if (it.mode == Mode.PERSONALIZADO) it.copy(mode = Mode.CRESCENTE) else it }) }
    val stats by vm.stats.collectAsState()
    val sessions by vm.sessions.collectAsState()
    var voiceDenied by remember { mutableStateOf(false) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) config = config.copy(inputMethod = InputMethod.VOZ) else voiceDenied = true
    }

    val preview = remember(config, stats) {
        if (config.mode == Mode.CONTRA_O_RELOGIO) -1
        else QuestionGenerator.generate(config, stats?.facts.orEmpty()).size
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escolha seu treino") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
        bottomBar = {
            Column(Modifier.padding(16.dp)) {
                Button(
                    onClick = { vm.settings.config = config; onStart() },
                    enabled = preview != 0,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(
                        when (preview) {
                            -1 -> "Começar (${config.sprintSeconds}s)"
                            0 -> "Nada para treinar com essa escolha"
                            else -> "Começar • $preview perguntas"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            SectionTitle("Níveis")
            Mode.selectable.filter { it.isLevel }.forEach { m ->
                ModeCard(m, config.mode == m, sessions.filter { it.mode == m.name && it.answered > 0 }.let { l ->
                    if (l.isEmpty()) null else "Jogado ${l.size}× • melhor: ${pct(l.maxOf { it.correctCount.toDouble() / it.answered })}"
                }) { config = config.copy(mode = m) }
            }
            SectionTitle("Extras")
            Mode.selectable.filter { !it.isLevel }.forEach { m ->
                ModeCard(m, config.mode == m, null) { config = config.copy(mode = m) }
            }

            SectionTitle("Tabuadas")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..10).forEach { t ->
                    FilterChip(
                        selected = t in config.tables,
                        onClick = { config = config.copy(tables = if (t in config.tables) config.tables - t else config.tables + t) },
                        label = { Text("$t") },
                    )
                }
                FilterChip(selected = config.tables.size == 10, onClick = { config = config.copy(tables = (1..10).toSet()) }, label = { Text("Todas") })
                FilterChip(selected = false, onClick = { config = config.copy(tables = emptySet()) }, label = { Text("Limpar") })
            }

            SectionTitle("Multiplicar de ${config.minMultiplier} a ${config.maxMultiplier}")
            RangeSlider(
                value = config.minMultiplier.toFloat()..config.maxMultiplier.toFloat(),
                onValueChange = { r ->
                    config = config.copy(minMultiplier = r.start.roundToInt(), maxMultiplier = r.endInclusive.roundToInt())
                },
                valueRange = 1f..10f,
                steps = 8,
            )

            if (config.mode.usesQuestionCount) {
                SectionTitle("Quantidade de perguntas")
                ChipChoice(listOf(10, 20, 30, 50, 0), config.questionCount, { if (it == 0) "Todas" else "$it" }) {
                    config = config.copy(questionCount = it)
                }
            }
            if (config.mode == Mode.CONTRA_O_RELOGIO) {
                SectionTitle("Duração")
                ChipChoice(listOf(30, 60, 120, 300), config.sprintSeconds, { if (it < 60) "${it}s" else "${it / 60} min" }) {
                    config = config.copy(sprintSeconds = it)
                }
            }

            SectionTitle("Como responder")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = config.inputMethod == InputMethod.TECLADO,
                    onClick = { config = config.copy(inputMethod = InputMethod.TECLADO) },
                    label = { Text("⌨️ Digitando") },
                )
                FilterChip(
                    selected = config.inputMethod == InputMethod.VOZ,
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            config = config.copy(inputMethod = InputMethod.VOZ)
                        } else permission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    label = { Text("🎤 Falando") },
                )
            }
            if (voiceDenied) Text("Sem permissão do microfone não dá para responder falando.", color = MaterialTheme.colorScheme.error)
            if (config.inputMethod == InputMethod.VOZ) {
                Text(
                    "O microfone abre sozinho em cada pergunta e o cronômetro começa quando a conta aparece. " +
                        "Fale só o número (\"cinquenta e seis\"). Diga \"pular\" ou \"não sei\" para passar. " +
                        "O teclado continua disponível.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ToggleRow("Ler a pergunta em voz alta", "O cronômetro começa ao terminar a leitura", config.readAloud) {
                config = config.copy(readAloud = it)
            }
            if (config.inputMethod == InputMethod.TECLADO) {
                ToggleRow("Confirmar sozinho", "Envia assim que digitar a quantidade de dígitos da resposta", config.autoConfirm) {
                    config = config.copy(autoConfirm = it)
                }
            }
            if (config.mode != Mode.CONTRA_O_RELOGIO) {
                ToggleRow("Refazer os erros no final", "Cada conta errada volta até 2 vezes no fim da sessão", config.repeatMistakes) {
                    config = config.copy(repeatMistakes = it)
                }
            }

            SectionTitle("Tempo limite por pergunta")
            ChipChoice(listOf(0, 3, 5, 8, 10, 15), config.timeLimitSeconds, { if (it == 0) "Sem limite" else "${it}s" }) {
                config = config.copy(timeLimitSeconds = it)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModeCard(mode: Mode, selected: Boolean, info: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                (mode.level?.let { "Nível $it • " } ?: "") + mode.title,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            )
            Text(mode.description, style = MaterialTheme.typography.bodySmall)
            if (info != null) Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipChoice(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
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
