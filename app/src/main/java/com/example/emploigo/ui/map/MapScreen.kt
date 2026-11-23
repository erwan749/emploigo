package com.example.emploigo.ui.map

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

@Composable
fun MapScreen(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLogoutClick: () -> Unit )
{
    val themeMap = if (appTheme == AppTheme.ML_SOMBRE) "fiord" else "liberty"
    val mapBlackTheme = "https://tiles.openfreemap.org/styles/$themeMap"
    val camera = CameraPosition(center = Position(latitude = 46.6, longitude = 2.5), zoom = 5.0, pitch = 0.0 )
    val dynamic = rememberMapState(baseStyle = BaseStyle.Uri(mapBlackTheme), initialCameraPosition = camera)
    Box(modifier = Modifier.fillMaxSize()) {
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = dynamic)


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