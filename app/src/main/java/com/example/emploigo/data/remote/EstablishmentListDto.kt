package com.example.emploigo.data.remote

import com.example.emploigo.data.model.EstablishmentPage
import com.example.emploigo.data.model.EstablishmentSummary
import kotlinx.serialization.Serializable

/** Réponse de GET /api/establishments (liste paginée). */
@Serializable
data class EstablishmentPageDto(
    val items: List<EstablishmentSummaryDto>,
    val page: Int,
    val pageSize: Int,
    val total: Int,
) {
    fun toModel() = EstablishmentPage(items.map { it.toModel() }, page, total)
}

/** Résumé d'une entreprise, commun à la liste et au carnet (seuls les champs utiles sont lus). */
@Serializable
data class EstablishmentSummaryDto(
    val siret: String,
    val name: String,
    val sector: String,
    val commune: String? = null,
    val longitude: Double? = null,
    val latitude: Double? = null,
) {
    fun toModel() = EstablishmentSummary(siret, name, sector, commune.orNullIfBlank(), longitude, latitude)
}

/** Réponse de GET /api/logbook?favorite=true : les entrées du carnet, chacune avec son entreprise. */
@Serializable
data class LogbookListDto(val items: List<LogbookItemDto>)

@Serializable
data class LogbookItemDto(val establishment: EstablishmentSummaryDto, val favorite: Boolean)
