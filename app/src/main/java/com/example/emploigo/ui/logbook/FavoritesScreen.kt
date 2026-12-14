package com.example.emploigo.ui.logbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.components.EstablishmentRow
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/** Écran 17 branché sur son ViewModel : collecte l'état et exécute les effets. */
@Composable
fun FavoritesRoute(
    viewModel: FavoritesViewModel,
    appTheme: AppTheme,
    onBack: () -> Unit,
    onOpenEstablishment: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                FavoritesEffect.GoBack -> onBack()
                is FavoritesEffect.OpenEstablishment -> onOpenEstablishment(effect.siret)
                is FavoritesEffect.ShowMessage -> snackbar.showSnackbar(context.getString(effect.text))
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        FavoritesScreen(state, appTheme, viewModel::onIntent)
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Écran 17 « Mes favoris » de Final v2 ; sans état, pour les aperçus. */
@Composable
fun FavoritesScreen(state: FavoritesUiState, appTheme: AppTheme, onIntent: (FavoritesIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        val loaded = !state.loading && state.failure == null
        LogbookHeader(
            title = stringResource(R.string.favorites_title),
            subtitle = if (loaded) favoritesCount(state.count) else null,
            onBack = { onIntent(FavoritesIntent.BackClicked) },
        )
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
            state.failure != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                ErrorBanner(
                    title = stringResource(R.string.favorites_error_title),
                    message = stringResource(if (state.failure == LoadFailure.OFFLINE) R.string.establishment_error_offline else R.string.favorites_error),
                    appTheme = appTheme,
                    icon = if (state.failure == LoadFailure.OFFLINE) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                    actionLabel = stringResource(R.string.map_retry),
                    onAction = { onIntent(FavoritesIntent.Retry) },
                )
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            ) {
                items(state.items, key = { it.siret }) { item ->
                    EstablishmentRow(
                        name = item.name,
                        sector = item.sector,
                        isFavorite = item.siret in state.favorites,
                        distanceMeters = state.distances[item.siret],
                        onClick = { onIntent(FavoritesIntent.ItemClicked(item.siret)) },
                        onFavoriteClick = { onIntent(FavoritesIntent.FavoriteToggled(item.siret)) },
                    )
                }
                item(key = "tip") { Tip(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) }
            }
        }
    }
}

/** Encadré « Astuce » en pointillés, sous la liste (et seul quand elle est vide). */
@Composable
private fun Tip(modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val dash = colors.textSecondary.copy(alpha = 0.3f)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Favorite, contentDescription = null, tint = colors.favorite, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.favorites_tip), color = colors.textSecondary, fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun FavoritesScreenPreview() {
    val items = listOf(
        EstablishmentSummary("1", "TechNova", "IT_DIGITAL", "Dijon", 5.04, 47.32),
        EstablishmentSummary("2", "EmploiDirect", "BUSINESS_SERVICES", "Dijon", 5.05, 47.33),
        EstablishmentSummary("3", "Atelier Morvan", "CONSTRUCTION", "Dijon", 5.06, 47.31),
    )
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        FavoritesScreen(
            FavoritesUiState(loading = false, items = items, favorites = setOf("1", "2", "3"), distances = mapOf("1" to 500, "2" to 1300)),
            AppTheme.V2_SOMBRE,
        ) {}
    }
}
