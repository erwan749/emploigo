package com.example.emploigo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryPeriod
import com.example.emploigo.domain.search.CompanyResult
import com.example.emploigo.ui.components.CompanyLogo
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.history.HistoryIntent
import com.example.emploigo.ui.history.HistoryRoute
import com.example.emploigo.ui.history.HistoryRow
import com.example.emploigo.ui.history.HistoryUiState
import com.example.emploigo.ui.history.HistoryViewModel
import com.example.emploigo.ui.logbook.LogbookHeader
import com.example.emploigo.ui.map.sectorLabel
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import java.time.Instant

/** Nombre d'entreprises de la rubrique « Recherches récentes » (écran 23). */
private const val RECENT_COUNT = 5

/**
 * Écran 23 branché : l'historique (recherches récentes, retrait, effacement) vient de
 * [historyViewModel], la barre de recherche de [searchViewModel].
 */
@Composable
fun SearchRoute(
    historyViewModel: HistoryViewModel,
    searchViewModel: SearchViewModel,
    appTheme: AppTheme,
    onBack: () -> Unit,
    onOpenEstablishment: (String) -> Unit,
    onOpenFullHistory: () -> Unit,
) {
    val search by searchViewModel.state.collectAsState()
    LaunchedEffect(searchViewModel) {
        searchViewModel.effects.collect { effect ->
            when (effect) {
                is SearchEffect.OpenEstablishment -> onOpenEstablishment(effect.siret)
            }
        }
    }
    HistoryRoute(
        viewModel = historyViewModel,
        appTheme = appTheme,
        onBack = onBack,
        onOpenEstablishment = onOpenEstablishment,
        onOpenFullHistory = onOpenFullHistory,
        content = { history, onHistoryIntent -> SearchScreen(history, search, appTheme, onHistoryIntent, searchViewModel::onIntent) },
    )
}

/**
 * Écran 23 « Recherche » (Final v2), onglet Recherche de la barre du bas. Barre vide : les dernières
 * entreprises consultées et « Voir tout l'historique » (écran 24). Dès qu'on tape : les entreprises
 * dont le nom ou l'activité correspond. Les « Suggestions personnalisées » de la maquette ne sont
 * pas encore faites (hors US 77).
 */
@Composable
fun SearchScreen(
    history: HistoryUiState,
    search: SearchUiState,
    appTheme: AppTheme,
    onHistoryIntent: (HistoryIntent) -> Unit,
    onSearchIntent: (SearchIntent) -> Unit,
) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        LogbookHeader(title = stringResource(R.string.search_title), subtitle = null, onBack = { onHistoryIntent(HistoryIntent.BackClicked) })
        Column(Modifier.padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(18.dp))
            SearchField(search.query, onSearchIntent)
            Spacer(Modifier.height(28.dp))
        }
        if (search.searching) {
            SearchResults(search, appTheme, onSearchIntent)
        } else {
            RecentCompanies(history, appTheme, onHistoryIntent)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Barre crème « Entreprise, métier, secteur… » : la toucher ouvre le clavier. */
@Composable
private fun SearchField(query: String, onIntent: (SearchIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(14.dp)
    val placeholder = stringResource(R.string.search_placeholder)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(colors.surfaceInverse, shape)
            .padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textInverse, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(placeholder, color = colors.textInverseSecondary, fontFamily = Inter, fontSize = 15.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = { onIntent(SearchIntent.QueryChanged(it)) },
                singleLine = true,
                textStyle = TextStyle(color = colors.textInverse, fontFamily = Inter, fontSize = 15.sp),
                cursorBrush = SolidColor(colors.textInverse),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onIntent(SearchIntent.Submit)
                    keyboard?.hide()
                }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onIntent(SearchIntent.QueryCleared) }) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.search_clear),
                    tint = colors.textInverse,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Spacer(Modifier.size(14.dp))
        }
    }
}

