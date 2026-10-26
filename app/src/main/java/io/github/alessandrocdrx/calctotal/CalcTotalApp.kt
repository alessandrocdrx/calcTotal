package io.github.alessandrocdrx.calctotal

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import io.github.alessandrocdrx.calctotal.data.AppDatabase
import io.github.alessandrocdrx.calctotal.data.OldNames
import io.github.alessandrocdrx.calctotal.data.Repository
import io.github.alessandrocdrx.calctotal.data.SettingsStore
import io.github.alessandrocdrx.calctotal.domain.ThemeMode
import io.github.alessandrocdrx.calctotal.reminder.Reminder

class CalcTotalApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val repository by lazy { Repository(database.dao()) }
    val settings by lazy { SettingsStore(this) }

    /** Aparência escolhida no Menu; a tela inteira recompõe quando muda. */
    val theme by lazy { mutableStateOf(settings.theme) }

    fun setTheme(t: ThemeMode) { settings.theme = t; theme.value = t }

    override fun onCreate() {
        super.onCreate()
        OldNames.migrate(this)
        Reminder.schedule(this)
    }
}
