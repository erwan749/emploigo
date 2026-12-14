package com.example.emploigo.ui.logbook

import androidx.annotation.StringRes
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentSummary

/**
 * État de l'écran 17 « Mes favoris ».
 *
 * @property items favoris chargés à l'ouverture. Un cœur retiré ici laisse la ligne en place (cœur
 * vide) jusqu'à la prochaine ouverture : on peut se raviser d'un toucher.
 * @property favorites SIRET encore favoris, partagés avec toute l'app.
 * @property distances distance du jeune à chaque entreprise (par SIRET), s'il a partagé sa position.
 */
data class FavoritesUiState(
    val loading: Boolean = true,
    val items: List<EstablishmentSummary> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val failure: LoadFailure? = null,
    val distances: Map<String, Int> = emptyMap(),
) {
    /** Nombre affiché sous le titre : les lignes dont le cœur est encore plein. */
    val count: Int get() = items.count { it.siret in favorites }
}

sealed interface FavoritesIntent {
    data object Retry : FavoritesIntent
    data object BackClicked : FavoritesIntent
    data class ItemClicked(val siret: String) : FavoritesIntent
    data class FavoriteToggled(val siret: String) : FavoritesIntent
}

sealed interface FavoritesEffect {
    data object GoBack : FavoritesEffect
    data class OpenEstablishment(val siret: String) : FavoritesEffect
    data class ShowMessage(@StringRes val text: Int) : FavoritesEffect
}
