package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.establishment.formatDistance
import com.example.emploigo.ui.map.sectorLabel
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

private val RowShape = RoundedCornerShape(16.dp)

/**
 * « Ligne entreprise » de la maquette : logo, nom et note soudés, secteur et distance, cœur favori.
 * Utilisée par la liste de la carte (écran 11) et par Mes favoris (écran 17).
 *
 * @param rating note sur 5, ou null : la pastille n'apparaît que si la note existe.
 * @param distanceMeters distance depuis le jeune, ou null s'il n'a pas partagé sa position.
 */
@Composable
fun EstablishmentRow(
    name: String,
    sector: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
    rating: Double? = null,
    distanceMeters: Int? = null,
) {
    val colors = EmploiGoTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.surface, RowShape)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.16f), RowShape)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompanyLogo(name, sector, size = 52.dp, fontSize = 20.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    color = colors.text,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                rating?.let { RatingPill(it) }
            }
            // « Informatique · à 500 m » ; sans position partagée, le secteur seul.
            val distance = distanceMeters?.let { stringResource(R.string.row_distance, formatDistance(it)) }
            Text(
                listOfNotNull(sectorLabel(sector), distance).joinToString(" · "),
                color = colors.text,
                fontFamily = Inter,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FavoriteButton(isFavorite = isFavorite, onClick = onFavoriteClick)
    }
}

@Preview(widthDp = 393)
@Composable
private fun EstablishmentRowPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Column(Modifier.background(EmploiGoTheme.colors.bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EstablishmentRow("TechNova", "IT_DIGITAL", isFavorite = true, onClick = {}, onFavoriteClick = {}, rating = 4.5, distanceMeters = 500)
            EstablishmentRow("AutoPro", "AUTOMOTIVE", isFavorite = false, onClick = {}, onFavoriteClick = {}, distanceMeters = 1100)
            EstablishmentRow("Boulangerie du centre-ville de Dijon", "FOOD", isFavorite = false, onClick = {}, onFavoriteClick = {})
        }
    }
}
