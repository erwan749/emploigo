package com.example.emploigo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/**
 * Bouton « Filtres » du volet Entreprises (maquette 14 : « Filtres · 2 »). Le nombre de filtres
 * actifs s'affiche après un point médian ; sans filtre, juste « Filtres ».
 */
@Composable
fun FilterCountButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val label = if (count > 0) stringResource(R.string.filters_button_count, count) else stringResource(R.string.filters_button)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.textSecondary.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Tune, contentDescription = null, tint = colors.text, modifier = Modifier.size(14.dp))
            Text(label, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

/**
 * Pastille d'un filtre actif, posée sur la carte. La croix retire ce filtre seul (US #33) ;
 * la pastille entière est la zone tactile (48 dp de haut au moins avec sa marge).
 */
@Composable
fun FilterPill(label: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val remove = stringResource(R.string.filters_remove, label)
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(18.dp),
        color = colors.selection,
        modifier = modifier.heightIn(min = 36.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = colors.onSelection,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Largeur bornée plutôt que weight : dans une LazyRow la largeur est infinie et
                // weight y donnerait 0 au texte (pastille réduite à sa croix).
                modifier = Modifier.widthIn(max = PILL_TEXT_MAX_WIDTH),
            )
            Icon(Icons.Filled.Close, contentDescription = remove, tint = colors.onSelection, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Case à cocher et son libellé (maquette 14, « Taille de l'entreprise ») : case de 22 dp aux coins
 * de 7 dp, pleine `selection` avec une coche quand elle est cochée, contour `textSecondary` sinon.
 * Toute la ligne est cliquable.
 */
@Composable
fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val box = RoundedCornerShape(7.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = 44.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(box)
                .background(if (checked) colors.selection else colors.bg)
                .then(if (checked) Modifier else Modifier.border(2.dp, colors.textSecondary, box)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onSelection, modifier = Modifier.size(16.dp))
        }
        Text(label, color = colors.text, fontFamily = Inter, fontSize = 15.sp, modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun FilterWidgetsPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Column(
            Modifier.background(EmploiGoTheme.colors.surface).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterCountButton(count = 2, onClick = {})
            FilterPill("Santé", onRemove = {})
            CheckRow("TPE · moins de 10", checked = true, onToggle = {})
            CheckRow("ETI · 250 à 5 000", checked = false, onToggle = {})
        }
    }
}

/** Un libellé plus long que ça (métier ROME) finit par « … ». */
private val PILL_TEXT_MAX_WIDTH = 220.dp
