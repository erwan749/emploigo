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
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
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
 * Bandeau du haut commun aux écrans de l'app : logo « EMPLOI GO » centré et bouton de thème.
 *
 * Gère lui-même l'inset de la barre d'état et l'ouverture du sélecteur de thème (état d'interface
 * local). Il ne décide pas de sa position : c'est l'écran qui le place (sur la carte, au-dessus d'une liste…).
 *
 * @param appTheme thème courant, dont la palette fournit les couleurs.
 * @param onThemeChange appelé quand l'utilisateur choisit un autre thème.
 * @param onSettingsClick ouvre la feuille « Paramètres » (écran 22) ; sans lui, pas de roue crantée.
 */
@Composable
fun EmploiGoHeader(
    appTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    modifier: Modifier = Modifier,
    onSettingsClick: (() -> Unit)? = null,
) {
    val palette = appTheme.palette
    var showPicker by remember { mutableStateOf(false) }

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
            if (onSettingsClick != null) {
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp)
                        .size(dimensionResource(R.dimen.touch_target_min)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_open),
                        tint = palette.text,
                    )
                }
            }
            IconButton(
                onClick = { showPicker = true },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LightMode,
                    contentDescription = "Changer le thème",
                    tint = palette.text,
                )
            }
        }
        HorizontalDivider(color = palette.border)
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Thème") },
            text = {
                ThemePicker(
                    selected = appTheme,
                    onSelect = {
                        onThemeChange(it)
                        showPicker = false
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("Fermer") }
            },
        )
    }
}

@Preview
@Composable
private fun EmploiGoHeaderDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        EmploiGoHeader(appTheme = AppTheme.V2_SOMBRE, onThemeChange = {})
    }
}

@Preview
@Composable
private fun EmploiGoHeaderLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        EmploiGoHeader(appTheme = AppTheme.ML_CLAIR, onThemeChange = {})
    }
}