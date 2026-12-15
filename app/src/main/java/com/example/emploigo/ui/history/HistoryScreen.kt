package com.example.emploigo.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryPeriod
import com.example.emploigo.ui.components.CompanyLogo
import com.example.emploigo.ui.components.EmploiGoSheet
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.components.SecondaryButton
import com.example.emploigo.ui.logbook.LogbookHeader
import com.example.emploigo.ui.map.sectorLabel
import com.example.emploigo.ui.security.textSize
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono
import java.time.Instant

/** Écran Historique branché sur son ViewModel : collecte l'état et exécute les effets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    appTheme: AppTheme,
    onBack: () -> Unit,
    onOpenEstablishment: (String) -> Unit,
    onOpenFullHistory: () -> Unit = {},
    onOpenMapSearch: () -> Unit = {},
    /** Écran 24 (tout l'historique) par défaut ; l'écran 23 Recherche passe le sien. */
    content: @Composable (HistoryUiState, (HistoryIntent) -> Unit) -> Unit = { state, onIntent -> HistoryScreen(state, appTheme, onIntent) },
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    // À chaque arrivée sur l'écran (et au retour d'une page entreprise, remontée en tête).
    LaunchedEffect(Unit) { viewModel.onIntent(HistoryIntent.Refresh) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HistoryEffect.GoBack -> onBack()
                is HistoryEffect.OpenEstablishment -> onOpenEstablishment(effect.siret)
                is HistoryEffect.ShowMessage -> snackbar.showSnackbar(context.getString(effect.text))
                HistoryEffect.OpenFullHistory -> onOpenFullHistory()
                HistoryEffect.OpenMapSearch -> onOpenMapSearch()
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        content(state, viewModel::onIntent)
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (state.confirmClear) {
        EmploiGoSheet(onDismissRequest = { viewModel.onIntent(HistoryIntent.ClearDismissed) }) {
            ClearHistoryContent(state.clearing, viewModel::onIntent)
        }
    }
}

/**
 * Écran « Historique » : la mise en page de l'écran 24 de Final v2 (rubriques, logo, nom, « Entreprise ·
 * secteur », croix pour retirer, « Effacer tout l'historique »), avec les seules entreprises consultées.
 */
@Composable
fun HistoryScreen(state: HistoryUiState, appTheme: AppTheme, onIntent: (HistoryIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        LogbookHeader(
            title = stringResource(R.string.history_title),
            subtitle = stringResource(R.string.history_subtitle),
            onBack = { onIntent(HistoryIntent.BackClicked) },
        )
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            state.failure != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                val offline = state.failure == FailureReason.OFFLINE
                ErrorBanner(
                    title = stringResource(R.string.history_error_title),
                    message = stringResource(if (offline) R.string.establishment_error_offline else R.string.history_error),
                    appTheme = appTheme,
                    icon = if (offline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                    actionLabel = stringResource(R.string.map_retry),
                    onAction = { onIntent(HistoryIntent.Retry) },
                )
            }
            state.isEmpty -> EmptyHistory()
            else -> HistoryList(state, onIntent)
        }
    }
}

@Composable
private fun HistoryList(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit) {
    val listState = rememberLazyListState()
    // Près du bas de la liste : page suivante.
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.hasMore) {
        if (nearEnd && state.hasMore) onIntent(HistoryIntent.LoadMore)
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
    ) {
        state.sections.forEach { (period, entries) ->
            item(key = "section-$period") { SectionTitle(period) }
            items(entries, key = { it.siret }) { entry ->
                HistoryRow(
                    entry = entry,
                    onClick = { onIntent(HistoryIntent.ItemClicked(entry.siret)) },
                    onRemove = { onIntent(HistoryIntent.RemoveClicked(entry.siret)) },
                )
            }
        }
        if (state.loadingMore) {
            item(key = "more") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = EmploiGoTheme.colors.accent, strokeWidth = 2.dp)
                }
            }
        }
        item(key = "clear") { ClearAllButton { onIntent(HistoryIntent.ClearClicked) } }
    }
}

