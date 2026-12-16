package com.example.emploigo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.LocalAppTheme

/**
 * Logo « EmploiGo » (composant Figma « Logo EmploiGo », 756:8170) : une variante par thème,
 * comme le demande la description du composant. Le dessin garde ses proportions (1422 x 360).
 *
 * Tailles de la maquette : 142 dp de large dans le bandeau du haut, 210 dp sur la connexion.
 *
 * @param width largeur affichée ; la hauteur suit les proportions du logo.
 * @param appTheme thème dont on prend la variante ; par défaut, le thème courant de l'app.
 */
@Composable
fun EmploiGoLogo(
    modifier: Modifier = Modifier,
    width: Dp = 142.dp,
    appTheme: AppTheme = LocalAppTheme.current,
) {
    Image(
        painter = painterResource(logoFor(appTheme)),
        contentDescription = stringResource(R.string.app_name),
        // Le rapport largeur / hauteur du dessin : sans lui, l'image garderait sa hauteur de 36 dp.
        modifier = modifier.width(width).aspectRatio(LOGO_RATIO),
    )
}

/** Proportions du composant Figma (1422 x 360). */
private const val LOGO_RATIO = 1422f / 360f

@DrawableRes
private fun logoFor(appTheme: AppTheme): Int = when (appTheme) {
    AppTheme.V2_SOMBRE -> R.drawable.logo_emploigo_v2_sombre
    AppTheme.V2_CLAIR -> R.drawable.logo_emploigo_v2_clair
    AppTheme.ML_SOMBRE -> R.drawable.logo_emploigo_ml_sombre
    AppTheme.ML_CLAIR -> R.drawable.logo_emploigo_ml_clair
}

@Preview(showBackground = true)
@Composable
private fun EmploiGoLogoPreview() {
    Column {
        AppTheme.entries.forEach { theme ->
            EmploiGoTheme(appTheme = theme) {
                EmploiGoLogo(Modifier.padding(8.dp), width = 210.dp)
            }
        }
    }
}
