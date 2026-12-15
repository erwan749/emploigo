package com.example.emploigo.ui.logbook

import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentSummary

/**
 * État de l'écran 15 « Carnet de bord » : pour l'instant la carte « Mes favoris » seule
 * (« Mes démarches » viendra avec l'écran 16).
 *
 * @property favorites favoris encore cochés, les plus récents d'abord.
 */
data class LogbookUiState(
    val loading: Boolean = true,
    val favorites: List<EstablishmentSummary> = emptyList(),
    val failure: LoadFailure? = null,
)

sealed interface LogbookIntent {
    data object FavoritesClicked : LogbookIntent
    data object HistoryClicked : LogbookIntent
    data object BackClicked : LogbookIntent
    data object Retry : LogbookIntent
}

sealed interface LogbookEffect {
    data object GoBack : LogbookEffect
    data object OpenFavorites : LogbookEffect
    data object OpenHistory : LogbookEffect
}