/** Les entreprises trouvées pour le texte saisi. */
@Composable
private fun SearchResults(search: SearchUiState, appTheme: AppTheme, onIntent: (SearchIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    val results = search.results
    when {
        search.failure != null -> {
            val offline = search.failure == FailureReason.OFFLINE
            ErrorBanner(
                title = stringResource(R.string.search_error_title),
                message = stringResource(if (offline) R.string.establishment_error_offline else R.string.search_error),
                appTheme = appTheme,
                icon = if (offline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                actionLabel = stringResource(R.string.map_retry),
                onAction = { onIntent(SearchIntent.Retry) },
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        search.noResult -> Text(
            stringResource(R.string.search_no_result, search.query.trim()),
            color = colors.textSecondary,
            fontFamily = Inter,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        results == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.accent)
        }
        else -> {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle(stringResource(R.string.search_results), Modifier.weight(1f))
                if (search.loading) CircularProgressIndicator(Modifier.size(18.dp), color = colors.accent, strokeWidth = 2.dp)
            }
            results.forEach { company ->
                ResultRow(company, onClick = { onIntent(SearchIntent.ResultClicked(company.siret)) })
            }
            val more = search.total - results.size
            if (more > 0) {
                Text(
                    pluralStringResource(R.plurals.search_results_more, more, more),
                    color = colors.textSecondary,
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** Une entreprise trouvée : même ligne que les recherches récentes, sans la croix. */
@Composable
private fun ResultRow(company: CompanyResult, onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompanyLogo(company.name, company.sector, size = 44.dp, fontSize = 17.sp, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                company.name,
                color = colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sector = stringResource(R.string.history_item_subtitle, sectorLabel(company.sector))
            Text(
                listOfNotNull(sector, company.commune).joinToString(" · "),
                color = colors.textSecondary,
                fontFamily = Inter,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Barre vide : « Recherches récentes » (les 5 dernières entreprises consultées) et « Voir tout ». */
@Composable
private fun RecentCompanies(state: HistoryUiState, appTheme: AppTheme, onIntent: (HistoryIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    SectionTitle(stringResource(R.string.search_recent), Modifier.padding(horizontal = 24.dp).padding(bottom = 4.dp))
    when {
        state.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.accent)
        }
        state.failure != null -> {
            val offline = state.failure == FailureReason.OFFLINE
            ErrorBanner(
                title = stringResource(R.string.history_error_title),
                message = stringResource(if (offline) R.string.establishment_error_offline else R.string.history_error),
                appTheme = appTheme,
                icon = if (offline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
                actionLabel = stringResource(R.string.map_retry),
                onAction = { onIntent(HistoryIntent.Retry) },
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        state.isEmpty -> Text(
            stringResource(R.string.search_recent_empty),
            color = colors.textSecondary,
            fontFamily = Inter,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        else -> {
            state.entries.take(RECENT_COUNT).forEach { entry ->
                HistoryRow(
                    entry = entry,
                    onClick = { onIntent(HistoryIntent.ItemClicked(entry.siret)) },
                    onRemove = { onIntent(HistoryIntent.RemoveClicked(entry.siret)) },
                )
            }
            Spacer(Modifier.height(16.dp))
            SeeAllButton(onClick = { onIntent(HistoryIntent.SeeAllClicked) })
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = EmploiGoTheme.colors.text,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        modifier = modifier.semantics { heading() },
    )
}

/** Bouton bordé « Voir tout l'historique », avec l'horloge (écran 23). */
@Composable
private fun SeeAllButton(onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.5.dp, colors.info, shape)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(
            stringResource(R.string.search_see_all),
            color = colors.text,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun SearchScreenPreview() {
    val now = Instant.parse("2026-12-15T12:00:00Z")
    val entries = listOf(
        HistoryEntry("1", "TechNova", "IT_DIGITAL", "Dijon", now, 1),
        HistoryEntry("2", "LogiPlus", "TRANSPORT_LOGISTICS", "Dijon", now, 2),
    )
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        SearchScreen(
            HistoryUiState(loading = false, sections = listOf(HistoryPeriod.TODAY to entries)),
            SearchUiState(),
            AppTheme.V2_SOMBRE,
            {},
            {},
        )
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun SearchResultsPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        SearchScreen(
            HistoryUiState(loading = false),
            SearchUiState(
                query = "boulan",
                results = listOf(CompanyResult("1", "Boulangerie de la Gare", "FOOD", "Dijon")),
                total = 1,
            ),
            AppTheme.V2_SOMBRE,
            {},
            {},
        )
    }
}
