package com.example.emploigo.ui.map

import com.example.emploigo.data.LoadFailure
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

/**
 * Zoom à partir duquel les entreprises ont une étiquette (maquette 10 bis « zoom fort ») :
 * juste après la fin du regroupement, quand chaque entreprise est seule.
 */
const val LABEL_MIN_ZOOM = 16.5

/** Nombre maximal d'étiquettes affichées en même temps (les plus proches du centre de l'écran). */
const val MAX_LABELS = 8

/**
 * Dernier zoom où les entreprises proches sont regroupées : au-delà (dès 17, niveau de la rue),
 * chaque entreprise est seule. Le centre de Dijon est trop dense pour arrêter plus tôt.
 */
const val CLUSTER_MAX_ZOOM = 16

/** Distance (en dp) sous laquelle deux entreprises sont regroupées. */
const val CLUSTER_RADIUS = 50

/** Zoom appliqué quand on touche une entreprise seule (pour la voir de près). */
const val ESTABLISHMENT_ZOOM = 16.0

/** Ce qui n'a pas pu être chargé. Une zone sans entreprise n'est jamais une erreur. */
enum class MapErrorSource {
    /** Le fond de carte (style et tuiles OpenFreeMap). */
    BASEMAP,

    /** Les entreprises (appel à l'API). */
    COMPANIES,
}

/** Erreur affichée à l'utilisateur : quoi, et pourquoi (pour un message adapté). */
data class MapError(val source: MapErrorSource, val failure: LoadFailure)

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
    val labels: List<MapLabel> = emptyList(),
    /** Échec du fond de carte signalé par MapLibre. */
    val basemapFailed: Boolean = false,
    /** Échec du dernier chargement des entreprises, ou `null`. Les points déjà reçus restent affichés. */
    val companiesFailure: LoadFailure? = null,
    /** Vrai si l'appareil a internet ; sert à recharger tout seul au retour de la connexion. */
    val isOnline: Boolean = true,
    /** Numéro de tentative du fond de carte : le changer force MapLibre à recharger le style. */
    val basemapAttempt: Int = 0,
    /** Entreprise touchée sur la carte (son aperçu s'ouvrira dessus), ou `null`. */
    val selectedSiret: String? = null,
) {
    /**
     * L'erreur à afficher, ou `null`. Le fond de carte passe en premier : sans lui, les points
     * n'ont pas de sens. Sans connexion, le message parle de la connexion dans les deux cas.
     */
    val error: MapError?
        get() = when {
            basemapFailed -> MapError(
                MapErrorSource.BASEMAP,
                if (isOnline) LoadFailure.SERVER else LoadFailure.OFFLINE,
            )
            !isOnline -> MapError(MapErrorSource.COMPANIES, LoadFailure.OFFLINE)
            companiesFailure != null -> MapError(MapErrorSource.COMPANIES, companiesFailure)
            else -> null
        }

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

    /**
     * Tap sur un groupe d'entreprises.
     *
     * @property center position du groupe.
     * @property expansionZoom zoom où le groupe se sépare (calculé par MapLibre), ou `null` si inconnu.
     */
    data class ClusterTapped(val center: Position, val expansionZoom: Double?) : MapIntent

    /** Tap sur une entreprise seule. */
    data class EstablishmentTapped(val siret: String, val position: Position) : MapIntent

    /** MapLibre signale que le fond de carte a échoué (`true`) ou s'est chargé (`false`). */
    data class BasemapStatusChanged(val failed: Boolean) : MapIntent

    /** Tap sur « Réessayer » du message d'erreur. */
    data object Retry : MapIntent

    /** La connexion internet de l'appareil a changé. */
    data class ConnectivityChanged(val online: Boolean) : MapIntent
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