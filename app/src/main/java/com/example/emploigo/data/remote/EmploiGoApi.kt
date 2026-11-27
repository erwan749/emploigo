package com.example.emploigo.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/** Une réponse en erreur de l'API (`{ code, message }`), ou une réponse illisible. */
/**
 * @param status code HTTP (404, 401...).
 * @param code code d'erreur de l'API (`ESTABLISHMENT_NOT_FOUND`, `INVALID_CREDENTIALS`...).
 */
class ApiException(val status: Int, val code: String, message: String) : Exception(message) {
    val isNotFound: Boolean get() = status == HttpStatusCode.NotFound.value
    val isAuthentication: Boolean get() = status == HttpStatusCode.Unauthorized.value || status == HttpStatusCode.Forbidden.value
}

/**
 * Appels HTTP vers l'API EmploiGo (Node.js).
 *
 * Connexion temporaire : en attendant l'écran de connexion branché sur l'API, l'app se connecte
 * toute seule avec le compte de test de `local.properties` (builds debug uniquement). Le JWT dure
 * 15 min : sur un 401, on se reconnecte une fois et on rejoue la requête.
 */
class EmploiGoApi(
    baseUrl: String,
    private val login: String,
    private val password: String,
    engine: HttpClientEngine = OkHttp.create(),
) {
    private val client = HttpClient(engine) {
        // On lit nous-mêmes le code HTTP (voir read()) au lieu de laisser Ktor lever ses exceptions.
        expectSuccess = false
        install(ContentNegotiation) {
            // ignoreUnknownKeys : l'API peut ajouter des champs sans casser l'app.
            json(Json { ignoreUnknownKeys = true; explicitNulls = false })
        }
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 15_000
        }
        // Toutes les requêtes partent de l'adresse de base : get("establishments") -> .../api/establishments
        defaultRequest { url(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/") }
    }

    // Mutex : si plusieurs requêtes partent en même temps, une seule se connecte.
    private val tokenMutex = Mutex()
    private var accessToken: String? = null

    /** Une page de la liste, triée par nom (50 entreprises au plus, limite de l'API). */
    suspend fun searchEstablishments(page: Int = 0, pageSize: Int = 50): EstablishmentPageDto =
        authorized {
            client.get("establishments") {
                parameter("sort", "NAME")
                parameter("page", page)
                parameter("pageSize", pageSize)
                it()
            }
        }.read()

    /** La fiche, ou `null` si l'établissement n'existe pas (404). */
    suspend fun getEstablishment(siret: String): EstablishmentDetailDto? {
        val response = authorized { client.get("establishments/$siret") { it() } }
        if (response.status == HttpStatusCode.NotFound) return null
        return response.read()
    }

    /** Ajoute ou retire le favori ; renvoie l'état enregistré par l'API. */
    suspend fun setFavorite(siret: String, favorite: Boolean): LogbookEntryDto =
        authorized {
            if (favorite) client.put("logbook/$siret/favorite") { it() }
            else client.delete("logbook/$siret/favorite") { it() }
        }.read()

    /** Exécute la requête avec le jeton ; sur un 401, se reconnecte une fois et recommence. */
    private suspend fun authorized(
        request: suspend (HttpRequestBuilder.() -> Unit) -> HttpResponse,
    ): HttpResponse {
        val token = currentToken()
        val response = request { bearerAuth(token) }
        if (response.status != HttpStatusCode.Unauthorized) return response
        val fresh = renewToken(expired = token)
        return request { bearerAuth(fresh) }
    }

    private suspend fun currentToken(): String = tokenMutex.withLock { accessToken ?: logIn() }

    private suspend fun renewToken(expired: String): String = tokenMutex.withLock {
        // Une autre requête a peut-être déjà renouvelé le jeton pendant qu'on attendait.
        accessToken?.takeIf { it != expired } ?: logIn()
    }

    /** À appeler sous [tokenMutex]. */
    private suspend fun logIn(): String {
        if (login.isBlank()) throw ApiException(401, "NO_DEV_ACCOUNT", "Aucun compte de test dans local.properties")
        val response = client.post("auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(identifier = login, password = password))
        }
        return response.read<SessionDto>().accessToken.also { accessToken = it }
    }

    /** Lit le JSON d'une réponse réussie, ou lève une [ApiException] avec le code d'erreur de l'API. */
    private suspend inline fun <reified T> HttpResponse.read(): T {
        if (status.isSuccess()) return body()
        val error = runCatching { body<ApiErrorDto>() }.getOrNull()
        throw ApiException(status.value, error?.code.orEmpty(), error?.message ?: "HTTP ${status.value}")
    }
}
