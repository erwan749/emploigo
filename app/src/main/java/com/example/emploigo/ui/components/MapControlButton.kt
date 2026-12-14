package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Bouton rond posé sur la carte (recentrer, zoom +, zoom −…), maquette « Contrôle - … » :
 * disque de 40 dp couleur [surfaceInverse][com.example.emploigo.ui.theme.EmploiGoColors.surfaceInverse]
 * (crème sur les thèmes sombres), icône de 15 dp couleur `textInverse`.
 *
 * La zone de toucher fait 48 dp (accessibilité) même si le disque visible en fait 40.
 *
 * @param contentDescription texte lu par TalkBack (obligatoire : le bouton n'a pas de libellé visible).
 */
@Composable
fun MapControlButton(
    icon: ImageVector,
    contentDescription: String,
    appTheme: AppTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Bouton basculeur (géolocalisation) : true = activé, rempli en `primary`. null = simple bouton. */
    checked: Boolean? = null,
) {
    val palette = appTheme.palette
    val on = checked == true
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(
                if (checked == null) Modifier.clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick)
                else Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = { onClick() }),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
                .background(if (on) palette.primary else palette.surfaceInverse, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (on) palette.onPrimary else palette.textInverse,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview
@Composable
private fun MapControlButtonPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Column(Modifier.background(AppTheme.V2_SOMBRE.palette.bg).padding(8.dp)) {
            MapControlButton(Icons.Outlined.MyLocation, "Recentrer", AppTheme.V2_SOMBRE, {})
            MapControlButton(Icons.Outlined.Add, "Zoomer", AppTheme.V2_SOMBRE, {})
            MapControlButton(Icons.Outlined.Remove, "Dézoomer", AppTheme.V2_SOMBRE, {})
        }
    }
}
