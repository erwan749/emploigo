package com.example.emploigo.ui.company

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.emploigo.EmploiGoApplication
import com.example.emploigo.R
import com.example.emploigo.data.CompanyRepository
import com.example.emploigo.data.remote.ApiException
import com.example.emploigo.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Logique de la fiche entreprise (MVI) : reçoit des [CompanyDetailIntent], produit un
 * [CompanyDetailState] et, pour les messages ponctuels, des [CompanyDetailEffect].
 *
 * Un ViewModel survit à la rotation de l'écran : la fiche n'est pas rechargée à chaque rotation.
 *
 * @param savedStateHandle contient les arguments de navigation (l'identifiant de l'entreprise).
 * @param repository source des entreprises, partagée par toute l'app.
 */
class CompanyDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: CompanyRepository,
) : ViewModel() {

    /** Rempli automatiquement par Navigation à partir de la route `company_detail/{companyId}`. */
    private val companyId: String? = savedStateHandle[Routes.COMPANY_ID_ARG]

    // État courant : l'écran l'observe et se redessine à chaque nouvelle valeur.
    private val _state = MutableStateFlow<CompanyDetailState>(CompanyDetailState.Loading)
    val state: StateFlow<CompanyDetailState> = _state.asStateFlow()

    // Channel et pas StateFlow : un message n'est lu qu'une fois, il n'est pas rejoué après une rotation.
    private val _effects = Channel<CompanyDetailEffect>(Channel.BUFFERED)
    val effects: Flow<CompanyDetailEffect> = _effects.receiveAsFlow()

    // Le chargement en cours : on l'annule avant d'en relancer un (bouton « Réessayer »).
    private var observeJob: Job? = null

    init {
        load()
    }

    /** Point d'entrée unique de l'écran. */
    fun onIntent(intent: CompanyDetailIntent) {
        when (intent) {
            CompanyDetailIntent.ToggleFavorite -> toggleFavorite()
            CompanyDetailIntent.Retry -> load()
        }
    }

    /** Charge la fiche puis la suit. Sans identifiant, affiche directement « introuvable ». */
    private fun load() {
        val id = companyId
        if (id.isNullOrBlank()) {
            _state.value = CompanyDetailState.Error(R.string.company_detail_error_not_found)
            return
        }
        observeJob?.cancel()
        _state.value = CompanyDetailState.Loading
        // On observe le repository : un favori changé ici ou ailleurs met la fiche à jour toute seule.
        observeJob = viewModelScope.launch {
            repository.observeCompany(id)
                .catch { error -> _state.value = CompanyDetailState.Error(error.toMessage()) }
                .collect { company ->
                    _state.value = if (company != null) {
                        CompanyDetailState.Success(company)
                    } else {
                        CompanyDetailState.Error(R.string.company_detail_error_not_found)
                    }
                }
        }
    }

    /** Ajoute ou retire le favori. En cas d'échec, la fiche reste affichée et un message apparaît. */
    private fun toggleFavorite() {
        val company = (_state.value as? CompanyDetailState.Success)?.company ?: return
        viewModelScope.launch {
            try {
                repository.toggleFavorite(company.id)
            } catch (e: CancellationException) {
                // Une coroutine annulée (écran fermé) n'est pas une erreur : on la laisse s'arrêter.
                throw e
            } catch (e: Exception) {
                // La fiche reste affichée : on prévient simplement l'utilisateur.
                _effects.send(CompanyDetailEffect.ShowMessage(R.string.company_detail_error_favorite))
            }
        }
    }

    /** Choisit le message affiché selon l'erreur. Jamais le texte technique de l'exception. */
    private fun Throwable.toMessage(): Int = when {
        this is ApiException && isNotFound -> R.string.company_detail_error_not_found
        this is ApiException && isAuthentication -> R.string.company_detail_error_auth
        else -> R.string.company_detail_error_unexpected
    }

    companion object {
        /**
         * Explique à Android comment créer ce ViewModel (il a des paramètres) :
         * le repository vient de l'Application, le SavedStateHandle de la navigation.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EmploiGoApplication
                CompanyDetailViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    repository = app.container.companyRepository,
                )
            }
        }
    }
}
