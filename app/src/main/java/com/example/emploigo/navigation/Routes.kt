package com.example.emploigo.navigation

/**
 * Toutes les routes de navigation de l'app, au même endroit.
 * Une route est une chaîne, comme une URL : `"map"`, `"company_detail/12345678900012"`...
 */
object Routes {
    const val LOGIN = "login"
    const val MAP = "map"

    /** Liste provisoire des entreprises, ouverte depuis la carte. */
    const val COMPANY_LIST = "company_list"

    /** Nom de l'argument, relu par le ViewModel de la fiche via son SavedStateHandle. */
    const val COMPANY_ID_ARG = "companyId"
    /** Modèle de la route, déclaré dans AppNavHost. `{companyId}` est remplacé par un vrai identifiant. */
    const val COMPANY_DETAIL = "company_detail/{$COMPANY_ID_ARG}"

    /** Route concrète vers la fiche d'une entreprise : `companyDetail("123")` → `"company_detail/123"`. */
    fun companyDetail(companyId: String): String = "company_detail/$companyId"
}
