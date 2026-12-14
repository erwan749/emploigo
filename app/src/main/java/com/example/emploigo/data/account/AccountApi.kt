package com.example.emploigo.data.account

import com.example.emploigo.data.auth.SessionResponse
import com.example.emploigo.data.remote.authorized
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

/**
 * Appels HTTP de /api/me pour la sécurité du compte, avec le jeton de [session].
 * Les erreurs remontent en exceptions Ktor (expectSuccess = true) ; [AccountRepositoryImpl] les traduit.
 */
class AccountApi(private val client: HttpClient, private val session: SessionManager) {

    /** `PUT /api/me/password` : 200 avec une nouvelle session pour cet appareil. */
    suspend fun changePassword(body: ChangePasswordRequest): SessionResponse = session.authorized { auth ->
        client.put("/api/me/password") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()
    }

    /**
     * `DELETE /api/me` : 202 avec la date d'effacement. Une autre réponse 2xx (le 204 de l'API
     * actuelle) n'est pas acceptée : sans date, l'app ne peut pas annoncer l'effacement (design D7).
     */
    suspend fun requestDeletion(body: DeleteAccountRequest): DeletionScheduledResponse = session.authorized { auth ->
        val response = client.delete("/api/me") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        if (response.status != HttpStatusCode.Accepted) throw UnexpectedDeletionResponse(response.status.value)
        response.body()
    }
}

/** L'API a répondu 2xx sans le contrat 202 attendu. */
class UnexpectedDeletionResponse(status: Int) : Exception("DELETE /api/me : $status au lieu de 202")
