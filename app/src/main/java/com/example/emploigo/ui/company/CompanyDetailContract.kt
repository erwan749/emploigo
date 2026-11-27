package com.example.emploigo.ui.company

import androidx.annotation.StringRes
import com.example.emploigo.model.Company

// Contrat MVI de la fiche entreprise : ce que l'écran affiche, ce qu'il demande, ce qui arrive une seule fois.

/** État affiché. Immuable : seul le ViewModel en produit un nouveau. */
sealed interface CompanyDetailState {
    data object Loading : CompanyDetailState
    data class Success(val company: Company) : CompanyDetailState
    data class Error(@param:StringRes val messageRes: Int) : CompanyDetailState
}

/** Actions de l'utilisateur, envoyées au ViewModel par `onIntent`. */
sealed interface CompanyDetailIntent {
    data object ToggleFavorite : CompanyDetailIntent
    data object Retry : CompanyDetailIntent
}

/** Événements ponctuels (à ne pas rejouer après une rotation) : snackbar, navigation... */
sealed interface CompanyDetailEffect {
    data class ShowMessage(@param:StringRes val messageRes: Int) : CompanyDetailEffect
}