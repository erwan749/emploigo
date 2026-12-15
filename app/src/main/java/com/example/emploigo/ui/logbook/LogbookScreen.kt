package com.example.emploigo.ui.logbook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.ui.components.CompanyLogo
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

private val CardShape = RoundedCornerShape(20.dp)

/** Nombre de logos superposés dans l'aperçu des favoris. */
private const val PREVIEW_LOGOS = 3

/** Écran 15 branché sur son ViewModel. */
@Composable
fun LogbookRoute(viewModel: LogbookViewModel, onBack: () -> Unit, onOpenFavorites: () -> Unit, onOpenHistory: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LogbookEffect.GoBack -> onBack()
                LogbookEffect.OpenFavorites -> onOpenFavorites()
                LogbookEffect.OpenHistory -> onOpenHistory()
            }
        }
    }
    LogbookScreen(state, viewModel::onIntent)
}

/**
 * Écran 15 « Carnet de bord » de Final v2, ouvert par l'onglet de la barre du bas.
 * La carte « Mes démarches » n'est pas encore là : elle viendra avec l'écran 16.
 */
@Composable
fun LogbookScreen(state: LogbookUiState, onIntent: (LogbookIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        LogbookHeader(
            title = stringResource(R.string.logbook_title),
            subtitle = stringResource(R.string.logbook_subtitle),
            onBack = { onIntent(LogbookIntent.BackClicked) },
        )
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FavoritesCard(state, onIntent)
            HistoryCard(onClick = { onIntent(LogbookIntent.HistoryClicked) })
        }
    }
}

/** Carte « Mes favoris » : nombre, logos des premiers favoris et leurs noms. */
@Composable
private fun FavoritesCard(state: LogbookUiState, onIntent: (LogbookIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface, CardShape)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.16f), CardShape)
            .clickable(role = Role.Button) { onIntent(LogbookIntent.FavoritesClicked) }
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(colors.favorite.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = colors.favorite, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.favorites_title), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                val subtitle = when {
                    state.failure != null -> stringResource(R.string.favorites_error)
                    state.loading -> stringResource(R.string.logbook_loading)
                    else -> favoritesCount(state.favorites.size)
                }
                Text(subtitle, color = colors.text, fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.text, modifier = Modifier.size(22.dp))
        }
        if (state.failure != null) {
            TextButton(onClick = { onIntent(LogbookIntent.Retry) }) {
                Text(stringResource(R.string.map_retry), color = colors.accent, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
            }
        } else if (state.favorites.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                // Logos qui se chevauchent de 8 dp, avec un liseré de la couleur de la carte.
                Row {
                    state.favorites.take(PREVIEW_LOGOS).forEachIndexed { index, item ->
                        CompanyLogo(
                            item.name,
                            item.sector,
                            size = 32.dp,
                            fontSize = 13.sp,
                            fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.offset(x = (-8 * index).dp).border(2.dp, colors.surface, CircleShape),
                        )
                    }
                }
                Text(
                    favoritesNames(state.favorites.map { it.name }),
                    color = colors.text,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).offset(x = (-8 * (minOf(state.favorites.size, PREVIEW_LOGOS) - 1)).dp),
                )
            }
        }
    }
}

/**
 * Carte « Historique » (US 77) : pas de maquette dans Final v2 pour cette entrée ; même style que
 * « Mes favoris », elle ouvre l'écran Historique (mise en page de l'écran 24).
 */
@Composable
private fun HistoryCard(onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface, CardShape)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.16f), CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).background(colors.info.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = colors.info, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.history_title), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(stringResource(R.string.history_subtitle), color = colors.text, fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.text, modifier = Modifier.size(22.dp))
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun LogbookScreenPreview() {
    val items = listOf(
        EstablishmentSummary("1", "TechNova", "IT_DIGITAL", "Dijon", null, null),
        EstablishmentSummary("2", "EmploiDirect", "BUSINESS_SERVICES", "Dijon", null, null),
        EstablishmentSummary("3", "Atelier Morvan", "CONSTRUCTION", "Dijon", null, null),
    )
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        LogbookScreen(LogbookUiState(loading = false, favorites = items)) {}
    }
}
