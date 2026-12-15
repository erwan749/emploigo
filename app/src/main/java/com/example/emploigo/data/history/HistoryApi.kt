package com.example.emploigo.data.history

import com.example.emploigo.data.remote.EstablishmentSummaryDto
import com.example.emploigo.data.remote.authorized
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

/**
 * Appels HTTP de /api/history, avec le jeton de [session]. Les erreurs remontent en exceptions
 * Ktor (expectSuccess = true) ; [HistoryRepositoryImpl] les traduit.
 */
class HistoryApi(private val client: HttpClient, private val session: SessionManager) {
    /** `GET /api/history` : la consultation la plus récente d'abord. */
    suspend fun page(page: Int, pageSize: Int): HistoryPageDto = session.authorized { auth ->
        client.get("/api/history") {
            auth()
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.body()
    }

    /** `DELETE /api/history/{siret}` : 204. */
    suspend fun remove(siret: String) {
        session.authorized { auth -> client.delete("/api/history/$siret") { auth() } }
    }

    /** `DELETE /api/history` : 204. */
    suspend fun clear() {
        session.authorized { auth -> client.delete("/api/history") { auth() } }
    }
}

@Serializable
data class HistoryPageDto(val items: List<HistoryItemDto>, val page: Int, val pageSize: Int, val total: Int)

@Serializable
data class HistoryItemDto(val establishment: EstablishmentSummaryDto, val lastViewedAt: String, val views: Int)
