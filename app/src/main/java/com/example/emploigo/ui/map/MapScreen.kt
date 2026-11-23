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
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.rememberMapState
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
    
    val themeMap = if (appTheme == AppTheme.ML_SOMBRE) "fiord" else "liberty"
    val mapBlackTheme = "https://tiles.openfreemap.org/styles/$themeMap"

    val camera = CameraPosition(center = DIJON, zoom = DIJON_ZOOM, pitch = 0.0 )
    val dynamic = rememberMapState(baseStyle = BaseStyle.Uri(mapBlackTheme), initialCameraPosition = camera)

    LaunchedEffect(dynamic){
        viewModel.effects.collect(){ effect ->
            when(effect){
                is MapEffect.ZoomTo ->
                    dynamic.animateCamera(CameraUpdate(zoom = effect.zoom))
                is MapEffect.PitchTo ->
                    dynamic.animateCamera(CameraUpdate(pitch = effect.pitch))
                is MapEffect.GoTo ->
                    dynamic.animateCamera(
                        CameraUpdate(center = effect.center, zoom = effect.zoom, pitch = effect.zoom)
                    )
            }

        }
    }

    LaunchedEffect(dynamic) {
        snapshotFlow { dynamic.viewport }
            .filterNotNull()
            .debounce(300)
            .collect { viewport ->
                val camera = dynamic.cameraPosition
                viewModel.onIntent(
                    MapIntent.CameraChanged(
                        center = camera.center,
                        zoom = camera.zoom,
                        pitch = camera.pitch,
                        bounds = viewport.visibleBounds.toBoundingBox(),
                    )
                )
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = dynamic)

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.ZoomIn) }) { Text("+") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.ZoomOut) }) { Text("−") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.Recenter) }) { Text("⌖") }
            SmallFloatingActionButton(onClick = { viewModel.onIntent(MapIntent.Toggle3D) }) {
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