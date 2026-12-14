package com.example.emploigo.data.remote

import com.example.emploigo.data.model.EstablishmentName
import kotlinx.serialization.Serializable

@Serializable
data class EstablishmentSummaryResponse(val items: List<EstablishmentSummaryResponseDto>)

@Serializable
data class EstablishmentSummaryResponseDto(
    val siret: String,
    val name: String,
    val sector: String,
) {
    fun toModel() = EstablishmentName(siret, name, sector)
}