package com.example.emploigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.data.EstablishmentRepository
import com.example.emploigo.data.MapSource
import com.example.emploigo.data.filters.FiltersStore
import com.example.emploigo.data.model.EstablishmentName
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.data.toLoadFailure
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

/**
 * ViewModel de l'écran carte (architecture MVI).
 *
 * - La vue lit l'état via [state] et envoie ses actions via [onIntent].
 * - Les ordres ponctuels pour la caméra sortent par [effects] : la vue possède le
 *   `MapState` et exécute elle-même les animations.
 *
 * Ne dépend d'aucun objet d'interface MapLibre ni d'Android : la connexion et l'état du fond de
 * carte arrivent par des intents.
 */
class MapViewModel(
    private val repository: MapSource = AppGraph.establishments,
    private val filtersStore: FiltersStore = AppGraph.filters,
) : ViewModel() {

    // Les filtres gardés sur l'appareil ; s'ils ne peuvent pas être lus, la carte démarre sans filtre.
    private val _state = MutableStateFlow(MapUiState(filters = runCatching { filtersStore.read() }.getOrDefault(MapFilters())))

    /** État courant de la carte, en lecture seule. */
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private val _effects = Channel<MapEffect>(Channel.BUFFERED)

    /**
     * Effets à exécuter une seule fois par la vue (zoom, inclinaison, déplacement).
     * Un [Channel] et non un `StateFlow`, pour ne pas rejouer un effet après une
     * rotation d'écran.
     */
    val effects: Flow<MapEffect> = _effects.receiveAsFlow()

    /** Noms déjà reçus, par SIRET : évite de les redemander à chaque déplacement de la carte. */
    private val names = mutableMapOf<String, EstablishmentName>()

    /** Incrémenté pour relancer le chargement des entreprises sur la même zone (« Réessayer »). */
    private val reloadToken = MutableStateFlow(0)

    /** Chargement de l'aperçu en cours : annulé si on touche une autre entreprise entre-temps. */
    private var previewJob: Job? = null

    /** Chargement de la liste en cours : annulé si on recharge une autre zone. */
    private var listJob: Job? = null

    /** Le jeune a déjà touché le bouton de géolocalisation : son choix l'emporte sur l'état de départ. */
    private var geolocationChosen = false

    /** Recherche de métiers en cours : annulée si le texte change (on attend la fin de la frappe). */
    private var suggestionsJob: Job? = null

    /** Cœurs touchés dans la liste dont l'API n'a pas encore répondu : un second toucher est ignoré. */
    private val pendingFavorites = mutableSetOf<String>()

    /**
     * Point d'entrée unique : traite une action de la vue.
     *
     * Le `when` est exhaustif, donc le compilateur signale tout intent non géré.
     */
    fun onIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.CameraChanged -> {
                _state.update {
                    it.copy(
                        center = intent.center,
                        zoom = intent.zoom,
                        pitch = intent.pitch,
                        visibleBounds = intent.bounds,
                    )
                }
                // Liste visible (volet à mi-hauteur) et carte déplacée : la liste suit la zone.
                val list = _state.value.list
                if (list.expanded && intent.bounds != null && !intent.bounds.sameZone(list.bounds)) loadList(intent.bounds, page = 0)
            }
            MapIntent.ZoomIn -> zoomBy(+1.0)
            MapIntent.ZoomOut -> zoomBy(-1.0)

            MapIntent.GeolocationToggled -> {
                geolocationChosen = true
                val current = _state.value
                when {
                    // Désactiver : le point disparaît tout de suite.
                    current.geolocationOn -> _state.update { it.copy(geolocationOn = false) }
                    current.hasLocationPermission -> {
                        _state.update { it.copy(geolocationOn = true) }
                        send(MapEffect.CenterOnUser)
                    }
                    // Première fois : Android demande l'autorisation ; la suite arrive par LocationPermissionResult.
                    else -> send(MapEffect.RequestLocationPermission)
                }
            }

            is MapIntent.LocationPermissionResult -> {
                _state.update { it.copy(hasLocationPermission = intent.granted, geolocationOn = intent.granted) }
                if (intent.granted) {
                    send(MapEffect.CenterOnUser)
                } else {
                    // Refus : la carte revient sur Dijon, le bouton reste désactivé et un message explique pourquoi.
                    send(MapEffect.GoTo(DIJON, DIJON_ZOOM, 0.0))
                    send(MapEffect.ShowMessage(R.string.geolocation_denied))
                }
            }

            is MapIntent.LocationPermissionSynced -> _state.update {
                it.copy(
                    hasLocationPermission = intent.granted,
                    geolocationOn = if (!intent.granted) false else if (geolocationChosen) it.geolocationOn else true,
                )
            }

            MapIntent.LocationUnavailable -> {
                // La carte continue de marcher ; le point apparaîtra dès qu'une position arrive.
                if (_state.value.geolocationOn) send(MapEffect.ShowMessage(R.string.geolocation_unavailable))
            }

            MapIntent.Toggle3D -> send(
                MapEffect.PitchTo(if (_state.value.is3D) 0.0 else PITCH_3D)
            )

            is MapIntent.ClusterTapped -> {
                val current = _state.value
                // Au moins un cran de zoom, même si MapLibre ne donne pas le zoom de séparation.
                val target = maxOf(intent.expansionZoom ?: 0.0, current.zoom + 1.0)
                    .coerceIn(MIN_ZOOM, MAX_ZOOM)
                send(MapEffect.GoTo(intent.center, target, current.pitch))
            }

            is MapIntent.EstablishmentTapped -> {
                val current = _state.value
                openPreview(intent.siret)
                send(MapEffect.GoTo(intent.position, maxOf(current.zoom, ESTABLISHMENT_ZOOM), current.pitch))
            }

            MapIntent.PreviewClosed -> {
                previewJob?.cancel()
                _state.update { it.copy(preview = null) }
            }

            MapIntent.PreviewRetry -> _state.value.preview?.let { openPreview(it.siret) }

            MapIntent.PreviewFavoriteToggled -> togglePreviewFavorite()

            MapIntent.PreviewOpenClicked ->
                _state.value.preview?.let { send(MapEffect.OpenEstablishment(it.siret)) }

            is MapIntent.ListPositionChanged -> {
                val wasShown = _state.value.list.expanded
                _state.update { it.copy(list = it.list.copy(position = intent.position)) }
                if (intent.position != SheetPosition.COLLAPSED && !wasShown) {
                    val current = _state.value
                    val bounds = current.visibleBounds
                    // Même zone et liste déjà là (retour de la fiche) : rien à recharger.
                    val upToDate = current.list.bounds.sameZone(bounds) && current.list.page >= 0 && current.list.failure == null
                    if (bounds != null && !upToDate) loadList(bounds, page = 0)
                    viewModelScope.launch { repository.loadFavorites() }
                }
            }

            MapIntent.ListEndReached -> {
                val list = _state.value.list
                if (!list.loading && list.hasMore && list.failure == null && list.bounds != null) {
                    loadList(list.bounds, page = list.page + 1)
                }
            }

            MapIntent.ListRetry -> {
                val current = _state.value
                val bounds = current.list.bounds ?: current.visibleBounds
                if (bounds != null) loadList(bounds, page = current.list.page + 1)
            }

            is MapIntent.ListItemClicked -> send(MapEffect.OpenEstablishment(intent.siret))

            is MapIntent.LabelClicked -> send(MapEffect.OpenEstablishment(intent.siret))

            is MapIntent.ListFavoriteToggled -> toggleListFavorite(intent.siret)

            is MapIntent.BasemapStatusChanged ->
                _state.update { it.copy(basemapFailed = intent.failed) }

            MapIntent.Retry -> retry()

            MapIntent.FiltersClicked ->
                _state.update { it.copy(filterSheet = FilterSheet(draft = it.filters)) }

            MapIntent.FiltersDismissed -> {
                suggestionsJob?.cancel()
                _state.update { it.copy(filterSheet = null) }
            }

            is MapIntent.FilterSectorToggled -> updateSheet { it.copy(draft = it.draft.toggleSector(intent.code)) }

            is MapIntent.FilterJobToggled -> {
                val sheet = _state.value.filterSheet ?: return
                val draft = sheet.draft.toggleJob(intent.label)
                if (draft == sheet.draft) send(MapEffect.ShowMessage(R.string.filters_too_many_jobs))
                else updateSheet { it.copy(draft = draft) }
            }

            is MapIntent.FilterJobQueryChanged -> searchJobs(intent.text)

            MapIntent.FiltersResetClicked -> updateSheet { it.copy(draft = MapFilters()) }

            MapIntent.FiltersApplied -> {
                val sheet = _state.value.filterSheet ?: return
                suggestionsJob?.cancel()
                _state.update { it.copy(filterSheet = null) }
                applyFilters(sheet.draft)
            }

            is MapIntent.ActiveFilterRemoved -> applyFilters(_state.value.filters.without(intent.filter))

            MapIntent.AllFiltersCleared -> applyFilters(MapFilters())

            is MapIntent.ConnectivityChanged -> {
                val wasOffline = !_state.value.isOnline
                _state.update { it.copy(isOnline = intent.online) }
                // Retour de la connexion : on recharge ce qui a échoué, sans action de l'utilisateur.
                if (intent.online && wasOffline) retry()
            }
        }
    }

    /**
     * Change les filtres de la carte : ils sont gardés sur l'appareil (jamais sur le serveur), puis
     * la carte et la liste se rechargent avec eux. Les points se rechargent d'eux-mêmes (ils suivent
     * [MapUiState.filters]).
     */
    private fun applyFilters(filters: MapFilters) {
        if (filters == _state.value.filters) return
        // Si l'appareil refuse d'écrire, les filtres s'appliquent quand même pour cette session.
        runCatching { filtersStore.save(filters) }
        _state.update { it.copy(filters = filters) }
        val current = _state.value
        val bounds = current.list.bounds ?: current.visibleBounds
        if (current.list.expanded && bounds != null) loadList(bounds, page = 0)
        else _state.update { it.copy(list = CompanyList(position = it.list.position)) }
    }

    /** Propose des métiers pour le texte tapé, une fois la frappe arrêtée (300 ms). */
    private fun searchJobs(text: String) {
        suggestionsJob?.cancel()
        val typed = text.trim()
        if (typed.length < EstablishmentRepository.MIN_SUGGESTION_LENGTH) {
            updateSheet { it.copy(jobQuery = text, suggestions = emptyList(), suggestionsLoading = false, suggestionsFailed = false) }
            return
        }
        updateSheet { it.copy(jobQuery = text, suggestionsLoading = true, suggestionsFailed = false) }
        suggestionsJob = viewModelScope.launch {
            delay(SUGGESTION_DELAY_MS)
            repository.suggestJobs(typed)
                .onSuccess { jobs -> updateSheet { it.copy(suggestions = jobs, suggestionsLoading = false) } }
                .onFailure { updateSheet { it.copy(suggestionsLoading = false, suggestionsFailed = true) } }
        }
    }

    /** Modifie l'écran 14 seulement s'il est ouvert. */
    private fun updateSheet(change: (FilterSheet) -> FilterSheet) {
        _state.update { s -> s.filterSheet?.let { s.copy(filterSheet = change(it)) } ?: s }
    }

    /** Ouvre l'aperçu (écran 12) et charge la fiche de l'entreprise touchée. */
    private fun openPreview(siret: String) {
        previewJob?.cancel()
        _state.update { it.copy(preview = EstablishmentPreview(siret)) }
        previewJob = viewModelScope.launch {
            repository.detail(siret)
                .onSuccess { detail -> updatePreview(siret) { it.copy(detail = detail, failure = null) } }
                .onFailure { e -> updatePreview(siret) { it.copy(failure = e.toLoadFailure()) } }
        }
    }

    /** Cœur de l'aperçu : change tout de suite, revient en arrière si l'API refuse. */
    private fun togglePreviewFavorite() {
        val preview = _state.value.preview ?: return
        val detail = preview.detail ?: return
        if (preview.favoritePending) return
        val siret = preview.siret
        val wanted = !detail.isFavorite
        updatePreview(siret) { it.copy(detail = detail.copy(isFavorite = wanted), favoritePending = true) }
        viewModelScope.launch {
            val confirmed = repository.setFavorite(siret, wanted).getOrDefault(!wanted)
            updatePreview(siret) { p -> p.copy(detail = p.detail?.copy(isFavorite = confirmed), favoritePending = false) }
        }
    }

    /**
     * Charge une page de la liste. La page 0 remplace la liste (nouvelle zone) ; les suivantes
     * s'ajoutent à la fin. En cas d'échec, ce qui est déjà affiché reste.
     */
    private fun loadList(bounds: BoundingBox, page: Int) {
        listJob?.cancel()
        _state.update {
            val list = if (page == 0) CompanyList(position = it.list.position, bounds = bounds) else it.list
            it.copy(list = list.copy(loading = true, failure = null))
        }
        listJob = viewModelScope.launch {
            repository.page(bounds, page, filters = _state.value.filters)
                .onSuccess { result ->
                    _state.update {
                        val known = it.list.items.map { item -> item.siret }.toSet()
                        it.copy(
                            list = it.list.copy(
                                items = it.list.items + result.items.filter { item -> item.siret !in known },
                                total = result.total,
                                page = result.page,
                                hasMore = result.hasMore(EstablishmentRepository.PAGE_SIZE),
                                loading = false,
                                bounds = bounds,
                            )
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(list = it.list.copy(loading = false, failure = e.toLoadFailure())) } }
        }
    }

    /** Cœur d'une ligne : le dépôt change le favori tout de suite et revient en arrière si l'API refuse. */
    private fun toggleListFavorite(siret: String) {
        if (!pendingFavorites.add(siret)) return
        val wanted = siret !in _state.value.favorites
        viewModelScope.launch {
            repository.setFavorite(siret, wanted)
                .onFailure { send(MapEffect.ShowMessage(R.string.establishment_favorite_error)) }
            pendingFavorites.remove(siret)
        }
    }

    /** Modifie l'aperçu seulement s'il montre encore cette entreprise. */
    private fun updatePreview(siret: String, change: (EstablishmentPreview) -> EstablishmentPreview) {
        _state.update { s -> if (s.preview?.siret == siret) s.copy(preview = change(s.preview)) else s }
    }

    /** Relance ce qui a échoué : le fond de carte (nouvelle tentative) et/ou les entreprises. */
    private fun retry() {
        val current = _state.value
        if (current.basemapFailed) {
            _state.update { it.copy(basemapFailed = false, basemapAttempt = it.basemapAttempt + 1) }
        }
        if (current.companiesFailure != null || current.points.isEmpty()) reloadToken.update { it + 1 }
    }

    /**
     * Choisit les points qui auront une étiquette et en récupère les noms manquants.
     * Si la récupération échoue, on garde les étiquettes actuelles : les points restent affichés.
     */
    private suspend fun updateLabels(candidates: List<EstablishmentPoint>) {
        val chosen = candidates.take(MAX_LABELS)
        val missing = chosen.map { it.siret }.filter { it !in names }
        if (missing.isNotEmpty()) {
            val result = repository.names(missing)
            if (result.isFailure) return
            result.getOrNull()?.forEach { names[it.siret] = it }
        }
        val labels = chosen.mapNotNull { p ->
            names[p.siret]?.let { n ->
                MapLabel(p.siret, n.name, n.sector, Position(longitude = p.longitude, latitude = p.latitude))
            }
        }
        _state.update { it.copy(labels = labels) }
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

    init {
        viewModelScope.launch {
            // Les favoris connus de l'app : les cœurs de la liste se remplissent d'après eux.
            repository.favorites.collect { favorites -> _state.update { it.copy(favorites = favorites) } }
        }
        viewModelScope.launch { repository.loadFavorites() }
        viewModelScope.launch {
            // Favori changé ailleurs (page entreprise) : l'aperçu ouvert se met à jour au retour.
            repository.favoriteChanges.collect { change ->
                updatePreview(change.siret) { p -> p.copy(detail = p.detail?.copy(isFavorite = change.isFavorite)) }
            }
        }
        viewModelScope.launch {
            // Nouvelle zone visible, filtres changés ou « Réessayer » : on (re)charge les points de la zone.
            combine(
                _state.map { it.visibleBounds }.filterNotNull().distinctUntilChanged(),
                _state.map { it.filters }.distinctUntilChanged(),
                reloadToken,
            ) { bounds, filters, _ -> bounds to filters }
                .collectLatest { (bounds, filters) ->
                    _state.update { it.copy(isLoading = true) }
                    repository.points(bounds, filters)
                        .onSuccess { list ->
                            // Une liste vide est une zone sans entreprise : jamais une erreur.
                            _state.update { it.copy(points = list, isLoading = false, companiesFailure = null, pointsLoaded = true) }
                        }
                        .onFailure { e ->
                            // Les points déjà affichés restent : la carte reste utilisable.
                            _state.update { it.copy(isLoading = false, companiesFailure = e.toLoadFailure()) }
                        }
                }
        }
        viewModelScope.launch {
            // Les entreprises les plus proches du centre de l'écran, là où le jeune regarde.
            _state.map { s ->
                if (s.zoom < LABEL_MIN_ZOOM) emptyList()
                else s.points.sortedBy { p -> distance2(p, s.center) }.take(MAX_LABELS)
            }
                .distinctUntilChanged()
                .collectLatest { candidates -> updateLabels(candidates) }
        }
    }

    private companion object {
        /** Attente après la dernière lettre tapée avant de demander des métiers à l'API. */
        const val SUGGESTION_DELAY_MS = 300L
    }

    /** Carré d'une distance approchée (longitude corrigée par la latitude) : suffit pour trier. */
    private fun distance2(p: EstablishmentPoint, center: Position): Double {
        val dx = (p.longitude - center.longitude) * kotlin.math.cos(Math.toRadians(center.latitude))
        val dy = p.latitude - center.latitude
        return dx * dx + dy * dy
    }
}
