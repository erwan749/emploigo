package com.example.emploigo.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoColors
import com.example.emploigo.ui.theme.EmploiGoTheme

// Taille approximative d'une étiquette, juste pour détecter les chevauchements.
private val LABEL_W = 170.dp
private val LABEL_H = 40.dp
// Rayon du point (7) + espace (4) : la carte se pose au-dessus du point.
private val LABEL_GAP = 11.dp

private class Placed(val label: MapLabel, val x: Dp, val y: Dp)

/**
 * Pose les étiquettes au-dessus de leur point.
 *
 * @param project convertit une position GPS en position écran (null si la carte n'est pas prête).
 * @param onClick toucher une étiquette (ouvre la page entreprise).
 */
@Composable
fun LabelsOverlay(
    labels: List<MapLabel>,
    appTheme: AppTheme,
    project: (MapLabel) -> DpOffset?,
    onClick: (MapLabel) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Placement glouton : on garde une étiquette seulement si elle ne touche pas une déjà gardée.
    val kept = ArrayList<Placed>()
    for (label in labels) {
        val p = project(label) ?: continue
        val x = p.x
        val y = p.y - LABEL_GAP - LABEL_H / 2   // centre du rectangle
        val overlaps = kept.any {
            kotlin.math.abs((it.x - x).value) < LABEL_W.value &&
                    kotlin.math.abs((it.y - y).value) < LABEL_H.value
        }
        if (!overlaps) kept += Placed(label, x, y)
    }

    // Chaque étiquette est un vrai enfant, posé à sa place : sa zone de toucher est bien la sienne.
    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            for (item in kept) {
                CompanyLabel(
                    label = item.label,
                    appTheme = appTheme,
                    avatarColor = groupColor(EmploiGoTheme.colors, item.label.sector),
                    modifier = Modifier.clickable(role = Role.Button) { onClick(item.label) },
                )
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { i, placeable ->
                val item = kept[i]
                // centré en x sur le point, bas de la carte à 11 dp au-dessus du point
                placeable.place(
                    item.x.roundToPx() - placeable.width / 2,
                    item.y.roundToPx() + (LABEL_H / 2).roundToPx() - placeable.height,
                )
            }
        }
    }
}

private fun groupColor(colors: EmploiGoColors, sector: String): Color = when (entrepriseGroup(sector)) {
    0 -> colors.company1
    1 -> colors.company2
    2 -> colors.company3
    else -> colors.company4
}