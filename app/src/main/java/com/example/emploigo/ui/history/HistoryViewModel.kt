package com.example.emploigo.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.history.HistoryChangeResult
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryLoadResult
import com.example.emploigo.domain.history.HistoryRepository
import com.example.emploigo.domain.history.groupByPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

/** ViewModel de l'écran Historique (US 77) : charge, range par rubrique, retire et efface. */
class HistoryViewModel(
    private val repository: HistoryRepository = AppGraph.history,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    /** Les entrées chargées, la plus récente d'abord (l'API les renvoie dans cet ordre). */
    private var entries: List<HistoryEntry> = emptyList()
    private var page = 0
    private var loadJob: Job? = null

    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    private val _effects = Channel<HistoryEffect>(Channel.BUFFERED)
    val effects: Flow<HistoryEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: HistoryIntent) {
        when (intent) {
            HistoryIntent.Refresh, HistoryIntent.Retry -> load()
            HistoryIntent.LoadMore -> loadMore()
            is HistoryIntent.ItemClicked -> send(HistoryEffect.OpenEstablishment(intent.siret))
            is HistoryIntent.RemoveClicked -> remove(intent.siret)
            HistoryIntent.ClearClicked -> _state.update { it.copy(confirmClear = true) }
            HistoryIntent.ClearDismissed -> _state.update { if (it.clearing) it else it.copy(confirmClear = false) }
            HistoryIntent.ClearConfirmed -> clear()
            HistoryIntent.BackClicked -> send(HistoryEffect.GoBack)
            HistoryIntent.SeeAllClicked -> send(HistoryEffect.OpenFullHistory)
            HistoryIntent.SearchFieldClicked -> send(HistoryEffect.OpenMapSearch)
        }
    }

    /**
     * Première page. Au premier chargement (ou après un échec), la roue puis la liste ou l'erreur ;
     * ensuite, la liste affichée reste en place pendant le rechargement.
     */
    private fun load() {
        loadJob?.cancel()
        val firstTime = entries.isEmpty()
        if (firstTime) _state.update { it.copy(loading = true, failure = null) }
        loadJob = viewModelScope.launch {
            when (val result = repository.page(0, PAGE_SIZE)) {
                is HistoryLoadResult.Loaded -> {
                    page = 0
                    entries = result.page.entries
                    show(hasMore = result.page.hasMore(PAGE_SIZE))
                }
                is HistoryLoadResult.Failed -> if (firstTime) {
                    _state.update { it.copy(loading = false, failure = result.reason) }
                } else {
                    send(HistoryEffect.ShowMessage(R.string.history_error_refresh))
                }
            }
        }
    }

    private fun loadMore() {
        val current = _state.value
        if (!current.hasMore || current.loadingMore || current.loading) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val result = repository.page(page + 1, PAGE_SIZE)) {
                is HistoryLoadResult.Loaded -> {
                    page = result.page.page
                    val known = entries.map { it.siret }.toSet()
                    entries = entries + result.page.entries.filter { it.siret !in known }
                    show(hasMore = result.page.hasMore(PAGE_SIZE))
                }
                is HistoryLoadResult.Failed -> {
                    _state.update { it.copy(loadingMore = false) }
                    send(HistoryEffect.ShowMessage(R.string.history_error_refresh))
                }
            }
        }
    }

    /** Retirée tout de suite de la liste ; remise à sa place si l'API refuse. */
    private fun remove(siret: String) {
        val before = entries
        if (before.none { it.siret == siret }) return
        entries = before.filter { it.siret != siret }
        show(hasMore = _state.value.hasMore)
        viewModelScope.launch {
            if (repository.remove(siret) is HistoryChangeResult.Failed) {
                entries = before
                show(hasMore = _state.value.hasMore)
                send(HistoryEffect.ShowMessage(R.string.history_error_remove))
            }
        }
    }

    private fun clear() {
        if (_state.value.clearing) return
        _state.update { it.copy(clearing = true) }
        viewModelScope.launch {
            when (repository.clear()) {
                HistoryChangeResult.Done -> {
                    loadJob?.cancel()
                    entries = emptyList()
                    show(hasMore = false)
                    send(HistoryEffect.ShowMessage(R.string.history_cleared))
                }
                is HistoryChangeResult.Failed -> send(HistoryEffect.ShowMessage(R.string.history_error_clear))
            }
            _state.update { it.copy(clearing = false, confirmClear = false) }
        }
    }

    private fun show(hasMore: Boolean) {
        _state.update {
            it.copy(
                loading = false,
                loadingMore = false,
                failure = null,
                hasMore = hasMore,
                sections = groupByPeriod(entries, clock.instant(), clock.zone),
            )
        }
    }

    private fun send(effect: HistoryEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    companion object {
        /** L'API en accepte 50 au plus par page. */
        const val PAGE_SIZE = 50
    }
}
