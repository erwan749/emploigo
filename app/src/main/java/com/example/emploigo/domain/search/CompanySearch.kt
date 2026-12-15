package com.example.emploigo.domain.search

import com.example.emploigo.domain.account.FailureReason

/** Une entreprise trouvée par la barre de l'écran 23 « Recherche ». */
data class CompanyResult(val siret: String, val name: String, val sector: String, val commune: String?)

sealed interface CompanySearchResult {
    /** [companies] : les plus pertinentes d'abord ; [total] : toutes celles qui correspondent. */
    data class Found(val companies: List<CompanyResult>, val total: Int) : CompanySearchResult
    data class Failed(val reason: FailureReason) : CompanySearchResult
}

/** Recherche d'entreprises par leur nom ou leur activité (API, fake de test). */
fun interface CompanySearch {
    suspend fun search(text: String): CompanySearchResult
}
