package com.example.emploigo.data.remote

import com.example.emploigo.BuildConfig
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


val client = buildApiClient(OkHttp.create())

/** Le client de l'API sur un moteur donné : OkHttp dans l'app, MockEngine dans les tests. */
fun buildApiClient(engine: HttpClientEngine) = HttpClient(engine) {
    expectSuccess = true
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpTimeout) { requestTimeoutMillis = 10_000 }
    defaultRequest { url(BuildConfig.API_BASE_URL) }
}

/** Aucune session : l'appel n'est pas tenté, l'interface renvoie à la connexion. */
class NotSignedInException : Exception("Pas de session")

/**
 * Appel protégé par la session : ajoute `Authorization: Bearer <jeton d'accès>`.
 * Sur `401 TOKEN_EXPIRED`, renouvelle les jetons ([SessionManager.refresh]) et rejoue l'appel une fois.
 */
suspend fun <T> SessionManager.authorized(request: suspend (configure: HttpRequestBuilder.() -> Unit) -> T): T {
    val token = accessToken() ?: throw NotSignedInException()
    return try {
        request { header("Authorization", "Bearer $token") }
    } catch (e: ClientRequestException) {
        val expired = e.response.status == HttpStatusCode.Unauthorized &&
            runCatching { e.response.bodyAsText() }.getOrDefault("").contains("TOKEN_EXPIRED")
        if (!expired) throw e
        val renewed = refresh(rejected = token) ?: throw NotSignedInException()
        request { header("Authorization", "Bearer $renewed") }
    }
}
