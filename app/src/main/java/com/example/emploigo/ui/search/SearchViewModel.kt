package com.example.emploigo.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.domain.search.CompanySearch
import com.example.emploigo.domain.search.CompanySearchResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel de la barre de l'écran 23 : cherche les entreprises pendant la saisie. */
class SearchViewModel(private val search: CompanySearch = AppGraph.companySearch) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val _effects = Channel<SearchEffect>(Channel.BUFFERED)
    val effects: Flow<SearchEffect> = _effects.receiveAsFlow()

    private var searchJob: Job? = null

    fun onIntent(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> {
                val text = intent.text.take(MAX_LENGTH)
                if (text.trim() == _state.value.query.trim()) {
                    _state.update { it.copy(query = text) }
                } else {
                    _state.update { it.copy(query = text) }
                    launchSearch(debounce = true)
                }
            }
            SearchIntent.QueryCleared -> {
                searchJob?.cancel()
                _state.value = SearchUiState()
            }
            SearchIntent.Submit, SearchIntent.Retry -> launchSearch(debounce = false)
            is SearchIntent.ResultClicked -> viewModelScope.launch { _effects.send(SearchEffect.OpenEstablishment(intent.siret)) }
        }
    }

    /** La dernière saisie seule compte : une recherche en cours est annulée par la suivante. */
    private fun launchSearch(debounce: Boolean) {
        searchJob?.cancel()
        val text = _state.value.query.trim()
        if (text.isEmpty()) {
            _state.update { it.copy(loading = false, results = null, total = 0, failure = null) }
            return
        }
        _state.update { it.copy(loading = true, failure = null) }
        searchJob = viewModelScope.launch {
            if (debounce) delay(DEBOUNCE_MS)
            when (val result = search.search(text)) {
                is CompanySearchResult.Found -> _state.update {
                    it.copy(loading = false, results = result.companies, total = result.total, failure = null)
                }
                is CompanySearchResult.Failed -> _state.update {
                    it.copy(loading = false, results = null, total = 0, failure = result.reason)
                }
            }
        }
    }

    companion object {
        /** Attente après la dernière lettre tapée avant d'appeler l'API. */
        const val DEBOUNCE_MS = 300L
        /** Limite de l'API pour le paramètre q. */
        const val MAX_LENGTH = 100
    }
}
