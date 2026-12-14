package com.example.emploigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import org.maplibre.spatialk.geojson.Position

/** Couleurs de la carte d'étiquette, relevées dans la maquette (une série par thème). */
private data class LabelColors(val card: Color, val name: Color, val info: Color)

private fun labelColors(theme: AppTheme): LabelColors = when (theme) {
    AppTheme.V2_SOMBRE, AppTheme.V2_CLAIR ->
        LabelColors(Color(0xFFFAFBF3), Color(0xFF00394F), Color(0xFF00688F))
    AppTheme.ML_SOMBRE ->
        LabelColors(Color(0xFFFFFFFF), Color(0xFF390E23), Color(0xFF390E23))
    AppTheme.ML_CLAIR ->
        LabelColors(Color(0xFFF6F3F4), Color(0xFF371023), Color(0xFF735A66))
}

/**
 * Carte d'étiquette d'une entreprise : pastille avec son initiale, nom et secteur.
 * Ne dessine pas le point : c'est la carte qui s'en charge.
 *
 * @param avatarColor couleur du groupe de l'entreprise (company1 à company4).
 */
@Composable
fun CompanyLabel(
    label: MapLabel,
    appTheme: AppTheme,
    avatarColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = labelColors(appTheme)
    val shape = RoundedCornerShape(14.dp)
    // Initiale lisible sur toutes les couleurs : foncée sur un fond clair, claire sinon.
    val initialColor = if (avatarColor.luminance() > 0.4f) colors.name else colors.card

    Row(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.3f),
                spotColor = Color.Black.copy(alpha = 0.3f),
            )
            .background(colors.card, shape)
            .padding(PaddingValues(start = 6.dp, top = 6.dp, end = 12.dp, bottom = 6.dp)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(avatarColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.name.firstOrNull()?.uppercase() ?: "?",
                color = initialColor,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }
        Column(modifier = Modifier.widthIn(max = 130.dp)) {
            Text(
                text = label.name,
                color = colors.name,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sectorLabel(label.sector),
                color = colors.info,
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val previewLabel = MapLabel(
    siret = "00000000000000",
    name = "TechNova",
    sector = "IT_DIGITAL",
    position = Position(longitude = 5.04, latitude = 47.32),
)

@Preview
@Composable
private fun CompanyLabelV2Preview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        CompanyLabel(previewLabel, AppTheme.V2_SOMBRE, avatarColor = Color(0xFFB356C0), modifier = Modifier.padding(16.dp))
    }
}

@Preview
@Composable
private fun CompanyLabelMlPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        CompanyLabel(previewLabel, AppTheme.ML_CLAIR, avatarColor = Color(0xFF92BD20), modifier = Modifier.padding(16.dp))
    }
}