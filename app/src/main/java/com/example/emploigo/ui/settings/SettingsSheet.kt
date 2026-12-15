package com.example.emploigo.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.emploigo.R
import com.example.emploigo.ui.security.GroupLabel
import com.example.emploigo.ui.security.SecurityRow
import com.example.emploigo.ui.security.textSize
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.JetBrainsMono

/**
 * Feuille 22 « Paramètres » (Figma 486:1888), groupe « Compte » seulement (le reste viendra avec
 * d'autres US). Se ferme par « Fermer », par glissement ou par le retour (onDismiss).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(onDismiss: () -> Unit, onSecurity: () -> Unit, onLogout: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // La surface ML sombre est translucide : on la rend opaque sur le fond de l'app.
        containerColor = EmploiGoTheme.colors.surface.compositeOver(EmploiGoTheme.colors.bg),
        scrimColor = EmploiGoTheme.colors.scrim,
    ) {
        SettingsContent(onDismiss, onSecurity, onLogout)
    }
}

@Composable
private fun SettingsContent(onDismiss: () -> Unit, onSecurity: () -> Unit, onLogout: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dimensionResource(R.dimen.sheet_padding))
            .padding(bottom = dimensionResource(R.dimen.sheet_bottom_gap)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap)),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_title),
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = textSize(R.dimen.text_sheet_title),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(dimensionResource(R.dimen.touch_target_min))) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_close), tint = colors.text)
            }
        }
        GroupLabel(stringResource(R.string.settings_group_account))
        SecurityRow(Icons.Outlined.Shield, stringResource(R.string.settings_security), onClick = onSecurity, container = colors.bg)
        SecurityRow(
            Icons.AutoMirrored.Outlined.Logout,
            stringResource(R.string.settings_logout),
            onClick = onLogout,
            showChevron = false,
            container = colors.bg,
        )
    }
}

@Preview
@Composable
private fun SettingsDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { SettingsContent({}, {}, {}) }
}

@Preview
@Composable
private fun SettingsLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) { SettingsContent({}, {}, {}) }
}
