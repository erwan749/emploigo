package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.EmploiGoTheme

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Feuille du bas des maquettes (22 Paramètres, 21 bis Supprimer ton compte) : coins hauts de 28,
 * contour `textSecondary` de 2, fond `surface`. [handle] : « Poignée volet » dépliée (chevron).
 *
 * Le contour est dessiné sur notre propre fond : posé sur la feuille Material, il s'étendait à
 * toute sa zone (cadre jusqu'en haut de l'écran).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmploiGoSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    handle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = EmploiGoTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = SheetShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        scrimColor = colors.scrim,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                // La surface ML sombre est translucide : on la rend opaque sur le fond de l'app.
                .background(colors.surface.compositeOver(colors.bg), SheetShape)
                .border(2.dp, colors.textSecondary, SheetShape),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (handle) {
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.padding(top = 10.dp).size(width = 40.dp, height = 28.dp),
                )
            }
            content()
        }
    }
}
