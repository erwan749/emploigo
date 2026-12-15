package com.example.emploigo.ui.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.data.FavoritesSource
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.data.toLoadFailure
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** ViewModel de l'écran 15 « Carnet de bord » (MVI). */
class LogbookViewModel(private val source: FavoritesSource = AppGraph.establishments) : ViewModel() {
    /** Favoris reçus de l'API (null : pas encore, ou échec). */
    private val loaded = MutableStateFlow<List<EstablishmentSummary>?>(null)
    private val status = MutableStateFlow(LogbookUiState())

    private val _state = MutableStateFlow(LogbookUiState())
    val state: StateFlow<LogbookUiState> = _state.asStateFlow()

    private val _effects = Channel<LogbookEffect>(Channel.BUFFERED)
    val effects: Flow<LogbookEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            // Un cœur retiré dans Mes favoris disparaît d'ici au retour.
            combine(status, loaded, source.favorites) { s, list, favorites ->
                s.copy(favorites = list.orEmpty().filter { it.siret in favorites })
            }.collect { _state.value = it }
        }
        load()
    }

    fun onIntent(intent: LogbookIntent) {
        when (intent) {
            LogbookIntent.FavoritesClicked -> send(LogbookEffect.OpenFavorites)
            LogbookIntent.HistoryClicked -> send(LogbookEffect.OpenHistory)
            LogbookIntent.BackClicked -> send(LogbookEffect.GoBack)
            LogbookIntent.Retry -> load()
        }
    }

    private fun load() {
        status.value = status.value.copy(loading = true, failure = null)
        viewModelScope.launch {
            source.loadFavorites()
                .onSuccess { list ->
                    loaded.value = list
                    status.value = status.value.copy(loading = false)
                }
                .onFailure { e -> status.value = status.value.copy(loading = false, failure = e.toLoadFailure()) }
        }
    }

    private fun send(effect: LogbookEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
