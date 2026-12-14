package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.map.entrepriseGroup
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoColors
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono
import java.util.Locale

/** Même couleur que l'étiquette de l'entreprise sur la carte (groupe de secteurs). */
fun companyColor(colors: EmploiGoColors, sector: String): Color = when (entrepriseGroup(sector)) {
    0 -> colors.company1
    1 -> colors.company2
    2 -> colors.company3
    else -> colors.company4
}

/** Pastille ronde avec l'initiale de l'entreprise (logo des écrans 12 et 13). */
@Composable
fun CompanyLogo(
    name: String,
    sector: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    fontSize: TextUnit = 22.sp,
    fontFamily: FontFamily = JetBrainsMono,
    fontWeight: FontWeight = FontWeight.ExtraBold,
) {
    val colors = EmploiGoTheme.colors
    val background = companyColor(colors, sector)
    Box(modifier.size(size).background(background, CircleShape), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(Locale.FRANCE),
            // Texte foncé sur une pastille claire (citron), crème sinon.
            color = if (background.luminance() > 0.5f) colors.textInverse else colors.text,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
        )
    }
}

/** Bandeau décoratif « Visuel entreprise » : quatre immeubles stylisés (pas encore de photo). */
@Composable
fun CompanyBanner(modifier: Modifier = Modifier, height: Dp = 110.dp, background: Color = EmploiGoTheme.colors.surface) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().height(height).background(background, shape).border(2.dp, colors.textSecondary, shape),
        contentAlignment = Alignment.BottomEnd,
    ) {
        // Hauteurs et couleurs de la maquette (immeubles 1 à 4), alignés en bas à droite.
        Row(Modifier.padding(end = 5.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            Building(30.dp, 66.dp, colors.company4)
            Building(40.dp, 86.dp, colors.company1)
            Building(30.dp, 56.dp, colors.company4)
            Building(40.dp, 76.dp, colors.company1)
        }
    }
}

@Composable
private fun Building(width: Dp, height: Dp, color: Color) {
    Box(Modifier.width(width).height(height).background(color, RoundedCornerShape(3.dp)))
}

/** Une note sur 5 écrite à la française : 4.5 → « 4,5 ». */
fun formatScore(score: Double): String = String.format(Locale.FRANCE, "%.1f", score)

/**
 * Figma « Note » : étoile et note soudées dans une même pastille, pour que le lien entre les deux
 * soit évident. TalkBack lit « Note de 4,5 sur 5 ».
 */
@Composable
fun RatingPill(score: Double, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val value = formatScore(score)
    val description = stringResource(R.string.establishment_rating_desc, value)
    Row(
        modifier = modifier
            .background(colors.selectionSubtle, RoundedCornerShape(10.dp))
            .padding(start = 6.dp, end = 8.dp, top = 3.dp, bottom = 3.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = colors.primary, modifier = Modifier.size(12.dp))
        Text(value, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** Figma « Tag choix » (état Défaut) : pastille arrondie, par exemple un métier de l'entreprise. */
@Composable
fun ChoiceTag(label: String, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .background(colors.surface, shape)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.6f), shape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(label, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

/**
 * Figma « Bouton favori » : cœur vide (pas dans les favoris) ou plein (déjà dedans), zone tactile 44 dp.
 * [enabled] à false pendant l'envoi à l'API, pour qu'un double toucher ne crée pas de doublon.
 */
@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = EmploiGoTheme.colors
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(44.dp)) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.establishment_favorite_remove else R.string.establishment_favorite_add,
            ),
            tint = if (isFavorite) colors.favorite else colors.text,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Ligne du bloc « Infos pratiques » : icône, valeur en gras, libellé en dessous.
 * Une valeur absente s'affiche « Non renseigné », jamais un espace vide.
 */
@Composable
fun InfoRow(icon: ImageVector, value: String?, label: String, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value ?: stringResource(R.string.establishment_not_specified),
                color = if (value == null) colors.textSecondary else colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(label, color = colors.text, fontFamily = Inter, fontSize = 12.sp)
        }
    }
}

/** Jauge d'un critère de la note EmploiGo : libellé, note en citron, barre remplie sur 5. */
@Composable
fun ScoreGauge(label: String, score: Double, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = colors.text, fontFamily = Inter, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(formatScore(score), color = colors.primary, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        val shape = RoundedCornerShape(3.dp)
        Box(Modifier.fillMaxWidth().height(6.dp).background(colors.textSecondary.copy(alpha = 0.2f), shape)) {
            Box(
                Modifier
                    .fillMaxWidth((score / 5.0).toFloat().coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(colors.primary, shape),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF00394F)
@Composable
private fun EstablishmentWidgetsPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RatingPill(4.5)
            ChoiceTag("Développeur web")
            Row { FavoriteButton(isFavorite = false, onClick = {}); FavoriteButton(isFavorite = true, onClick = {}) }
            InfoRow(Icons.Filled.Star, value = null, label = "Adresse")
            ScoreGauge("Temps de réponse", 4.8)
        }
    }
}
