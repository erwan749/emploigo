package com.example.emploigo.ui.map

import com.example.emploigo.data.model.EstablishmentPoint
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

/** Centre de Dijon, position de départ de la carte et cible du bouton « recentrer ». */
val DIJON = Position(latitude = 47.322, longitude = 5.041)

/** Niveau de zoom de départ, adapté à l'agglomération dijonnaise. */
const val DIJON_ZOOM = 11.5

/** Inclinaison de la caméra (en degrés) quand la vue 3D est activée. */
const val PITCH_3D = 50.0

/** Zoom minimum autorisé : la France métropolitaine remplit l'écran. */
const val MIN_ZOOM = 5.0

/** Zoom maximum autorisé : niveau de la rue. */
const val MAX_ZOOM = 18.0

const val LABEL_MIN_ZOOM = 14.5

/** Nombre maximal d'étiquettes affichées en même temps. */
const val MAX_LABELS = 8

/**
 * État de l'écran carte, exposé par le `MapViewModel`.
 *
 * Immuable et rejouable : si l'écran est recréé, il se redessine à l'identique.
 * Ne contient aucun objet d'interface MapLibre (`MapState`, `CameraPosition`...).
 *
 * @property center centre actuel de la caméra.
 * @property zoom niveau de zoom actuel.
 * @property pitch inclinaison actuelle de la caméra, en degrés (0 = vue du dessus).
 * @property visibleBounds limites de la zone visible, ou `null` tant que la carte
 * n'est pas affichée. Servira à charger les entreprises par zone.
 */
data class MapUiState(
    val center: Position = DIJON,
    val zoom: Double = DIJON_ZOOM,
    val pitch: Double = 0.0,
    val visibleBounds: BoundingBox? = null,
    val hasLocationPermission: Boolean = false,
    val points: List<EstablishmentPoint> = emptyList(),
    val isLoading: Boolean = false,
    val loadError: Boolean = false,
    val labels: List<MapLabel> = emptyList(),
) {
    /**
     * Vrai si la carte est inclinée (vue 3D).
     *
     * Calculé à partir de [pitch] : une seule source de vérité, qui reste cohérente
     * même si l'utilisateur incline la carte avec deux doigts.
     */
    val is3D: Boolean get() = pitch > 10.0
}

/** Entreprise affichée avec son nom sur la carte (la position est celle de l'entreprise). */
data class MapLabel(
    val siret: String,
    val name: String,
    val sector: String,
    val position: Position,
)

/**
 * Actions de l'utilisateur ou de la vue, envoyées au `MapViewModel`.
 *
 * Un intent décrit ce qui **vient de se passer**, pas ce que le ViewModel doit en faire.
 */
sealed interface MapIntent {

    /**
     * La caméra a bougé (geste, animation ou recentrage).
     * À envoyer avec un debounce pour ne pas saturer le ViewModel pendant un geste.
     *
     * @property center nouveau centre.
     * @property zoom nouveau zoom.
     * @property pitch nouvelle inclinaison.
     * @property bounds nouvelles limites visibles, ou `null` si inconnues.
     */
    data class CameraChanged(
        val center: Position,
        val zoom: Double,
        val pitch: Double,
        val bounds: BoundingBox?,
    ) : MapIntent

    /** Tap sur le bouton zoom +. */
    data object ZoomIn : MapIntent

    /** Tap sur le bouton zoom −. */
    data object ZoomOut : MapIntent

    /** Tap sur le bouton recentrer. */
    data object Recenter : MapIntent

    /** Tap sur le bouton 2D/3D. */
    data object Toggle3D : MapIntent

    /**
     * Synchronise l'état avec la permission réelle (au démarrage de l'écran).
     * Contrairement à [LocationPermissionResult], ne déclenche aucun effet :
     * la carte reste sur Dijon.
     */
    data class LocationPermissionSynced(val granted: Boolean) : MapIntent

    /**
     * Résultat de la demande de permission de position.
     *
     * @property granted vrai si l'utilisateur a accordé la permission (précise ou approximative).
     */
    data class LocationPermissionResult(val granted: Boolean) : MapIntent
}

/**
 * Ordres ponctuels envoyés par le `MapViewModel` à la vue.
 *
 * Contrairement à [MapUiState], un effet ne se rejoue pas : on ne veut pas relancer
 * un zoom après une rotation de l'écran. Il est consommé une seule fois par `MapScreen`.
 */
sealed interface MapEffect {

    /** Animer la caméra vers ce niveau de zoom. */
    data class ZoomTo(val zoom: Double) : MapEffect

    /** Animer la caméra vers cette inclinaison, en degrés. */
    data class PitchTo(val pitch: Double) : MapEffect

    /**
     * Animer la caméra vers une position complète.
     *
     * @property center centre cible.
     * @property zoom zoom cible.
     * @property pitch inclinaison cible.
     */
    data class GoTo(
        val center: Position,
        val zoom: Double,
        val pitch: Double,
    ) : MapEffect

    /** Demander la permission de position à l'utilisateur (déclenché par « recentrer »). */
    data object RequestLocationPermission : MapEffect

    /** Lire la position une seule fois et y centrer la caméra. Rien n'est conservé. */
    data object CenterOnUser : MapEffect
}