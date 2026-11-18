package com.example.emploigo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Sélecteur de palette : une ligne par thème de [AppTheme], avec un aperçu de ses couleurs.
 * Composant sans état : le thème choisi est géré par l'appelant (state hoisting).
 */
@Composable
fun ThemePicker(
    selected: AppTheme,
    onSelect: (AppTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppTheme.entries.forEach { theme ->
            ThemeOption(
                theme = theme,
                isSelected = theme == selected,
                onClick = { onSelect(theme) },
            )
        }
    }
}

@Composable
private fun ThemeOption(
    theme: AppTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val palette = theme.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.selection else colors.border,
                ),
                shape = shape,
            )
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Aperçu : fond, surface, couleur principale, couleur de sélection du thème proposé
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(palette.bg, palette.surface, palette.primary, palette.selection)
                .forEach { Swatch(it) }
        }
        Text(
            text = theme.label,
            color = colors.text,
            modifier = Modifier.weight(1f),
        )
        // Le choix n'est pas signalé par la couleur seule : on ajoute une coche
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = colors.selection,
            )
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .background(color, CircleShape)
            .border(1.dp, EmploiGoTheme.colors.border, CircleShape),
    )
}

@Preview
@Composable
private fun ThemePickerPreview() {
    var selected by remember { mutableStateOf(AppTheme.ML_SOMBRE) }
    EmploiGoTheme(appTheme = selected) {
        Box(
            modifier = Modifier
                .background(EmploiGoTheme.colors.bg)
                .padding(16.dp),
        ) {
            ThemePicker(selected = selected, onSelect = { selected = it })
        }
    }
}