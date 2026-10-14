package com.alessandro.tabuada.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alessandro.tabuada.TabuadaApp
import com.alessandro.tabuada.data.SessionEntity
import com.alessandro.tabuada.domain.AllStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(app: Application) : AndroidViewModel(app) {
    private val tabuada = app as TabuadaApp
    val repository = tabuada.repository
    val settings = tabuada.settings

    val stats: StateFlow<AllStats?> =
        repository.stats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sessions: StateFlow<List<SessionEntity>> =
        repository.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
