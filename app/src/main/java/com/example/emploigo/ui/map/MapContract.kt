package com.example.emploigo.ui.map

import androidx.annotation.StringRes
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.EstablishmentSummary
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
    /** Aperçu de l'entreprise touchée (écran 12), ou `null` s'il est fermé. */
    val preview: EstablishmentPreview? = null,
    /** Volet « Entreprises » (écrans 10 et 11) : replié ou déplié, et la liste chargée. */
    val list: CompanyList = CompanyList(),
    /** SIRET des favoris du jeune, partagés avec la fiche et Mes favoris. */
    val favorites: Set<String> = emptySet(),
) {
    /**
     * Nombre affiché dans « Entreprises (N) » : le total de la liste si elle montre la zone visible,
     * sinon le nombre de points de la zone (même chose, sans appel de plus).
     */
    val companyCount: Int
        get() = list.total?.takeIf { list.bounds.sameZone(visibleBounds) } ?: points.size

    /** Entreprise touchée sur la carte, ou `null`. */
    val selectedSiret: String? get() = preview?.siret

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

/**
 * Volet « Aperçu entreprise » (écran 12) ouvert au toucher d'une entreprise.
 * [detail] est null pendant le chargement ; [failure] dit pourquoi il a échoué.
 */
data class EstablishmentPreview(
    val siret: String,
    val detail: EstablishmentDetail? = null,
    val failure: LoadFailure? = null,
    /** Un ajout ou retrait de favori est en cours : les touchers suivants sont ignorés. */
    val favoritePending: Boolean = false,
)

/**
 * Liste du volet « Entreprises » : les entreprises de la zone visible, les plus proches du centre de
 * l'écran d'abord, chargées page par page.
 *
 * @property position hauteur du volet : replié, à mi-hauteur ou complet.
 * @property bounds zone dont la liste est chargée : si la carte a bougé depuis, on recharge.
 * @property page dernière page reçue (-1 : rien encore).
 */
data class CompanyList(
    val position: SheetPosition = SheetPosition.COLLAPSED,
    val items: List<EstablishmentSummary> = emptyList(),
    val total: Int? = null,
    val page: Int = -1,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val failure: LoadFailure? = null,
    val bounds: BoundingBox? = null,
) {
    /** Vrai si la liste se voit (volet à mi-hauteur ou complet). */
    val expanded: Boolean get() = position != SheetPosition.COLLAPSED
}

/**
 * Même zone, à 1 m près : au retour de la page entreprise, la carte recréée retrouve sa zone avec
 * de minuscules écarts de calcul, qui ne doivent pas recharger la liste.
 */
fun BoundingBox?.sameZone(other: BoundingBox?): Boolean {
    if (this == null || other == null) return this == other
    val eps = 1e-5
    return kotlin.math.abs(west - other.west) < eps && kotlin.math.abs(south - other.south) < eps &&
        kotlin.math.abs(east - other.east) < eps && kotlin.math.abs(north - other.north) < eps
}

/** Les trois hauteurs du volet « Entreprises ». */
enum class SheetPosition {
    /** Poignée et « Entreprises (N) » seuls (écran 10). */
    COLLAPSED,

    /** Moitié de l'écran : la carte reste visible au-dessus de la liste. */
    HALF,

    /** Toute la hauteur sous l'en-tête (écran 11). */
    FULL,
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

    /** Croix ou retour système sur l'aperçu. */
    data object PreviewClosed : MapIntent

    /** Cœur de l'aperçu. */
    data object PreviewFavoriteToggled : MapIntent

    /** « Réessayer » sur l'aperçu qui n'a pas pu se charger. */
    data object PreviewRetry : MapIntent

    /** « Voir l'entreprise → » : ouvrir la page entreprise (écran 13). */
    data object PreviewOpenClicked : MapIntent

    /** Le volet « Entreprises » s'est posé à une nouvelle hauteur (glissé, touché ou retour système). */
    data class ListPositionChanged(val position: SheetPosition) : MapIntent

    /** Toucher l'étiquette d'une entreprise : la page entreprise s'ouvre directement. */
    data class LabelClicked(val siret: String) : MapIntent

    /** La liste arrive près de sa fin : charger la page suivante. */
    data object ListEndReached : MapIntent

    /** « Réessayer » sous la liste qui n'a pas pu se charger. */
    data object ListRetry : MapIntent

    /** Toucher une ligne de la liste : la page entreprise s'ouvre directement (maquette). */
    data class ListItemClicked(val siret: String) : MapIntent

    /** Cœur d'une ligne de la liste. */
    data class ListFavoriteToggled(val siret: String) : MapIntent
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

    /** Ouvrir la page entreprise (écran 13). La vue ajoute la position du jeune s'il l'a partagée. */
    data class OpenEstablishment(val siret: String) : MapEffect

    /** Message court en bas de l'écran (favori refusé par l'API…). */
    data class ShowMessage(@StringRes val message: Int) : MapEffect
}