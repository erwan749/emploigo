package com.example.emploigo.data.account

import com.example.emploigo.data.auth.AccountResponse
import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.SessionResponse
import com.example.emploigo.data.remote.buildApiClient
import com.example.emploigo.data.session.MemorySessionStore
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.time.ZoneId

fun session(access: String = "access-1", refresh: String = "refresh-1") = SessionResponse(
    accessToken = access,
    refreshToken = refresh,
    expiresIn = 900,
    account = AccountResponse("a1", "neo@exemple.fr", "neo", "avatar-1"),
)

/** Session ouverte (sans « Se souvenir de moi » sauf si demandé), stockage persistant observable. */
class TestSession(remember: Boolean = false) {
    val persistent = MemorySessionStore()
    val manager = SessionManager(persistent, AuthApi()).apply { open(session(), remember) }
}

/** Le repository réel branché sur une API simulée qui répond par [handler]. */
fun repositoryAnswering(
    testSession: TestSession = TestSession(),
    handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
): AccountRepositoryImpl {
    val client = buildApiClient(MockEngine(handler))
    return AccountRepositoryImpl(AccountApi(client, testSession.manager), testSession.manager, ZoneId.of("Europe/Paris"))
}

fun MockRequestHandleScope.json(status: HttpStatusCode, body: String) =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

// Corps réels de l'API (src/modules/auth/auth.service.js, src/errors.js).
const val SESSION_BODY = """{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900,
    "account":{"accountId":"a1","email":"neo@exemple.fr","username":"neo","avatar":"avatar-1"}}"""
const val WRONG_CURRENT_BODY = """{"code":"INVALID_CREDENTIALS","message":"Mot de passe actuel incorrect","details":{"remainingAttempts":2}}"""
const val LOCKED_BODY = """{"code":"PASSWORD_LOCKED","message":"Trop d’essais : réessaie dans 15 min","details":{"lockedUntil":"2026-12-14T13:32:00.000Z"}}"""
const val SAME_BODY = """{"code":"SAME_PASSWORD","message":"Le nouveau mot de passe doit être différent de l’ancien"}"""
const val WEAK_BODY = """{"code":"WEAK_PASSWORD","message":"Mot de passe trop faible","details":{"missing":["special"]}}"""
const val MISMATCH_BODY = """{"code":"INVALID_INPUT","message":"La confirmation ne correspond pas au mot de passe"}"""
const val SERVER_BODY = """{"code":"INTERNAL_ERROR","message":"Erreur interne"}"""
const val SCHEDULED_BODY = """{"erasureScheduledAt":"2026-12-24T00:00:00Z"}"""
const val WRONG_PASSWORD_BODY = """{"code":"INVALID_CREDENTIALS","message":"Mot de passe incorrect"}"""
