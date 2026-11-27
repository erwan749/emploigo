package com.example.emploigo.ui.companylist

import androidx.annotation.StringRes
import com.example.emploigo.model.Company

// Contrat MVI de la liste provisoire des entreprises : permet d'ouvrir les fiches en attendant la carte.

/** État affiché. `fromApi` indique la source des données, écrite en haut de la liste. */
sealed interface CompanyListState {
    data object Loading : CompanyListState
    data class Success(val companies: List<Company>, val fromApi: Boolean) : CompanyListState
    data class Error(@param:StringRes val messageRes: Int) : CompanyListState
}

/** Actions de l'utilisateur. Le clic sur une entreprise n'en est pas une : c'est de la navigation. */
sealed interface CompanyListIntent {
    data object Retry : CompanyListIntent
}
