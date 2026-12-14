package com.example.emploigo.ui.map

import androidx.annotation.StringRes
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.data.model.MapFilters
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
    /**
     * Géolocalisation activée par le bouton basculeur (US #38) : la carte montre alors le point de
     * position. Jamais vrai sans la permission. La position reste sur l'appareil.
     */
    val geolocationOn: Boolean = false,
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
    /** Vrai dès que les points de la zone ont été reçus au moins une fois. */
    val pointsLoaded: Boolean = false,
    /** Filtres appliqués à la carte et à la liste (US #33), gardés sur l'appareil. */
    val filters: MapFilters = MapFilters(),
    /** Écran 14 « Filtres » ouvert, avec les choix pas encore appliqués ; `null` s'il est fermé. */
    val filterSheet: FilterSheet? = null,
) {
    /**
     * Nombre affiché dans « Entreprises (N) » : le total de la liste si elle montre la zone visible,
     * sinon le nombre de points de la zone (même chose, sans appel de plus).
     */
    val companyCount: Int
        get() = list.total?.takeIf { list.bounds.sameZone(visibleBounds) } ?: points.size

    /**
     * Vrai si des filtres sont actifs et qu'aucune entreprise de la zone n'y correspond : l'écran
     * affiche « Aucune entreprise ne correspond à vos filtres » et propose de les supprimer.
     */
    val noFilterResult: Boolean
        get() = !filters.isEmpty && pointsLoaded && !isLoading && companiesFailure == null && points.isEmpty()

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

/**
 * Écran 14 « Filtres » ouvert. Les choix restent un brouillon ([draft]) jusqu'à « Appliquer » :
 * fermer l'écran les abandonne.
 *
 * @property jobQuery texte tapé dans le champ « Métier ».
 * @property suggestions métiers proposés pour ce texte (2 lettres au moins).
 */
data class FilterSheet(
    val draft: MapFilters,
    val jobQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val suggestionsLoading: Boolean = false,
    /** Les suggestions n'ont pas pu être chargées (hors-ligne…) ; les secteurs restent utilisables. */
    val suggestionsFailed: Boolean = false,
)

/** Un filtre actif, tel qu'il apparaît en pastille sur la carte. */
sealed interface ActiveFilter {
    data class Sector(val code: String) : ActiveFilter
    data class Job(val label: String) : ActiveFilter
}

/** Les filtres actifs, secteurs puis métiers, dans l'ordre des pastilles. */
fun MapFilters.active(): List<ActiveFilter> =
    sectors.sortedBy { MapFilters.ALL_SECTORS.indexOf(it) }.map { ActiveFilter.Sector(it) } +
        jobs.sorted().map { ActiveFilter.Job(it) }

/** Les mêmes filtres sans celui-ci. */
fun MapFilters.without(filter: ActiveFilter): MapFilters = when (filter) {
    is ActiveFilter.Sector -> copy(sectors = sectors - filter.code)
    is ActiveFilter.Job -> copy(jobs = jobs - filter.label)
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

    /** Tap sur le bouton basculeur de géolocalisation (activer ou désactiver). */
    data object GeolocationToggled : MapIntent

    /** La position n'a pas pu être trouvée (signal faible, GPS coupé…) après l'activation. */
    data object LocationUnavailable : MapIntent

    /** Tap sur le bouton 2D/3D. */
    data object Toggle3D : MapIntent

    /**
     * Synchronise l'état avec la permission réelle (au démarrage de l'écran).
     * Contrairement à [LocationPermissionResult], ne déclenche aucun effet : la carte reste sur Dijon.
     * Permission déjà accordée : la géolocalisation démarre activée (sans recentrer) ;
     * permission retirée dans les réglages : elle se désactive.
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

    /** Bouton « Filtres » du volet : ouvre l'écran 14 avec les filtres actuels. */
    data object FiltersClicked : MapIntent

    /** Croix, voile ou retour système sur l'écran 14 : les choix non appliqués sont abandonnés. */
    data object FiltersDismissed : MapIntent

    /** Un secteur coché ou décoché dans l'écran 14. */
    data class FilterSectorToggled(val code: String) : MapIntent

    /** Le texte du champ « Métier » a changé. */
    data class FilterJobQueryChanged(val text: String) : MapIntent

    /** Un métier coché ou décoché dans l'écran 14. */
    data class FilterJobToggled(val label: String) : MapIntent

    /** « Réinitialiser » dans l'écran 14 : vide les choix (rien n'est appliqué avant « Appliquer »). */
    data object FiltersResetClicked : MapIntent

    /** « Appliquer » : les choix filtrent la carte et la liste, et sont gardés sur l'appareil. */
    data object FiltersApplied : MapIntent

    /** Croix d'une pastille sur la carte : ce filtre seul est retiré, tout de suite. */
    data class ActiveFilterRemoved(val filter: ActiveFilter) : MapIntent

    /** « Supprimer les filtres » (aucun résultat) : tous les filtres sont retirés d'un coup. */
    data object AllFiltersCleared : MapIntent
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