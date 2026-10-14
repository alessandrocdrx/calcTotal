package com.alessandro.tabuada

import android.app.Application
import com.alessandro.tabuada.data.AppDatabase
import com.alessandro.tabuada.data.Repository
import com.alessandro.tabuada.data.SettingsStore

class TabuadaApp : Application() {
    val repository by lazy { Repository(AppDatabase.create(this).dao()) }
    val settings by lazy { SettingsStore(this) }
}
