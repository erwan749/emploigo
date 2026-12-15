package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.emploigo.R
import com.example.emploigo.ui.security.textSize
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/**
 * Bannière d'information (pas d'erreur), lue par le lecteur d'écran dès qu'elle apparaît :
 * demande de suppression enregistrée ou mot de passe réinitialisé (écran 04), lien envoyé (écran 05).
 */
@Composable
fun InfoNotice(title: String, message: String, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(dimensionResource(R.dimen.row_corner))
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .border(dimensionResource(R.dimen.row_border), colors.info, shape)
            .padding(dimensionResource(R.dimen.row_padding))
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.info)
        Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap) / 2)) {
            Text(title, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = textSize(R.dimen.text_row_title))
            Text(message, color = colors.text, fontFamily = Inter, fontSize = textSize(R.dimen.text_small))
        }
    }
}

@Preview
@Composable
private fun InfoNoticePreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        InfoNotice("Lien envoyé", "Si un compte existe avec cette adresse, tu vas recevoir un e-mail.")
    }
}
