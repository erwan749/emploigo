package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/**
 * Message d'erreur posé sur un écran, sans le bloquer : carte arrondie, icône, titre, texte
 * et bouton d'action (« Réessayer »). Mêmes formes que les étiquettes d'entreprise de la
 * maquette (carte crème arrondie, ombre douce) ; couleurs prises dans la palette du thème.
 *
 * Réutilisable par tout écran qui charge des données (carte, recherche, carnet…).
 *
 * @param actionLabel libellé du bouton ; pas de bouton si `null`.
 */
@Composable
fun ErrorBanner(
    title: String,
    message: String,
    appTheme: AppTheme,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.ErrorOutline,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val palette = appTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
            .background(palette.surfaceInverse, shape)
            .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 12.dp)
            // TalkBack lit le message dès qu'il apparaît.
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(palette.danger.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.textInverse, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textInverse,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = message,
                color = palette.textInverseSecondary,
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        if (actionLabel != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Text(actionLabel, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Preview
@Composable
private fun ErrorBannerPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Box(Modifier.background(AppTheme.V2_SOMBRE.palette.bg).padding(16.dp)) {
            ErrorBanner(
                title = "Pas de connexion",
                message = "La carte se rechargera dès que tu seras de nouveau en ligne.",
                appTheme = AppTheme.V2_SOMBRE,
                icon = Icons.Outlined.CloudOff,
                actionLabel = "Réessayer",
            )
        }
    }
}
