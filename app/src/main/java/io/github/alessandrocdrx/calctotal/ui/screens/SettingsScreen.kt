package io.github.alessandrocdrx.calctotal.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import io.github.alessandrocdrx.calctotal.ui.components.brandChipColors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import io.github.alessandrocdrx.calctotal.ui.components.ScreenTopBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrocdrx.calctotal.reminder.Reminder
import io.github.alessandrocdrx.calctotal.ui.components.SectionTitle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, vm: StatsViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = vm.settings
    var goal by remember { mutableIntStateOf(settings.dailyGoal) }
    var sounds by remember { mutableStateOf(settings.sounds) }
    var errorSound by remember { mutableStateOf(settings.errorSound) }
    var vibration by remember { mutableStateOf(settings.vibration) }
    var confirmDelete by remember { mutableStateOf(false) }
    var reminderOn by remember { mutableStateOf(settings.reminderOn && Reminder.hasPermission(context)) }
    var reminderHour by remember { mutableIntStateOf(settings.reminderHour) }
    val requestNotif = rememberNotificationRequest { ok ->
        reminderOn = ok
        settings.reminderOn = ok
        Reminder.schedule(context)
        if (!ok) Toast.makeText(context, "Sem permissão de notificação. Libere nas configurações do Android.", Toast.LENGTH_LONG).show()
    }

    Scaffold(
        topBar = {
            ScreenTopBar("Ajustes", onBack)
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            SectionTitle("Aparência")
            val app = context.applicationContext as io.github.alessandrocdrx.calctotal.CalcTotalApp
            io.github.alessandrocdrx.calctotal.ui.components.ThemeChooser(app.theme.value) { app.setTheme(it) }
            SectionTitle("Meta diária de contas")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 50, 100, 150, 200, 300).forEach { g ->
                    FilterChip(colors = brandChipColors(), selected = goal == g, onClick = { goal = g; settings.dailyGoal = g }, label = { Text("$g") })
                }
            }
            SectionTitle("Lembrete diário")
            ToggleRow("Avisar quando houver revisões", "Só avisa nos dias com algo para revisar", reminderOn) { on ->
                if (on && !Reminder.hasPermission(context)) requestNotif()
                else { reminderOn = on; settings.reminderOn = on; Reminder.schedule(context) }
            }
            if (reminderOn) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 12, 17, 19, 20, 21).forEach { h ->
                        FilterChip(
                            colors = brandChipColors(),
                            selected = reminderHour == h,
                            onClick = { reminderHour = h; settings.reminderHour = h; Reminder.schedule(context) },
                            label = { Text("${h}h") },
                        )
                    }
                }
            }

            SectionTitle("Efeitos durante o treino")
            ToggleRow("Som ao acertar", "Plim curto e baixo", sounds) { sounds = it; settings.sounds = it }
            ToggleRow("Som ao errar", "Duas notas suaves", errorSound) { errorSound = it; settings.errorSound = it }
            ToggleRow("Vibrar ao errar", null, vibration) { vibration = it; settings.vibration = it }

            SectionTitle("Seus dados")
            Text(
                "Cada resposta é gravada com: conta, resposta dada, acerto, tempo em ms, tempo até começar a falar (voz), " +
                    "o que o microfone ouviu, quantas vezes apagou um dígito, modo, posição na sessão, data e hora. " +
                    "Tudo fica só no seu celular.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                scope.launch {
                    val file = vm.repository.exportCsv(context)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Respostas da tabuada")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Exportar CSV"))
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Exportar todas as respostas (CSV)") }
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Apagar todo o histórico", color = MaterialTheme.colorScheme.error)
            }

            SectionTitle("Sobre a resposta por voz")
            Text(
                "• O microfone abre sozinho a cada pergunta; o cronômetro começa quando a conta aparece " +
                    "(ou quando termina a leitura, se a leitura em voz alta estiver ligada).\n" +
                    "• Se você falar o número certo, a resposta é aceita assim que reconhecida, sem esperar o silêncio.\n" +
                    "• Também é gravado o tempo até você começar a falar (tempo de reação).\n" +
                    "• Se o app entender errado, toque em \"Não falei isso\": a resposta sai das estatísticas e a pergunta se repete.\n" +
                    "• Para funcionar sem internet, baixe o pacote de voz Português (Brasil) nas configurações de reconhecimento de voz do Google.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Apagar tudo?") },
            text = { Text("Todas as respostas e sessões serão apagadas. Isso não pode ser desfeito. Exporte o CSV antes se quiser guardar.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        vm.repository.clearAll()
                        Toast.makeText(context, "Histórico apagado", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
