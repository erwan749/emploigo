package com.example.emploigo.data.remote

import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.NearestStop
import com.example.emploigo.data.model.Rating
import com.example.emploigo.data.model.RatingCriterion
import com.example.emploigo.data.model.TransitMode
import kotlinx.serialization.Serializable

/** Réponse de `GET /api/establishments/{siret}` (schéma `EstablishmentDetail` de l'OpenAPI). */
@Serializable
data class EstablishmentDetailDto(
    val siret: String,
    val name: String,
    val sector: String,
    val activity: String? = null,
    val address: String? = null,
    val commune: String? = null,
    val longitude: Double? = null,
    val latitude: Double? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val jobsUrl: String? = null,
    val jobs: List<String> = emptyList(),
    val headcount: String? = null,
    val nearestStop: NearestStopDto? = null,
    val rating: RatingDto? = null,
    val logbook: LogbookEntryDto? = null,
) {
    fun toModel() = EstablishmentDetail(
        siret = siret,
        name = name,
        sector = sector,
        activity = activity.orNullIfBlank(),
        address = address.orNullIfBlank(),
        commune = commune.orNullIfBlank(),
        longitude = longitude,
        latitude = latitude,
        description = description.orNullIfBlank(),
        imageUrl = imageUrl.orNullIfBlank(),
        contactUrl = jobsUrl.orNullIfBlank(),
        jobs = jobs.filter { it.isNotBlank() },
        headcount = headcount.orNullIfBlank(),
        nearestStop = nearestStop?.toModel(),
        rating = rating?.toModel(),
        isFavorite = logbook?.favorite ?: false,
    )
}

@Serializable
data class NearestStopDto(val name: String, val mode: String, val distanceMeters: Int) {
    fun toModel() = NearestStop(
        name = name,
        mode = TransitMode.entries.firstOrNull { it.name == mode } ?: TransitMode.UNKNOWN,
        distanceMeters = distanceMeters,
    )
}

@Serializable
data class RatingDto(val score: Double, val criteria: List<RatingCriterionDto> = emptyList()) {
    fun toModel() = Rating(score, criteria.map { RatingCriterion(it.label, it.score) })
}

@Serializable
data class RatingCriterionDto(val label: String, val score: Double)

/** État du carnet (schéma `LogbookEntry`) : seul `favorite` sert pour l'instant. */
@Serializable
data class LogbookEntryDto(val favorite: Boolean = false)

/** Une chaîne vide ou faite d'espaces compte comme une information absente. */
internal fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
