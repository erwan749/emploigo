package com.example.emploigo.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.Path
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.example.emploigo.ui.theme.EmploiGoColors
import org.maplibre.compose.expressions.ast.Expression
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.ImageValue

/** Taille du marqueur « vous êtes ici » : bien plus grand qu'un point d'entreprise (14 dp). */
private const val MARKER = 40f

/** Cercle centré dans le marqueur. */
private fun PathBuilder.circle(r: Float) {
    val c = MARKER / 2
    moveTo(c, c - r)
    arcTo(r, r, 0f, true, true, c, c + r)
    arcTo(r, r, 0f, true, true, c, c - r)
    close()
}

/**
 * Marqueur de position en forme de cible : un anneau autour d'un disque à bord blanc.
 * Les entreprises sont des disques pleins : la cible ne se confond pas avec elles.
 * L'anneau prend la couleur du texte en thème clair (contraste sur le fond de carte clair)
 * et la couleur de position en sombre.
 */
@Composable
fun userLocationImage(palette: EmploiGoColors): Expression<ImageValue?> {
    val ring = if (palette.isDark) palette.location else palette.text
    return image(
        rememberVectorPainter(
            defaultWidth = MARKER.dp,
            defaultHeight = MARKER.dp,
            viewportWidth = MARKER,
            viewportHeight = MARKER,
            autoMirror = false,
        ) { _, _ ->
            Path(
                pathData = PathData { circle(17f) },
                fill = SolidColor(ring.copy(alpha = 0.18f)),
                stroke = SolidColor(ring),
                strokeLineWidth = 2.5f,
            )
            Path(
                pathData = PathData { circle(8f) },
                fill = SolidColor(palette.location),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 3f,
            )
        },
    )
}
