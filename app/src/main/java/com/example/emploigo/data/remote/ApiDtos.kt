package com.example.emploigo.data.remote

import kotlinx.serialization.Serializable

// Réponses JSON de l'API, telles que décrites dans emploiGo.API/openapi/openapi.yaml.
// Seuls les champs utilisés par l'app sont déclarés : les autres sont ignorés.
// DTO = Data Transfer Object : la forme du JSON, distincte du modèle Company de l'app.
// @Serializable : le plugin kotlinx.serialization génère la conversion JSON <-> classe.
// Une valeur par défaut (= null, = emptyList()) évite une erreur si le champ manque.

/** Corps de POST /auth/login. */
@Serializable
data class LoginRequest(val identifier: String, val password: String)

/** Réponse de la connexion : on ne garde que le JWT d'accès. */
@Serializable
data class SessionDto(val accessToken: String)

/** Format commun des erreurs de l'API : { code, message }. */
@Serializable
data class ApiErrorDto(val code: String = "", val message: String = "")

/** Réponse de GET /establishments : une page de résumés. */
@Serializable
data class EstablishmentPageDto(
    val items: List<EstablishmentSummaryDto>,
    val page: Int,
    val pageSize: Int,
    val total: Int,
)

/** Une entreprise de la liste. `sector` est un code (ex. IT_DIGITAL), traduit dans AppContainer. */
@Serializable
data class EstablishmentSummaryDto(
    val siret: String,
    val name: String,
    val sector: String? = null,
    val commune: String? = null,
    val jobs: List<String> = emptyList(),
)

/** Réponse de GET /establishments/{siret} : la fiche complète. */
@Serializable
data class EstablishmentDetailDto(
    val siret: String,
    val name: String,
    val sector: String? = null,
    val activity: String? = null,
    val address: String? = null,
    val commune: String? = null,
    val jobsUrl: String? = null,
    val jobs: List<String> = emptyList(),
    val nearestStop: NearestStopDto? = null,
    val logbook: LogbookEntryDto? = null,
)

/** Arrêt Divia le plus proche. `mode` vaut TRAM ou BUS. */
@Serializable
data class NearestStopDto(val name: String, val mode: String, val distanceMeters: Int)

/** État de l'entreprise dans le carnet du jeune (on n'utilise que le favori). */
@Serializable
data class LogbookEntryDto(val favorite: Boolean = false)