/** « AUJOURD'HUI », « CETTE SEMAINE », « PLUS ANCIEN ». */
@Composable
internal fun SectionTitle(period: HistoryPeriod) {
    Text(
        stringResource(period.titleId()).uppercase(),
        color = EmploiGoTheme.colors.textSecondary,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
internal fun HistoryRow(entry: HistoryEntry, onClick: () -> Unit, onRemove: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompanyLogo(entry.name, entry.sector, size = 44.dp, fontSize = 17.sp, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.name,
                color = colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.history_item_subtitle, sectorLabel(entry.sector)),
                color = colors.textSecondary,
                fontFamily = Inter,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = stringResource(R.string.history_remove, entry.name),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ClearAllButton(onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
        TextButton(onClick = onClick) {
            Icon(Icons.Outlined.Delete, contentDescription = null, tint = colors.favorite, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.history_clear),
                color = colors.favorite,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

/** Rien consulté : un message clair plutôt qu'une page vide (US 77). */
@Composable
internal fun EmptyHistory() {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).background(colors.info.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = colors.info, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.history_empty_title),
            color = colors.text,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.history_empty),
            color = colors.textSecondary,
            fontFamily = Inter,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(80.dp))
    }
}

/** Feuille de confirmation « Effacer tout l'historique ? », dans le style de la feuille 21 bis. */
@Composable
internal fun ClearHistoryContent(clearing: Boolean, onIntent: (HistoryIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dimensionResource(R.dimen.sheet_padding))
            .padding(top = 28.dp, bottom = dimensionResource(R.dimen.sheet_bottom_gap)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Text(
            stringResource(R.string.history_clear_title),
            color = colors.text,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = textSize(R.dimen.text_sheet_title),
        )
        Text(
            stringResource(R.string.history_clear_message),
            color = colors.text,
            fontFamily = Inter,
            fontSize = textSize(R.dimen.text_body),
            lineHeight = textSize(R.dimen.text_body_line),
        )
        Button(
            onClick = { onIntent(HistoryIntent.ClearConfirmed) },
            enabled = !clearing,
            shape = RoundedCornerShape(dimensionResource(R.dimen.row_corner)),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.danger,
                contentColor = colors.onDanger,
                disabledContainerColor = colors.danger.copy(alpha = 0.4f),
                disabledContentColor = colors.onDanger.copy(alpha = 0.6f),
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = dimensionResource(R.dimen.button_height)),
        ) {
            if (clearing) {
                CircularProgressIndicator(Modifier.size(dimensionResource(R.dimen.row_icon_size)), color = colors.onDanger)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap))) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Text(stringResource(R.string.history_clear_confirm), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = textSize(R.dimen.text_body))
                }
            }
        }
        SecondaryButton(text = stringResource(R.string.delete_cancel), onClick = { onIntent(HistoryIntent.ClearDismissed) }, enabled = !clearing)
    }
}

private fun HistoryPeriod.titleId() = when (this) {
    HistoryPeriod.TODAY -> R.string.history_today
    HistoryPeriod.THIS_WEEK -> R.string.history_this_week
    HistoryPeriod.OLDER -> R.string.history_older
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun HistoryScreenPreview() {
    val now = Instant.parse("2026-12-15T12:00:00Z")
    val entries = listOf(
        HistoryEntry("1", "TechNova", "IT_DIGITAL", "Dijon", now, 1) to HistoryPeriod.TODAY,
        HistoryEntry("2", "LogiPlus", "TRANSPORT_LOGISTICS", "Dijon", now.minusSeconds(3 * 86_400), 2) to HistoryPeriod.THIS_WEEK,
        HistoryEntry("3", "AutoPro", "AUTOMOTIVE", "Chenôve", now.minusSeconds(20 * 86_400), 1) to HistoryPeriod.OLDER,
    )
    val sections = entries.groupBy({ it.second }, { it.first }).toList()
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        HistoryScreen(HistoryUiState(loading = false, sections = sections), AppTheme.V2_SOMBRE) {}
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun HistoryEmptyPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) {
        HistoryScreen(HistoryUiState(loading = false), AppTheme.V2_CLAIR) {}
    }
}
