package com.example.emploigo.data.remote

import kotlinx.serialization.Serializable

/** Réponse de GET /api/establishments/suggestions : métiers groupés par secteur, puis établissements. */
@Serializable
data class SuggestionsDto(val jobs: List<JobGroupDto> = emptyList())

@Serializable
data class JobGroupDto(val sector: String, val jobs: List<String> = emptyList())

/** Les libellés de métiers, dans l'ordre de l'API (les plus pertinents d'abord), sans doublon. */
fun SuggestionsDto.jobLabels(): List<String> = jobs.flatMap { it.jobs }.distinct()
