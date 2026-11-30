package com.example.emploigo.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import org.maplibre.compose.map.MaplibreMap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.ui.components.EmploiGoHeader
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.nil
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.rememberLocationState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.getBaseSource
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle

@OptIn(FlowPreview::class)
@Composable
fun MapScreen(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLogoutClick: () -> Unit,
    viewModel: MapViewModel = viewModel(),)
{
    val state by viewModel.state.collectAsState()

    val radiusDot = const(7.dp)
    val strokeDot = Color(0xFFFAFBF3)
    val strokeWidthDot = const(2.dp)
    
    val themeMap = if (appTheme.palette.isDark) "fiord" else "liberty"
    val mapBlackTheme = "https://tiles.openfreemap.org/styles/$themeMap"

    val camera = CameraPosition(center = DIJON, zoom = DIJON_ZOOM, pitch = 0.0 )

    val locationState = rememberLocationState()
    val permissionGranted = locationState.permission is LocationPermission.Granted

    val dynamic = rememberMapState(
        baseStyle = BaseStyle.Uri(mapBlackTheme),
        initialCameraPosition = camera,
    ) {
        // 3D uniquement pour fiord : liberty a déjà sa propre couche "building-3d"
        if (appTheme.palette.isDark) {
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

        val data = remember(state.points) {toFeatureCollection(state.points)}
        val entreprise = rememberGeoJsonSource(GeoJsonData.Features(data))

        CircleLayer(
            id = "entreprise-0",
            source = entreprise,
            filter = feature["group"].asNumber(const(-1f)) eq const(0f),
            color = const(appTheme.palette.company1),
            radius = radiusDot,
            strokeColor = const(strokeDot),
            strokeWidth = strokeWidthDot
        )
        CircleLayer(
            id = "entreprise-1",
            source = entreprise,
            filter = feature["group"].asNumber(const(-1f)) eq const(1f),
            color = const(appTheme.palette.company2),
            radius = radiusDot,
            strokeColor = const(strokeDot),
            strokeWidth = strokeWidthDot
        )

        CircleLayer(
            id = "entreprise-2",
            source = entreprise,
            filter = feature["group"].asNumber(const(-1f)) eq const(2f),
            color = const(appTheme.palette.company3),
            radius = radiusDot,
            strokeColor = const(strokeDot),
            strokeWidth = strokeWidthDot
        )

        CircleLayer(
            id = "entreprise-3",
            source = entreprise,
            filter = feature["group"].asNumber(const(-1f)) eq const(3f),
            color = const(appTheme.palette.company4),
            radius = radiusDot,
            strokeColor = const(strokeDot),
            strokeWidth = strokeWidthDot
        )

        if (permissionGranted) {
            LocationIndicatorLayer(id = "user", locationState = locationState)
        }
    }

    LaunchedEffect(dynamic){
        viewModel.effects.collect(){ effect ->
            when(effect){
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
                    val position = locationState.lastLocation?.position
                    dynamic.animateCamera(
                        if (position != null) CameraUpdate(center = position, zoom = 15.0)
                        else CameraUpdate(center = DIJON, zoom = DIJON_ZOOM)
                    )
                }
            }

        }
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
                val curent = dynamic.cameraPosition
                viewModel.onIntent(
                    MapIntent.CameraChanged(
                        center = curent.center,
                        zoom = curent.zoom,
                        pitch = curent.pitch,
                        bounds = viewport.visibleBounds.toBoundingBox(),
                    )
                )
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = dynamic)

        val viewport = dynamic.viewport
        if (viewport != null && state.labels.isNotEmpty()) {
            LabelsOverlay(
                labels = state.labels,
                appTheme = appTheme,
                project = { label -> dynamic.screenLocationFromPosition(label.position) },
            )
        }

        EmploiGoHeader(
            appTheme = appTheme,
            onThemeChange = onThemeChange,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.Recenter) }, shape = CircleShape) { Text("⌖") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.ZoomIn) }, shape = CircleShape) { Text("+") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.ZoomOut) }, shape = CircleShape) { Text("−") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.Toggle3D) }, shape = CircleShape) {
                Text(if (state.is3D) "2D" else "3D")
            }
        }

        Button(
            onClick = onLogoutClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text("Se déconnecter")
        }
    }
}

@Preview
@Composable
private fun MapScreenPreview() {
    EmploiGoTheme{
        MapScreen(
            appTheme = AppTheme.ML_SOMBRE,
            onThemeChange = {},
            onLogoutClick = {}
        )
    }
}