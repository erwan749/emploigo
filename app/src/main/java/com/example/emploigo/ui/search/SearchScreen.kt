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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryPeriod
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.history.HistoryIntent
import com.example.emploigo.ui.history.HistoryRow
import com.example.emploigo.ui.history.HistoryUiState
import com.example.emploigo.ui.logbook.LogbookHeader
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import java.time.Instant

/** Nombre d'entreprises de la rubrique « Recherches récentes » (écran 23). */
private const val RECENT_COUNT = 5

/**
 * Écran 23 « Recherche » (Final v2), onglet Recherche de la barre du bas : la barre de recherche, les
 * dernières entreprises consultées et « Voir tout l'historique » (écran 24). Les « Suggestions
 * personnalisées » de la maquette ne sont pas encore faites (hors US 77).
 */
@Composable
fun SearchScreen(state: HistoryUiState, appTheme: AppTheme, onIntent: (HistoryIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        LogbookHeader(title = stringResource(R.string.search_title), subtitle = null, onBack = { onIntent(HistoryIntent.BackClicked) })
        Column(Modifier.padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(18.dp))
            SearchField(onClick = { onIntent(HistoryIntent.SearchFieldClicked) })
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.search_recent),
                color = colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(4.dp))
        }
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
        Spacer(Modifier.height(24.dp))
    }
}

/** Barre crème « Entreprise, métier, secteur… » : elle ouvre la recherche de la carte. */
@Composable
private fun SearchField(onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(colors.surfaceInverse, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textInverse, modifier = Modifier.size(20.dp))
        Text(
            stringResource(R.string.search_placeholder),
            color = colors.textInverseSecondary,
            fontFamily = Inter,
            fontSize = 15.sp,
        )
    }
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
        SearchScreen(HistoryUiState(loading = false, sections = listOf(HistoryPeriod.TODAY to entries)), AppTheme.V2_SOMBRE) {}
    }
}
