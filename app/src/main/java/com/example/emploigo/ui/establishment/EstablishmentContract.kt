package com.example.emploigo.ui.establishment

import androidx.annotation.StringRes
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentDetail

/** Écran 13 « Page entreprise » : état, intentions et effets (MVI). */
data class EstablishmentUiState(
    val loading: Boolean = true,
    val detail: EstablishmentDetail? = null,
    /** Raison de l'échec du chargement ; la fiche affiche alors l'écran d'erreur. */
    val failure: LoadFailure? = null,
    /** Cœur affiché : change tout de suite au toucher, puis revient en arrière si l'API refuse. */
    val isFavorite: Boolean = false,
    /** Un ajout ou un retrait est en cours : les touchers suivants sont ignorés (pas de doublon). */
    val favoritePending: Boolean = false,
    /** Distance à pied depuis la position du jeune ; null s'il n'a pas partagé sa position. */
    val distanceMeters: Int? = null,
)

sealed interface EstablishmentIntent {
    data object Retry : EstablishmentIntent
    data object ToggleFavorite : EstablishmentIntent
    data object ContactClicked : EstablishmentIntent
    data object BackClicked : EstablishmentIntent
}

sealed interface EstablishmentEffect {
    data object GoBack : EstablishmentEffect
    /** Ouvrir la page de l'entreprise dans le navigateur. */
    data class OpenUrl(val url: String) : EstablishmentEffect
    /** Message court (Snackbar), par exemple quand le favori n'a pas pu être enregistré. */
    data class ShowMessage(@StringRes val text: Int) : EstablishmentEffect
}
