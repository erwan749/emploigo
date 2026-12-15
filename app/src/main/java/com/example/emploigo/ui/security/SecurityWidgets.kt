package com.example.emploigo.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.example.emploigo.R
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/** Taille de texte lue dans dimens.xml (les `sp` y sont gardés comme les `dp`). */
@Composable
fun textSize(id: Int): TextUnit = with(androidx.compose.ui.platform.LocalDensity.current) { dimensionResource(id).toSp() }

/**
 * Ligne cliquable des écrans 22 et 21 : icône, titre, sous-titre éventuel et chevron.
 * [danger] la peint aux couleurs de la suppression (fond `danger`, texte `onDanger`, sans chevron).
 */
@Composable
fun SecurityRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    danger: Boolean = false,
    showChevron: Boolean = !danger,
    /** Fond de la ligne : `panel` sur un écran, `bg` dans une feuille (qui est déjà en `surface`). */
    container: Color = EmploiGoTheme.colors.panel,
) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(dimensionResource(R.dimen.row_corner))
    val content = if (danger) colors.onDanger else colors.text
    val secondary = if (danger) colors.onDanger else colors.textOnSurfaceSecondary
    val minHeight = dimensionResource(if (danger) R.dimen.row_danger_height else R.dimen.row_height)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .background(if (danger) colors.danger else container, shape)
            .border(dimensionResource(R.dimen.row_border), if (danger) colors.danger else colors.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(dimensionResource(R.dimen.row_padding)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(dimensionResource(R.dimen.row_icon_size)))
        Column(Modifier.weight(1f)) {
            Text(title, color = content, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = textSize(R.dimen.text_row_title))
            if (subtitle != null) {
                Text(subtitle, color = secondary, fontFamily = Inter, fontSize = textSize(R.dimen.text_row_subtitle))
            }
        }
        if (showChevron) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = content)
        }
    }
}

/** Titre de groupe en capitales (« COMPTE »). */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(vertical = dimensionResource(R.dimen.small_gap)),
        color = EmploiGoTheme.colors.text,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = textSize(R.dimen.text_group),
    )
}
