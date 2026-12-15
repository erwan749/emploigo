package com.example.emploigo.data.auth

import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.toLoadFailure
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Échec d'un appel d'authentification, tel que l'écran doit l'expliquer :
 * - [Api] : l'API a répondu avec un code d'erreur métier (`INVALID_CODE`, `USERNAME_UNAVAILABLE`…) ;
 * - [Network] : pas de réseau, délai dépassé, ou erreur serveur sans corps lisible.
 */
sealed interface AuthFailure {
    data class Api(
        val status: Int,
        val code: String,
        val message: String,
        val remainingAttempts: Int? = null,
        /** `details` de la réponse, pour les codes qui en portent (ex. `lockedUntil` de `PASSWORD_LOCKED`). */
        val details: JsonObject? = null,
    ) : AuthFailure
    data class Network(val reason: LoadFailure) : AuthFailure
}

/** Exécute un appel et range son échec dans [AuthFailure]. */
suspend fun <T> authCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(AuthException(e.toAuthFailure()))
}

class AuthException(val failure: AuthFailure) : Exception(failure.toString())

val Throwable.authFailure: AuthFailure
    get() = (this as? AuthException)?.failure ?: AuthFailure.Network(toLoadFailure())

/** Classe une exception d'appel HTTP en [AuthFailure] (partagé par les repositories du compte). */
internal suspend fun Exception.toAuthFailure(): AuthFailure {
    if (this !is ResponseException) return AuthFailure.Network(toLoadFailure())
    val status = response.status.value
    val body = runCatching { response.body<ApiErrorBody>() }.getOrNull()
        ?: return AuthFailure.Network(LoadFailure.SERVER)
    if (status >= 500) return AuthFailure.Network(LoadFailure.SERVER)
    val details = runCatching { body.details?.jsonObject }.getOrNull()
    val remaining = runCatching { details?.get("remainingAttempts")?.jsonPrimitive?.int }.getOrNull()
    return AuthFailure.Api(status, body.code, body.message, remaining, details)
}
