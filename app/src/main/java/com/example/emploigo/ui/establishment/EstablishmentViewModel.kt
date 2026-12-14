package com.example.emploigo.ui.establishment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.R
import com.example.emploigo.AppGraph
import com.example.emploigo.data.EstablishmentSource
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.toLoadFailure
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * La fiche d'une entreprise (tâche #65). Le SIRET arrive par la navigation ([ARG_SIRET]) ;
 * la position du jeune aussi, seulement s'il l'a partagée sur la carte ([ARG_LATITUDE], [ARG_LONGITUDE]).
 */
// @JvmOverloads : la fabrique par défaut d'Android trouve ainsi le constructeur (SavedStateHandle).
class EstablishmentViewModel @JvmOverloads constructor(
    savedState: SavedStateHandle,
    private val source: EstablishmentSource = AppGraph.establishments,
) : ViewModel() {
    private val siret: String = checkNotNull(savedState[ARG_SIRET]) { "SIRET manquant" }
    private val userLatitude: Double? = savedState.get<String>(ARG_LATITUDE)?.toDoubleOrNull()
    private val userLongitude: Double? = savedState.get<String>(ARG_LONGITUDE)?.toDoubleOrNull()

    private val _state = MutableStateFlow(EstablishmentUiState())
    val state: StateFlow<EstablishmentUiState> = _state.asStateFlow()

    private val _effects = Channel<EstablishmentEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: EstablishmentIntent) {
        when (intent) {
            EstablishmentIntent.Retry -> load()
            EstablishmentIntent.ToggleFavorite -> toggleFavorite()
            EstablishmentIntent.ContactClicked ->
                _state.value.detail?.contactUrl?.let { send(EstablishmentEffect.OpenUrl(it)) }
            EstablishmentIntent.BackClicked -> send(EstablishmentEffect.GoBack)
        }
    }

    private fun load() {
        _state.update { it.copy(loading = true, failure = null) }
        viewModelScope.launch {
            source.detail(siret)
                .onSuccess { detail ->
                    _state.update {
                        it.copy(
                            loading = false,
                            detail = detail,
                            isFavorite = detail.isFavorite,
                            distanceMeters = distanceTo(detail),
                        )
                    }
                }
                .onFailure { error -> _state.update { it.copy(loading = false, failure = error.toLoadFailure()) } }
        }
    }

    private fun toggleFavorite() {
        val current = _state.value
        if (current.detail == null || current.favoritePending) return
        val wanted = !current.isFavorite
        // Le cœur change tout de suite ; on revient en arrière si l'API refuse.
        _state.update { it.copy(isFavorite = wanted, favoritePending = true) }
        viewModelScope.launch {
            source.setFavorite(siret, wanted)
                .onSuccess { confirmed -> _state.update { it.copy(isFavorite = confirmed, favoritePending = false) } }
                .onFailure {
                    _state.update { it.copy(isFavorite = !wanted, favoritePending = false) }
                    send(EstablishmentEffect.ShowMessage(R.string.establishment_favorite_error))
                }
        }
    }

    /** Distance à vol d'oiseau (formule de haversine), arrondie au mètre ; null sans position. */
    private fun distanceTo(detail: EstablishmentDetail): Int? {
        val lat = userLatitude ?: return null
        val lng = userLongitude ?: return null
        val targetLat = detail.latitude ?: return null
        val targetLng = detail.longitude ?: return null
        return haversineMeters(lat, lng, targetLat, targetLng).roundToInt()
    }

    private fun send(effect: EstablishmentEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    companion object {
        const val ARG_SIRET = "siret"
        const val ARG_LATITUDE = "lat"
        const val ARG_LONGITUDE = "lng"
    }
}

private const val EARTH_RADIUS_METERS = 6_371_000.0

internal fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
}
