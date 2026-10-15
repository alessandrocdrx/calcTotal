package com.alessandro.tabuada

import android.app.Application
import com.alessandro.tabuada.data.AppDatabase
import com.alessandro.tabuada.data.Repository
import com.alessandro.tabuada.data.SettingsStore
import com.alessandro.tabuada.reminder.Reminder

class TabuadaApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val repository by lazy { Repository(database.dao()) }
    val settings by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        Reminder.schedule(this)
    }
}
