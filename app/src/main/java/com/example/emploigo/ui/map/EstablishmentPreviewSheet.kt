package com.example.emploigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.ui.components.CompanyBanner
import com.example.emploigo.ui.components.CompanyLogo
import com.example.emploigo.ui.components.FavoriteButton
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.components.RatingPill
import com.example.emploigo.ui.establishment.formatDistance
import com.example.emploigo.ui.establishment.fullAddress
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * Volet « Aperçu entreprise » (écran 12 de Final v2), posé en bas de la carte au toucher d'une
 * entreprise. « Voir l'entreprise → » ouvre la page complète (écran 13).
 *
 * @param distanceMeters distance depuis le jeune, seulement s'il a partagé sa position.
 */
@Composable
fun EstablishmentPreviewSheet(
    preview: EstablishmentPreview,
    distanceMeters: Int?,
    onIntent: (MapIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EmploiGoTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .background(colors.surface, SheetShape)
            .border(2.dp, colors.textSecondary, SheetShape)
            .navigationBarsPadding(),
    ) {
        // Poignée (chevron vers le haut) puis croix de fermeture, comme la maquette.
        Icon(
            Icons.Filled.KeyboardArrowUp,
            contentDescription = null,
            tint = colors.text,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(32.dp),
        )
        IconButton(
            onClick = { onIntent(MapIntent.PreviewClosed) },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 12.dp).size(44.dp),
        ) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.preview_close), tint = colors.text)
        }

        val detail = preview.detail
        Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 48.dp, bottom = 20.dp)) {
            when {
                detail != null -> PreviewContent(detail, preview.favoritePending, distanceMeters, onIntent)
                preview.failure != null -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.preview_error), color = colors.text, fontFamily = Inter, fontSize = 14.sp)
                    TextButton(onClick = { onIntent(MapIntent.PreviewRetry) }) {
                        Text(stringResource(R.string.map_retry), color = colors.primary, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            }
        }
    }
}

@Composable
private fun PreviewContent(
    detail: EstablishmentDetail,
    favoritePending: Boolean,
    distanceMeters: Int?,
    onIntent: (MapIntent) -> Unit,
) {
    val colors = EmploiGoTheme.colors
    // Bandeau de 96 dp sur fond nuit ; le logo le chevauche de 28 dp, comme la maquette.
    CompanyBanner(height = 96.dp, background = colors.bg)
    Row(
        Modifier.fillMaxWidth().offset(y = (-28).dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompanyLogo(detail.name, detail.sector)
        Row(Modifier.weight(1f).padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                detail.name,
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() },
            )
            detail.rating?.let { RatingPill(it.score, Modifier.padding(start = 10.dp)) }
            FavoriteButton(
                isFavorite = detail.isFavorite,
                enabled = !favoritePending,
                onClick = { onIntent(MapIntent.PreviewFavoriteToggled) },
            )
        }
    }
    Column(Modifier.offset(y = (-20).dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // « Informatique · 12 rue des Godrans, Dijon »
        Text(
            listOfNotNull(sectorLabel(detail.sector), fullAddress(detail)).joinToString(" · "),
            color = colors.text,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        (detail.description ?: detail.activity)?.let {
            Text(it, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        // Effectif et distance : chacun n'apparaît que s'il est connu.
        if (detail.headcount != null || distanceMeters != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                detail.headcount?.let { Fact(Icons.Outlined.Apartment, it) }
                distanceMeters?.let { Fact(Icons.Outlined.Place, stringResource(R.string.preview_distance, formatDistance(it))) }
            }
        }
        PrimaryButton(
            text = stringResource(R.string.preview_open),
            onClick = { onIntent(MapIntent.PreviewOpenClicked) },
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String) {
    val colors = EmploiGoTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(16.dp))
        Text(text, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Preview(widthDp = 393)
@Composable
private fun EstablishmentPreviewSheetPreview() {
    val detail = EstablishmentDetail(
        siret = "1", name = "TechNova", sector = "IT_DIGITAL", activity = null, address = "12 rue des Godrans",
        commune = "Dijon", longitude = null, latitude = null,
        description = "Entreprise spécialisée dans le développement de solutions numériques.", imageUrl = null,
        contactUrl = null, jobs = emptyList(), headcount = "100 à 199 salariés", nearestStop = null, rating = null,
        isFavorite = false,
    )
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Box(Modifier.width(393.dp)) {
            EstablishmentPreviewSheet(EstablishmentPreview("1", detail), distanceMeters = 500, onIntent = {})
        }
    }
}
