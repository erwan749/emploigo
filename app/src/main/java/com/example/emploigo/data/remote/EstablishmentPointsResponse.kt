package com.example.emploigo.data.remote

import com.example.emploigo.data.model.EstablishmentPoint.EstablishmentPoint
import kotlinx.serialization.Serializable


@Serializable
data class EstablishmentPointsResponse(val items: List<EstablishmentPointsResponseDto>)
@Serializable
data class EstablishmentPointsResponseDto(val siret: String, val longitude: Double, val latitude: Double, val sector: String ){
    fun toModel() = EstablishmentPoint(siret, longitude, latitude, sector)
}