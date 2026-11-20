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

@Composable
fun MapScreen(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLogoutClick: () -> Unit )
{
    Box(modifier = Modifier.fillMaxSize()) {
        MaplibreMap(modifier = Modifier.fillMaxSize())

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