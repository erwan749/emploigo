package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/**
 * « Barre de navigation » de la maquette : barre basse de l'écran carte, toujours visible sous le
 * volet « Entreprises ». Chaque onglet ouvre un écran par-dessus la carte (avec une flèche retour).
 *
 * [selected] : onglet de l'écran affiché, en couleur `primary` (Carnet de bord pour le carnet de bord et
 * les favoris, Paramètres pour les écrans ouverts depuis la feuille Paramètres).
 *
 * Un onglet sans action (null) est affiché estompé et ne réagit pas.
 * « Carnet de bord » s'écrit sur deux lignes pour que tout le libellé tienne dans l'onglet.
 */
@Composable
fun MapBottomBar(
    selected: BottomTab?,
    onLogbook: (() -> Unit)?,
    onMap: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    onSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = EmploiGoTheme.colors
    Column(modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding()) {
        HorizontalDivider(thickness = 1.dp, color = colors.textSecondary.copy(alpha = 0.2f))
        Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.Top) {
            Tab(Icons.Outlined.Book, stringResource(R.string.nav_logbook), onLogbook, selected == BottomTab.LOGBOOK)
            Tab(Icons.Outlined.Map, stringResource(R.string.nav_map), onMap, selected == BottomTab.MAP)
            Tab(Icons.Outlined.Search, stringResource(R.string.nav_search), onSearch, selected == BottomTab.SEARCH)
            Tab(Icons.Outlined.Settings, stringResource(R.string.nav_settings), onSettings, selected == BottomTab.SETTINGS)
        }
    }
}

/** Onglets de la barre du bas. */
enum class BottomTab { LOGBOOK, MAP, SEARCH, SETTINGS }

@Composable
private fun RowScope.Tab(icon: ImageVector, label: String, onClick: (() -> Unit)?, selected: Boolean = false) {
    val colors = EmploiGoTheme.colors
    val base = Modifier.weight(1f)
    val clickable = when {
        onClick != null -> base.selectable(selected = selected, role = Role.Tab, onClick = onClick)
        selected -> base.semantics { this.selected = true }
        else -> base.alpha(0.4f).semantics { disabled() }
    }
    val tint = if (selected) colors.accent else colors.textSecondary
    // La couleur seule ne suffit pas (en Saphir clair, accent = textSecondary) : pastille + gras pour l'onglet actif.
    val pill = if (selected) Modifier.background(colors.accent.copy(alpha = 0.16f), RoundedCornerShape(50)) else Modifier
    Column(clickable.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(pill.padding(horizontal = 16.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            color = tint,
            fontFamily = Inter,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(widthDp = 393)
@Composable
private fun MapBottomBarPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        MapBottomBar(selected = BottomTab.MAP, onLogbook = {}, onMap = {}, onSearch = {}, onSettings = {})
    }
}
