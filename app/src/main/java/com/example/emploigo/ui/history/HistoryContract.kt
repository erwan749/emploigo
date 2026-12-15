package com.example.emploigo.ui.history

import androidx.annotation.StringRes
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryPeriod

/**
 * État de l'écran « Historique » (mise en page de l'écran 24 de Final v2, réduite aux entreprises
 * consultées), ouvert depuis le Carnet de bord.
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
}

sealed interface HistoryEffect {
    data object GoBack : HistoryEffect
    data class OpenEstablishment(val siret: String) : HistoryEffect
    data class ShowMessage(@StringRes val text: Int) : HistoryEffect
}
