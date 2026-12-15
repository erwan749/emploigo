package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.JetBrainsMono

/**
 * Bandeau du haut commun aux écrans de l'app : logo « EMPLOI GO » centré et « Bouton thème ».
 *
 * Le bouton bascule seulement entre le clair et le sombre du thème choisi sur l'écran Apparence
 * (V2, Mission Locale) : soleil en sombre (passe au clair), lune en clair (passe au sombre).
 * Il gère l'inset de la barre d'état ; c'est l'écran qui le place.
 *
 * @param appTheme thème courant, dont la palette fournit les couleurs.
 * @param onToggleMode passe au clair ou au sombre de la même famille.
 */
@Composable
fun EmploiGoHeader(
    appTheme: AppTheme,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = appTheme.palette

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgBar.copy(alpha = 0.94f)),
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(bottom = 10.dp)
                .fillMaxWidth()
                .height(44.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = palette.text)) { append("EMPLOI ") }
                    withStyle(SpanStyle(color = palette.primary)) { append("GO") }
                },
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            IconButton(
                onClick = onToggleMode,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .size(44.dp),
            ) {
                Icon(
                    imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(if (palette.isDark) R.string.theme_to_light else R.string.theme_to_dark),
                    tint = palette.text,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        HorizontalDivider(color = palette.border)
    }
}

@Preview
@Composable
private fun EmploiGoHeaderDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        EmploiGoHeader(appTheme = AppTheme.V2_SOMBRE, onToggleMode = {})
    }
}

@Preview
@Composable
private fun EmploiGoHeaderLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        EmploiGoHeader(appTheme = AppTheme.ML_CLAIR, onToggleMode = {})
    }
}
