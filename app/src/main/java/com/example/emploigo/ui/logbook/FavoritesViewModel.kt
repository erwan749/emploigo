package com.example.emploigo.ui.logbook

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.data.FavoritesSource
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.data.toLoadFailure
import com.example.emploigo.ui.establishment.haversineMeters
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * ViewModel de l'écran 17 « Mes favoris » (MVI). La position du jeune arrive par la navigation,
 * seulement s'il l'a partagée sur la carte ([ARG_LATITUDE], [ARG_LONGITUDE]) : elle sert aux distances.
 */
class FavoritesViewModel @JvmOverloads constructor(
    savedState: SavedStateHandle,
    private val source: FavoritesSource = AppGraph.establishments,
) : ViewModel() {
    private val userLatitude: Double? = savedState.get<String>(ARG_LATITUDE)?.toDoubleOrNull()
    private val userLongitude: Double? = savedState.get<String>(ARG_LONGITUDE)?.toDoubleOrNull()

    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    private val _effects = Channel<FavoritesEffect>(Channel.BUFFERED)
    val effects: Flow<FavoritesEffect> = _effects.receiveAsFlow()

    /** Cœurs touchés dont l'API n'a pas encore répondu : un second toucher est ignoré. */
    private val pending = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            // Un favori changé ailleurs (fiche ouverte depuis cet écran) se voit au retour.
            source.favorites.collect { favorites -> _state.update { it.copy(favorites = favorites) } }
        }
        load()
    }

    fun onIntent(intent: FavoritesIntent) {
        when (intent) {
            FavoritesIntent.Retry -> load()
            FavoritesIntent.BackClicked -> send(FavoritesEffect.GoBack)
            is FavoritesIntent.ItemClicked -> send(FavoritesEffect.OpenEstablishment(intent.siret))
            is FavoritesIntent.FavoriteToggled -> toggle(intent.siret)
        }
    }

    private fun load() {
        _state.update { it.copy(loading = true, failure = null) }
        viewModelScope.launch {
            source.loadFavorites()
                .onSuccess { items -> _state.update { it.copy(loading = false, items = items, distances = distances(items)) } }
                .onFailure { e -> _state.update { it.copy(loading = false, failure = e.toLoadFailure()) } }
        }
    }

    private fun toggle(siret: String) {
        if (!pending.add(siret)) return
        val wanted = siret !in _state.value.favorites
        viewModelScope.launch {
            source.setFavorite(siret, wanted)
                .onFailure { send(FavoritesEffect.ShowMessage(R.string.establishment_favorite_error)) }
            pending.remove(siret)
        }
    }

    private fun distances(items: List<EstablishmentSummary>): Map<String, Int> {
        val lat = userLatitude ?: return emptyMap()
        val lng = userLongitude ?: return emptyMap()
        return items.mapNotNull { item ->
            val itemLat = item.latitude ?: return@mapNotNull null
            val itemLng = item.longitude ?: return@mapNotNull null
            item.siret to haversineMeters(lat, lng, itemLat, itemLng).roundToInt()
        }.toMap()
    }

    private fun send(effect: FavoritesEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    companion object {
        const val ARG_LATITUDE = "lat"
        const val ARG_LONGITUDE = "lng"
    }
}
