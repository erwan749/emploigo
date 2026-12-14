package com.example.emploigo.data.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// Corps des requêtes et réponses de /api/auth (voir openapi/openapi.yaml de l'API).

@Serializable
data class LoginRequest(val identifier: String, val password: String)

@Serializable
data class SignupRequest(
    val email: String,
    val password: String,
    val confirmation: String,
    val acceptedTerms: Boolean,
)

@Serializable
data class RegistrationResponse(val registrationId: String, val codeExpiresAt: String? = null)

@Serializable
data class VerifyCodeRequest(val registrationId: String, val code: String)

@Serializable
data class ConfirmSignupRequest(
    val registrationId: String,
    val username: String,
    val avatar: String,
    val acceptedTerms: Boolean? = null,
)

@Serializable
data class RegistrationIdRequest(val registrationId: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class GoogleRequest(val idToken: String)

/** Réponse 202 de /api/auth/google : premier passage, le profil (écran 08) reste à remplir. */
@Serializable
data class GoogleRegistrationResponse(val registrationId: String, val email: String)

@Serializable
data class AccountResponse(
    val accountId: String,
    val email: String,
    val username: String,
    val avatar: String,
)

@Serializable
data class SessionResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val account: AccountResponse,
)

/** Corps d'erreur commun de l'API : `{ code, message, details }`. */
@Serializable
data class ApiErrorBody(val code: String, val message: String = "", val details: JsonElement? = null)
