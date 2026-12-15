package com.example.emploigo.ui.history

import androidx.annotation.StringRes
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryPeriod

/**
 * État de l'historique des entreprises consultées : écran 24 « Historique » et rubrique « Recherches
 * récentes » de l'écran 23 « Recherche » (Final v2), d'où l'on ouvre l'écran 24.
 *
 * @property sections les entreprises rangées par rubrique (aujourd'hui, cette semaine, plus ancien).
 * @property failure le premier chargement a échoué : message d'erreur, jamais une liste vide.
 */
data class HistoryUiState(
    val loading: Boolean = true,
    val sections: List<Pair<HistoryPeriod, List<HistoryEntry>>> = emptyList(),
    val failure: FailureReason? = null,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    /** Feuille « Effacer tout l'historique ? » ouverte. */
    val confirmClear: Boolean = false,
    val clearing: Boolean = false,
) {
    val isEmpty get() = !loading && failure == null && sections.isEmpty()

    /** Les entreprises dans l'ordre, la plus récente d'abord. */
    val entries: List<HistoryEntry> get() = sections.flatMap { it.second }
}

sealed interface HistoryIntent {
    /** L'écran (re)devient visible : au retour d'une page entreprise, elle est remontée en tête. */
    data object Refresh : HistoryIntent
    data object Retry : HistoryIntent
    data object LoadMore : HistoryIntent
    data class ItemClicked(val siret: String) : HistoryIntent
    data class RemoveClicked(val siret: String) : HistoryIntent
    data object ClearClicked : HistoryIntent
    data object ClearConfirmed : HistoryIntent
    data object ClearDismissed : HistoryIntent
    data object BackClicked : HistoryIntent
    /** Écran 23 : « Voir tout l'historique ». */
    data object SeeAllClicked : HistoryIntent
    /** Écran 23 : la barre « Entreprise, métier, secteur… ». */
    data object SearchFieldClicked : HistoryIntent
}

sealed interface HistoryEffect {
    data object GoBack : HistoryEffect
    data class OpenEstablishment(val siret: String) : HistoryEffect
    data class ShowMessage(@StringRes val text: Int) : HistoryEffect
    data object OpenFullHistory : HistoryEffect
    data object OpenMapSearch : HistoryEffect
}
