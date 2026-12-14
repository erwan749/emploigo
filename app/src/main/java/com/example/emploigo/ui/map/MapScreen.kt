package com.example.emploigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.ui.establishment.haversineMeters
import com.example.emploigo.ui.components.MapBottomBar
import kotlin.math.roundToInt
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.internetAvailability
import com.example.emploigo.ui.components.EmploiGoHeader
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.components.FilterPill
import com.example.emploigo.ui.components.MapControlButton
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.format
import org.maplibre.compose.expressions.dsl.nil
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.and
import org.maplibre.compose.expressions.dsl.span
import org.maplibre.compose.expressions.dsl.step
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.rememberLocationState
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.getBaseSource
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.Geometry
import org.maplibre.spatialk.geojson.Point

/** Police du compteur des groupes : la seule présente dans les glyphes de « fiord » ET de « liberty ». */
private val CLUSTER_FONT = listOf("Noto Sans Regular")

/** Attente maximale de la première position après l'activation de la géolocalisation. */
private const val LOCATION_TIMEOUT_MS = 10_000L

/** Rayon et contour d'un point d'entreprise (maquette « Marqueur - point » : 14 px, contour 2 px). */
private val DOT_RADIUS = 7.dp
private val DOT_STROKE = 2.dp

@OptIn(FlowPreview::class)
@Composable
fun MapScreen(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLogoutClick: () -> Unit,
    /** Ouvre la page entreprise (écran 13) ; latitude / longitude du jeune, ou null s'il ne l'a pas partagée. */
    onOpenEstablishment: (siret: String, latitude: Double?, longitude: Double?) -> Unit,
    /** Onglet « Carnet de bord » de la barre du bas (écran 15) ; même position que pour la fiche. */
    onOpenLogbook: (latitude: Double?, longitude: Double?) -> Unit,
    /** Ouvre la feuille « Paramètres » (écran 22, US 31) depuis la roue crantée de l'en-tête. */
    onSettingsClick: () -> Unit,
    viewModel: MapViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val palette = appTheme.palette
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Contour crème des points : #FAFBF3 en V2, blanc en Mission Locale (maquette).
    val dotStroke = if (appTheme == AppTheme.V2_SOMBRE || appTheme == AppTheme.V2_CLAIR) Color(0xFFFAFBF3) else Color.White
    val groupColors = listOf(palette.company1, palette.company2, palette.company3, palette.company4)

    // Changer l'URL (paramètre retry) force MapLibre à recharger le style après un échec.
    val themeMap = if (palette.isDark) "fiord" else "liberty"
    val styleUrl = "https://tiles.openfreemap.org/styles/$themeMap" +
        if (state.basemapAttempt > 0) "?retry=${state.basemapAttempt}" else ""

    val locationState = rememberLocationState()
    val permissionGranted = locationState.permission is LocationPermission.Granted
    // Géolocalisation activée par le bouton ET permise par Android : point de position et distances.
    val showUser = state.geolocationOn && permissionGranted
    // Position du jeune seulement s'il l'a activée. Elle reste sur l'appareil : jamais envoyée à l'API.
    val userPosition = if (showUser) locationState.lastLocation?.position else null
    val snackbar = remember { SnackbarHostState() }
    // Hauteur de l'en-tête « EMPLOI GO » : le volet déplié s'arrête juste dessous.
    var headerHeight by remember { mutableIntStateOf(0) }
    // Hauteur de la barre du bas (barre système comprise) : volet, contrôles et mentions se posent dessus.
    var barHeight by remember { mutableIntStateOf(0) }
    val barDp = with(LocalDensity.current) { barHeight.toDp() }

    val data = remember(state.points) { toFeatureCollection(state.points) }

    // Le contenu de la carte est déclaré pendant la création de `dynamic` : il le retrouve ici.
    val mapRef = remember { mutableStateOf<MapState?>(null) }

    val dynamic = rememberMapState(
        baseStyle = BaseStyle.Uri(styleUrl),
        // Le ViewModel survit à la page entreprise : au retour, la carte reprend là où elle était.
        initialCameraPosition = CameraPosition(center = state.center, zoom = state.zoom, pitch = state.pitch),
    ) {
        // 3D uniquement pour fiord : liberty a déjà sa propre couche "building-3d"
        if (palette.isDark) {
            getBaseSource<VectorTileSource>(id = "openmaptiles")?.let { tiles ->
                Anchor.Above("building") {
                    FillExtrusionLayer(
                        id = "emploigo-building-3d",
                        source = tiles,
                        sourceLayer = "building",
                        minZoom = 14f,
                        filter = feature["hide_3d"] eq nil(),
                        height = feature["render_height"].asNumber(const(0f)),
                        base = feature["render_min_height"].asNumber(const(0f)),
                        color = const(Color(0xFF3A4278)),
                        opacity = const(0.8f),
                    )
                }
            }
        }

        // Regroupement fait par MapLibre, sur les entreprises déjà reçues pour la zone visible.
        val companies = rememberGeoJsonSource(GeoJsonData.Features(data)) {
            cluster = true
            clusterRadius = CLUSTER_RADIUS
            clusterMaxZoom = CLUSTER_MAX_ZOOM
        }
        val isCluster = feature.has(PROP_POINT_COUNT)
        val pointCount = feature[PROP_POINT_COUNT].asNumber(const(0f))

        // Groupes : disque plein, halo translucide (comme le halo de position), taille selon le nombre.
        CircleLayer(
            id = "entreprise-clusters",
            source = companies,
            filter = isCluster,
            color = const(palette.surfaceInverse),
            radius = step(
                pointCount,
                const(16.dp),
                10 to const(19.dp),
                50 to const(22.dp),
                200 to const(26.dp),
            ),
            strokeColor = const(palette.surfaceInverse.copy(alpha = 0.35f)),
            strokeWidth = const(6.dp),
            onClick = { features ->
                val tapped = features.firstOrNull() ?: return@CircleLayer ClickResult.Pass
                val center = (tapped.geometry as? Point)?.coordinates ?: return@CircleLayer ClickResult.Pass
                scope.launch {
                    // Zoom où le groupe se sépare ; null si la source a changé entre-temps.
                    val zoom = runCatching {
                        mapRef.value?.style?.sources?.get(companies)?.getClusterExpansionZoom(tapped)
                    }.getOrNull()
                    viewModel.onIntent(MapIntent.ClusterTapped(center, zoom))
                }
                ClickResult.Consume
            },
        )
        SymbolLayer(
            id = "entreprise-cluster-count",
            source = companies,
            filter = isCluster,
            textField = format(span(feature[PROP_POINT_COUNT_ABBREVIATED].asString(const("")))),
            textFont = const(CLUSTER_FONT),
            textSize = const(13.sp),
            textColor = const(palette.textInverse),
            textAllowOverlap = const(true),
            textIgnorePlacement = const(true),
        )

        // Entreprises seules : une couche par groupe de couleur.
        groupColors.forEachIndexed { group, color ->
            CircleLayer(
                id = "entreprise-$group",
                source = companies,
                filter = !isCluster and (feature[PROP_GROUP].asNumber(const(-1f)) eq const(group.toFloat())),
                color = const(color),
                radius = const(DOT_RADIUS),
                strokeColor = const(dotStroke),
                strokeWidth = const(DOT_STROKE),
                onClick = { features -> onEstablishmentClick(features, viewModel) },
            )
        }

        if (showUser) {
            LocationIndicatorLayer(id = "user", locationState = locationState)
        }
    }

    SideEffect { mapRef.value = dynamic }

    LaunchedEffect(dynamic) {
        viewModel.effects.collect { effect ->
            // Chaque effet dans sa propre coroutine : un geste sur la carte annule l'animation en
            // cours (CancellationException) ; sans ça, l'annulation arrêtait cette boucle et plus
            // aucun bouton (zoom, recentrer, 3D) ne répondait.
            launch {
            when (effect) {
                is MapEffect.ZoomTo ->
                    dynamic.animateCamera(CameraUpdate(zoom = effect.zoom))
                is MapEffect.PitchTo ->
                    dynamic.animateCamera(CameraUpdate(pitch = effect.pitch))
                is MapEffect.GoTo ->
                    dynamic.animateCamera(
                        CameraUpdate(center = effect.center, zoom = effect.zoom, pitch = effect.pitch)
                    )
                MapEffect.RequestLocationPermission -> {
                    val permission = locationState.permission
                    if (permission is LocationPermission.NotGranted && permission.canRequest == false) {
                        // Refus définitif : Android n'affiche plus la fenêtre, retour sur Dijon
                        viewModel.onIntent(MapIntent.LocationPermissionResult(false))
                    } else {
                        locationState.requestPermission()
                    }
                }
                MapEffect.CenterOnUser -> {
                    // Juste après l'autorisation, la première position peut mettre un instant à arriver.
                    val position = locationState.lastLocation?.position
                        ?: withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                            snapshotFlow { locationState.lastLocation }.filterNotNull().first()
                        }?.position
                    // Introuvable : la carte ne bouge pas, le message vient de LocationUnavailable.
                    if (position != null) dynamic.animateCamera(CameraUpdate(center = position, zoom = 15.0))
                }
                is MapEffect.ShowMessage -> snackbar.showSnackbar(context.getString(effect.message))
                is MapEffect.OpenEstablishment -> {
                    // Position transmise seulement si le jeune l'a partagée : la fiche affiche alors la distance.
                    onOpenEstablishment(effect.siret, userPosition?.latitude, userPosition?.longitude)
                }
            }
            }
        }
    }

    // Fond de carte : MapLibre dit s'il a échoué (hors-ligne, serveur de tuiles en panne…).
    LaunchedEffect(dynamic) {
        snapshotFlow { dynamic.style.loadState }
            .mapNotNull { load ->
                when (load) {
                    is StyleLoadState.Failed -> true
                    StyleLoadState.Ready -> false
                    else -> null // en cours : on attend la fin
                }
            }
            .distinctUntilChanged()
            .collect { failed -> viewModel.onIntent(MapIntent.BasemapStatusChanged(failed)) }
    }

    // Chaque chargement du style (démarrage, changement de thème, « Réessayer ») remet les
    // icônes de lieux du fond de carte : on les masque à nouveau à chaque fois.
    LaunchedEffect(dynamic) {
        snapshotFlow { dynamic.style.loadState }
            .collectLatest { load -> if (load == StyleLoadState.Ready) hideBasemapPoi(dynamic) }
    }

    // Connexion de l'appareil : son retour relance le chargement sans action de l'utilisateur.
    LaunchedEffect(context) {
        context.internetAvailability().collect { online ->
            viewModel.onIntent(MapIntent.ConnectivityChanged(online))
        }
    }

    // Géolocalisation activée sans position au bout de 10 s (GPS coupé, signal faible) : on le dit.
    LaunchedEffect(showUser) {
        if (!showUser) return@LaunchedEffect
        val found = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            snapshotFlow { locationState.lastLocation }.filterNotNull().first()
        }
        if (found == null) viewModel.onIntent(MapIntent.LocationUnavailable)
    }

    LaunchedEffect(locationState) {
        var first = true
        snapshotFlow { locationState.permission is LocationPermission.Granted }
            .distinctUntilChanged()
            .collect { granted ->
                if (first) {
                    // Démarrage : on synchronise sans bouger la carte
                    viewModel.onIntent(MapIntent.LocationPermissionSynced(granted))
                    first = false
                } else {
                    // Changement après une demande : on centre (ou on retombe sur Dijon)
                    viewModel.onIntent(MapIntent.LocationPermissionResult(granted))
                }
            }
    }

    LaunchedEffect(dynamic) {
        snapshotFlow { dynamic.viewport }
            .filterNotNull()
            .debounce(300)
            .collect { viewport ->
                val current = dynamic.cameraPosition
                viewModel.onIntent(
                    MapIntent.CameraChanged(
                        center = current.center,
                        zoom = current.zoom,
                        pitch = current.pitch,
                        bounds = viewport.visibleBounds.toBoundingBox(),
                    )
                )
            }
    }

    // Fond uni sous la carte : si le style ne charge pas, l'écran reste aux couleurs du thème.
    Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
        // Sans les ornements de MapLibre (boussole, logo, bouton « i ») : l'app a ses propres contrôles.
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = dynamic, overlay = {})

        // Mention obligatoire des données (licence ODbL d'OpenStreetMap, conditions d'OpenFreeMap).
        Text(
            text = "© OpenFreeMap · OpenMapTiles · OpenStreetMap",
            color = palette.textSecondary.copy(alpha = 0.45f),
            fontSize = 7.sp,
            lineHeight = 7.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                // Au-dessus du volet « Entreprises » replié, lui-même posé sur la barre du bas.
                .padding(start = 6.dp, bottom = barDp + 76.dp),
        )

        val viewport = dynamic.viewport
        if (viewport != null && state.labels.isNotEmpty()) {
            LabelsOverlay(
                labels = state.labels,
                appTheme = appTheme,
                project = { label -> dynamic.screenLocationFromPosition(label.position) },
                onClick = { label -> viewModel.onIntent(MapIntent.LabelClicked(label.siret)) },
            )
        }

        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            EmploiGoHeader(
                appTheme = appTheme,
                onThemeChange = onThemeChange,
                onSettingsClick = onSettingsClick,
                modifier = Modifier.onSizeChanged { headerHeight = it.height },
            )
            // Provisoire, en attendant l'écran Paramètres (22) et la barre de navigation.
            TextButton(onClick = onLogoutClick, modifier = Modifier.align(Alignment.End).padding(end = 8.dp)) {
                Text("Se déconnecter", color = palette.text, fontSize = 12.sp)
            }
            // Filtres actifs en pastilles : la croix en retire un, tout de suite (US #33).
            val active = state.filters.active()
            if (active.isNotEmpty()) LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(active, key = { it.toString() }) { filter ->
                    FilterPill(
                        label = when (filter) {
                            is ActiveFilter.Sector -> sectorLabel(filter.code)
                            is ActiveFilter.Job -> filter.label
                        },
                        onRemove = { viewModel.onIntent(MapIntent.ActiveFilterRemoved(filter)) },
                    )
                }
            }
            val error = state.error
            if (error != null) {
                MapErrorMessage(
                    error = error,
                    appTheme = appTheme,
                    onRetry = { viewModel.onIntent(MapIntent.Retry) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else if (state.noFilterResult) {
                ErrorBanner(
                    title = stringResource(R.string.filters_no_result),
                    message = stringResource(R.string.filters_no_result_message),
                    appTheme = appTheme,
                    icon = Icons.Outlined.FilterAltOff,
                    actionLabel = stringResource(R.string.filters_clear_all),
                    onAction = { viewModel.onIntent(MapIntent.AllFiltersCleared) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }

        // Contrôles masqués quand la liste couvre le bas de la carte.
        if (!state.list.expanded) Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = barDp + 88.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MapControlButton(
                icon = Icons.Outlined.MyLocation,
                contentDescription = stringResource(if (state.geolocationOn) R.string.geolocation_on else R.string.geolocation_off),
                appTheme = appTheme,
                checked = state.geolocationOn,
                onClick = { viewModel.onIntent(MapIntent.GeolocationToggled) },
            )
            MapControlButton(Icons.Outlined.Add, stringResource(R.string.map_zoom_in), appTheme,
                onClick = { viewModel.onIntent(MapIntent.ZoomIn) })
            MapControlButton(Icons.Outlined.Remove, stringResource(R.string.map_zoom_out), appTheme,
                onClick = { viewModel.onIntent(MapIntent.ZoomOut) })
            MapControlButton(
                icon = if (state.is3D) Icons.Outlined.Map else Icons.Outlined.ViewInAr,
                contentDescription = stringResource(if (state.is3D) R.string.map_toggle_2d else R.string.map_toggle_3d),
                appTheme = appTheme,
                onClick = { viewModel.onIntent(MapIntent.Toggle3D) },
            )
        }

        MapBottomBar(
            onLogbook = { onOpenLogbook(userPosition?.latitude, userPosition?.longitude) },
            onSearch = null,
            onSettings = null,
            modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { barHeight = it.height },
        )

        val preview = state.preview
        if (preview == null) {
            // Retour système sur la liste dépliée : on la replie au lieu de quitter la carte.
            BackHandler(enabled = state.list.expanded) { viewModel.onIntent(MapIntent.ListPositionChanged(SheetPosition.COLLAPSED)) }
            val topPadding = with(LocalDensity.current) { headerHeight.toDp() }
            CompaniesSheet(
                list = state.list,
                count = state.companyCount,
                favorites = state.favorites,
                userPosition = userPosition,
                filterCount = state.filters.count,
                onIntent = viewModel::onIntent,
                // Toute la place entre l'en-tête et la barre du bas ; le volet glisse dedans.
                modifier = Modifier.fillMaxSize().padding(top = topPadding, bottom = barDp),
            )
        } else {
            // Retour système : ferme l'aperçu au lieu de quitter la carte.
            BackHandler { viewModel.onIntent(MapIntent.PreviewClosed) }
            val user = userPosition
            val target = preview.detail?.let { d -> d.latitude?.let { lat -> d.longitude?.let { lng -> lat to lng } } }
            val distance = if (user != null && target != null) {
                haversineMeters(user.latitude, user.longitude, target.first, target.second).roundToInt()
            } else null
            EstablishmentPreviewSheet(
                preview = preview,
                distanceMeters = distance,
                onIntent = viewModel::onIntent,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Écran 14 « Filtres » par-dessus tout (barre du bas comprise, comme la maquette).
        state.filterSheet?.let { sheet ->
            BackHandler { viewModel.onIntent(MapIntent.FiltersDismissed) }
            FiltersSheet(
                sheet = sheet,
                onIntent = viewModel::onIntent,
                top = with(LocalDensity.current) { headerHeight.toDp() } + 14.dp,
            )
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = barDp + 80.dp))
    }
}

/**
 * Couches d'icônes de commerces et lieux du style « liberty » (fiord n'en a pas) : elles doublent
 * nos points d'entreprise. Les arrêts de transport (« poi_transit ») sont masqués aussi : seuls
 * nos repères restent sur la carte.
 */
private val BASEMAP_POI_LAYERS = listOf("poi_r1", "poi_r7", "poi_r20", "poi_transit")

/**
 * Masque les icônes de lieux du fond de carte ; à refaire après chaque chargement du style.
 * Les couches peuvent être publiées un peu après l'état « prêt » : on réessaie quelques fois.
 */
private suspend fun hideBasemapPoi(map: MapState) {
    val remaining = BASEMAP_POI_LAYERS.toMutableSet()
    repeat(10) {
        remaining.removeAll { id ->
            val layer = map.style.layers[id]?.asMutable ?: return@removeAll false
            layer.setLayoutProperty("visibility", JsonPrimitive("none"))
            true
        }
        // Style sombre (fiord) : ces couches n'existent pas, on s'arrête après 10 essais (2 s).
        if (remaining.isEmpty()) return
        delay(200)
    }
}

/** Tap sur une entreprise seule : envoie son SIRET et sa position au ViewModel. */
private fun onEstablishmentClick(
    features: List<Feature<Geometry, JsonObject?>>,
    viewModel: MapViewModel,
): ClickResult {
    val tapped = features.firstOrNull() ?: return ClickResult.Pass
    val siret = tapped.properties?.get(PROP_SIRET)?.jsonPrimitive?.content ?: return ClickResult.Pass
    val position = (tapped.geometry as? Point)?.coordinates ?: return ClickResult.Pass
    viewModel.onIntent(MapIntent.EstablishmentTapped(siret, position))
    return ClickResult.Consume
}

/** Message d'erreur de la carte, choisi selon ce qui a échoué et pourquoi. */
@Composable
private fun MapErrorMessage(
    error: MapError,
    appTheme: AppTheme,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offline = error.failure == LoadFailure.OFFLINE
    val title = stringResource(
        when {
            offline -> R.string.map_error_offline_title
            error.source == MapErrorSource.BASEMAP -> R.string.map_error_basemap_title
            else -> R.string.map_error_companies_title
        }
    )
    val message = stringResource(
        when {
            offline -> R.string.map_error_offline_message
            error.source == MapErrorSource.BASEMAP -> R.string.map_error_basemap_message
            error.failure == LoadFailure.TIMEOUT -> R.string.map_error_timeout_message
            else -> R.string.map_error_companies_message
        }
    )
    ErrorBanner(
        title = title,
        message = message,
        appTheme = appTheme,
        icon = if (offline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
        actionLabel = stringResource(R.string.map_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}

@Preview
@Composable
private fun MapScreenPreview() {
    EmploiGoTheme {
        MapScreen(
            appTheme = AppTheme.ML_SOMBRE,
            onThemeChange = {},
            onLogoutClick = {},
            onOpenLogbook = { _, _ -> },
            onOpenEstablishment = { _, _, _ -> },
            onSettingsClick = {},
        )
    }
}
