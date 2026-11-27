package com.example.emploigo.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.emploigo.R
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Écran de la carte (provisoire : la vraie carte est développée sur la branche feature/map).
 *
 * @param onLogoutClick retour à l'écran de connexion.
 * @param onCompanyListClick ouvre la liste provisoire des entreprises (en attendant les marqueurs).
 */
@Composable
fun MapScreen (
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    onLogoutClick: () -> Unit,
    onCompanyListClick: () -> Unit){
    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()){
        Text("Carte")
        // Temporaire : liste des entreprises, en attendant les marqueurs sur la carte.
        Button(onClick = onCompanyListClick) {
            Text(stringResource(R.string.map_open_company_list))
        }
        Button(onClick = onLogoutClick) {
            Text("Se déconnecter")
        }
    }
}

@Preview
@Composable
fun SimpleComposablePreview() {
    EmploiGoTheme{
        MapScreen(
            appTheme = AppTheme.ML_SOMBRE,
            onThemeChange = {},
            onLogoutClick = {},
            onCompanyListClick = {}
        )
    }
}