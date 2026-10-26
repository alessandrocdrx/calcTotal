package io.github.alessandrocdrx.calctotal.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.alessandrocdrx.calctotal.MainActivity
import io.github.alessandrocdrx.calctotal.R
import io.github.alessandrocdrx.calctotal.CalcTotalApp
import io.github.alessandrocdrx.calctotal.domain.Learning
import io.github.alessandrocdrx.calctotal.domain.ReminderText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Lembrete diário no horário escolhido. Roda todo no celular (AlarmManager), sem servidor:
 * na hora marcada calcula as revisões do dia e só avisa se houver algo para fazer.
 */
object Reminder {
    private const val CHANNEL = "lembrete_diario"
    private const val ACTION_FIRE = "io.github.alessandrocdrx.calctotal.LEMBRETE"
    private const val NOTIFICATION_ID = 1

    fun hasPermission(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Próximo disparo: hoje no horário, ou amanhã se já passou. */
    fun nextTrigger(now: LocalDateTime, hour: Int, minute: Int = 0): LocalDateTime {
        val today = now.toLocalDate().atTime(LocalTime.of(hour, minute))
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    fun schedule(context: Context) {
        val settings = (context.applicationContext as CalcTotalApp).settings
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context)
        am.cancel(pi)
        if (!settings.reminderOn) return
        val zone = ZoneId.systemDefault()
        val at = nextTrigger(LocalDateTime.now(zone), settings.reminderHour).atZone(zone).toInstant().toEpochMilli()
        // Janela de 15 min: não precisa da permissão de alarme exato e economiza bateria.
        am.setWindow(AlarmManager.RTC_WAKEUP, at, 15 * 60_000L, pi)
    }

    private fun pending(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal suspend fun fire(context: Context) {
        val app = context.applicationContext as CalcTotalApp
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val answers = app.repository.answers()
        val trainedToday = answers.any { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() == today }
        val msg = ReminderText.forToday(Learning.replay(answers, zone), today, trainedToday) ?: return
        if (!hasPermission(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Lembrete diário", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(msg.title)
            .setContentText(msg.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg.body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n)
        } catch (_: SecurityException) {
        }
    }

    internal fun isFire(intent: Intent) = intent.action == ACTION_FIRE
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (Reminder.isFire(intent)) Reminder.fire(context)
            } finally {
                Reminder.schedule(context) // agenda o próximo dia (e reagenda depois de reiniciar o celular)
                result.finish()
            }
        }
    }
}
