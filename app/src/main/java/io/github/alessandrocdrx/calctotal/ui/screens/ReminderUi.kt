package io.github.alessandrocdrx.calctotal.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alessandrocdrx.calctotal.data.SettingsStore
import io.github.alessandrocdrx.calctotal.reminder.Reminder

/** Pede a permissão de notificação (Android 13+) e devolve se ela foi dada. */
@Composable
fun rememberNotificationRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onResult(true) }
}

/**
 * Convite no início para ligar o lembrete: o método depende de voltar no dia da revisão.
 * Só aparece se o lembrete está ligado mas o Android ainda não deixou o app avisar.
 */
@Composable
fun ReminderInviteCard(settings: SettingsStore, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(settings.reminderOn && !Reminder.hasPermission(context) && !settings.reminderInviteDismissed) }
    val request = rememberNotificationRequest { ok -> if (ok) Reminder.schedule(context); visible = false }
    if (!visible) return
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text("🔔 Lembrete das revisões", fontWeight = FontWeight.Bold)
            Text(
                "Um aviso às ${settings.reminderHour}h quando houver contas para revisar. É o que faz a memória durar.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = request) { Text("Ativar") }
                TextButton(onClick = { settings.reminderInviteDismissed = true; visible = false }) { Text("Agora não") }
            }
        }
    }
}
