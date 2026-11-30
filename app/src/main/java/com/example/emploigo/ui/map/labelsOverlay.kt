package com.example.emploigo.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.AppTheme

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
 */
@Composable
fun LabelsOverlay(
    labels: List<MapLabel>,
    appTheme: AppTheme,
    project: (MapLabel) -> DpOffset?,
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

    Box(modifier.fillMaxSize()) {
        for (item in kept) {
            CompanyLabel(
                label = item.label,
                appTheme = appTheme,
                avatarColor = groupColor(appTheme, item.label.sector),
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(0, 0) {
                        // centré en x sur le point, bas de la carte à 11 dp au-dessus du point
                        placeable.place(
                            item.x.roundToPx() - placeable.width / 2,
                            item.y.roundToPx() + (LABEL_H / 2).roundToPx() - placeable.height,
                        )
                    }
                },
            )
        }
    }
}

private fun groupColor(theme: AppTheme, sector: String): Color = when (entrepriseGroup(sector)) {
    0 -> theme.palette.company1
    1 -> theme.palette.company2
    2 -> theme.palette.company3
    else -> theme.palette.company4
}