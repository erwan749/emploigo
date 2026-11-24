package com.example.emploigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran carte (architecture MVVI).
 *
 * - La vue lit l'état via [state] et envoie ses actions via [onIntent].
 * - Les ordres ponctuels pour la caméra sortent par [effects] : la vue possède le
 *   `MapState` et exécute elle-même les animations.
 *
 * Ne dépend d'aucun objet d'interface MapLibre.
 */
class MapViewModel : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())

    /** État courant de la carte, en lecture seule. */
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private val _effects = Channel<MapEffect>(Channel.BUFFERED)

    /**
     * Effets à exécuter une seule fois par la vue (zoom, inclinaison, déplacement).
     * Un [Channel] et non un `StateFlow`, pour ne pas rejouer un effet après une
     * rotation d'écran.
     */
    val effects: Flow<MapEffect> = _effects.receiveAsFlow()

    /**
     * Point d'entrée unique : traite une action de la vue.
     *
     * Le `when` est exhaustif, donc le compilateur signale tout intent non géré.
     */
    fun onIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.CameraChanged -> _state.update {
                it.copy(
                    center = intent.center,
                    zoom = intent.zoom,
                    pitch = intent.pitch,
                    visibleBounds = intent.bounds,
                )
            }
            MapIntent.ZoomIn -> zoomBy(+1.0)
            MapIntent.ZoomOut -> zoomBy(-1.0)

            MapIntent.Recenter -> send(
                if (_state.value.hasLocationPermission) MapEffect.CenterOnUser
                else MapEffect.RequestLocationPermission
            )

            is MapIntent.LocationPermissionResult -> {
                _state.update { it.copy(hasLocationPermission = intent.granted) }
                send(
                    if (intent.granted) MapEffect.CenterOnUser
                    else MapEffect.GoTo(DIJON, DIJON_ZOOM, 0.0)
                )
            }
            is MapIntent.LocationPermissionSynced ->
                _state.update { it.copy(hasLocationPermission = intent.granted) }

            MapIntent.Toggle3D -> send(
                MapEffect.PitchTo(if (_state.value.is3D) 0.0 else PITCH_3D)
            )
        }
    }

    /**
     * Demande un zoom relatif au zoom courant, borné entre [MIN_ZOOM] et [MAX_ZOOM].
     * Si le zoom cible est déjà atteint (limite touchée), aucun effet n'est envoyé.
     */
    private fun zoomBy(delta: Double) {
        val current = _state.value.zoom
        val target = (current + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (target != current) send(MapEffect.ZoomTo(target))
    }

    /** Envoie un effet à la vue, sans bloquer l'appelant. */
    private fun send(effect: MapEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}