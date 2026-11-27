package com.example.emploigo.ui.companylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.emploigo.EmploiGoApplication
import com.example.emploigo.R
import com.example.emploigo.data.CompanyRepository
import com.example.emploigo.data.remote.ApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Logique de la liste provisoire (MVI) : charge les entreprises puis suit leurs changements.
 *
 * @param fromApi vrai si les données viennent de l'API (affiché à l'écran).
 */
class CompanyListViewModel(
    private val repository: CompanyRepository,
    private val fromApi: Boolean,
) : ViewModel() {

    private val _state = MutableStateFlow<CompanyListState>(CompanyListState.Loading)
    val state: StateFlow<CompanyListState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onIntent(intent: CompanyListIntent) {
        when (intent) {
            CompanyListIntent.Retry -> load()
        }
    }

    /** (Re)charge la liste. En cas d'échec, affiche un message selon la cause. */
    private fun load() {
        loadJob?.cancel()
        _state.value = CompanyListState.Loading
        loadJob = viewModelScope.launch {
            try {
                repository.refreshCompanies()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = CompanyListState.Error(
                    if (e is ApiException && e.isAuthentication) R.string.company_detail_error_auth
                    else R.string.company_list_error,
                )
                return@launch
            }
            // On suit la liste : un favori changé dans une fiche s'y voit aussi.
            repository.companies.collect { companies ->
                _state.value = CompanyListState.Success(companies, fromApi)
            }
        }
    }

    companion object {
        /** Crée le ViewModel avec le repository partagé de l'Application. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as EmploiGoApplication).container
                CompanyListViewModel(container.companyRepository, fromApi = container.usesRemoteApi)
            }
        }
    }
}
