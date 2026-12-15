package com.example.emploigo.ui.search

import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.search.CompanyResult

/**
 * Barre de l'écran 23 « Recherche » : le texte saisi et les entreprises trouvées. Texte vide : l'écran
 * montre les recherches récentes (l'historique) ; sinon, les résultats.
 */
data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    /** null tant qu'aucune recherche n'a abouti pour le texte affiché. */
    val results: List<CompanyResult>? = null,
    val total: Int = 0,
    val failure: FailureReason? = null,
) {
    val searching get() = query.isNotBlank()
    val noResult get() = searching && !loading && failure == null && results?.isEmpty() == true
}

sealed interface SearchIntent {
    data class QueryChanged(val text: String) : SearchIntent
    data object QueryCleared : SearchIntent
    /** Touche « Rechercher » du clavier : lance tout de suite, sans attendre la fin de la saisie. */
    data object Submit : SearchIntent
    data object Retry : SearchIntent
    data class ResultClicked(val siret: String) : SearchIntent
}

sealed interface SearchEffect {
    data class OpenEstablishment(val siret: String) : SearchEffect
}
