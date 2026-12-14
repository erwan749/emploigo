package com.example.emploigo.data.model

/**
 * Une entreprise dans une liste (écran 11 « Entreprises », écran 17 « Mes favoris ») : juste ce qu'il
 * faut pour une ligne. Le statut favori n'est pas ici : il vient de [com.example.emploigo.data.EstablishmentRepository.favorites].
 */
data class EstablishmentSummary(
    val siret: String,
    val name: String,
    val sector: String,
    val commune: String?,
    val longitude: Double?,
    val latitude: Double?,
)

/** Une page de la liste : les entreprises reçues et le nombre total dans la zone. */
data class EstablishmentPage(
    val items: List<EstablishmentSummary>,
    val page: Int,
    val total: Int,
) {
    /** Vrai s'il reste des entreprises à charger après cette page. */
    fun hasMore(pageSize: Int): Boolean = (page + 1) * pageSize < total
}
