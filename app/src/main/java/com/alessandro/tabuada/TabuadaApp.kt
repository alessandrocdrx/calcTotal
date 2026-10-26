package com.alessandro.tabuada

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import com.alessandro.tabuada.data.AppDatabase
import com.alessandro.tabuada.data.Repository
import com.alessandro.tabuada.data.SettingsStore
import com.alessandro.tabuada.domain.ThemeMode
import com.alessandro.tabuada.reminder.Reminder

class TabuadaApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val repository by lazy { Repository(database.dao()) }
    val settings by lazy { SettingsStore(this) }

    /** Aparência escolhida no Menu; a tela inteira recompõe quando muda. */
    val theme by lazy { mutableStateOf(settings.theme) }

    fun setTheme(t: ThemeMode) { settings.theme = t; theme.value = t }

    override fun onCreate() {
        super.onCreate()
        Reminder.schedule(this)
    }
}
