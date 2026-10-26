package io.github.alessandrocdrx.calctotal.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.alessandrocdrx.calctotal.CalcTotalApp
import io.github.alessandrocdrx.calctotal.data.SessionEntity
import io.github.alessandrocdrx.calctotal.domain.AllStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(app: Application) : AndroidViewModel(app) {
    private val calcTotal = app as CalcTotalApp
    val repository = calcTotal.repository
    val settings = calcTotal.settings

    val stats: StateFlow<AllStats?> =
        repository.stats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sessions: StateFlow<List<SessionEntity>> =
        repository.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
