package com.example.emploigo.data.auth

import com.example.emploigo.data.account.TestSession
import com.example.emploigo.data.account.json
import com.example.emploigo.data.remote.buildApiClient
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordResetResult
import com.example.emploigo.domain.account.ResetLinkResult
import com.example.emploigo.domain.account.SessionEndNotice
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

private const val EMAIL = "neo@exemple.fr"
private const val TOKEN = "jeton-du-lien"
private const val NEW = "Soleil-Dijon-2026"

// Corps réels de l'API (src/modules/auth/auth.service.js).
private const val ACCEPTED_BODY = """{"message":"Si un compte existe, un e-mail a été envoyé"}"""
private const val EXPIRED_BODY = """{"code":"EXPIRED_LINK","message":"Lien expiré : refais une demande"}"""
private const val USED_BODY = """{"code":"USED_LINK","message":"Lien déjà utilisé"}"""
private const val INVALID_BODY = """{"code":"INVALID_LINK","message":"Lien invalide"}"""
private const val WEAK_BODY = """{"code":"WEAK_PASSWORD","message":"Mot de passe trop faible"}"""
private const val INPUT_BODY = """{"code":"INVALID_INPUT","message":"Adresse e-mail invalide"}"""
private const val SERVER_BODY = """{"code":"INTERNAL_ERROR","message":"Erreur interne"}"""

class PasswordResetRepositoryImplTest {
    private val testSession = TestSession(remember = true)

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        PasswordResetRepositoryImpl(AuthApi(buildApiClient(MockEngine(handler))), testSession.manager)

    private suspend fun reset(status: HttpStatusCode, body: String) =
        repository { json(status, body) }.resetPassword(TOKEN, NEW, NEW)

    @Test
    fun `critere - la demande part sans session et rend le meme resultat, compte ou non`() = runTest {
        var path: String? = null
        var method: HttpMethod? = null
        var sent: String? = null
        var bearer: String? = null
        val result = repository { request ->
            path = request.url.encodedPath
            method = request.method
            sent = request.body.toByteArray().decodeToString()
            bearer = request.headers["Authorization"]
            json(HttpStatusCode.Accepted, ACCEPTED_BODY)
        }.requestLink(EMAIL)

        assertEquals(ResetLinkResult.Sent, result)
        assertEquals(HttpMethod.Post, method)
        assertEquals("/api/auth/password/forgot", path)
        assertEquals("""{"email":"$EMAIL"}""", sent)
        assertNull("pas de jeton : l'écran 05 s'ouvre sans être connecté", bearer)
    }

    @Test
    fun `demande refusee par l'API ou le limiteur`() = runTest {
        assertEquals(ResetLinkResult.InvalidEmail, repository { json(HttpStatusCode.BadRequest, INPUT_BODY) }.requestLink(EMAIL))
        assertEquals(
            ResetLinkResult.Failed(FailureReason.RATE_LIMITED),
            repository { json(HttpStatusCode.TooManyRequests, """{"code":"RATE_LIMITED","message":"Trop de requêtes"}""") }.requestLink(EMAIL),
        )
    }

    @Test
    fun `critere - erreur reseau ou serveur, la demande invite a reessayer`() = runTest {
        assertEquals(ResetLinkResult.Failed(FailureReason.OFFLINE), repository { throw UnknownHostException() }.requestLink(EMAIL))
        assertEquals(ResetLinkResult.Failed(FailureReason.SERVER), repository { json(HttpStatusCode.InternalServerError, SERVER_BODY) }.requestLink(EMAIL))
    }

    @Test
    fun `critere - nouveau mot de passe enregistre, la session de l'appareil est fermee`() = runTest {
        var path: String? = null
        var sent: String? = null
        val result = repository { request ->
            path = request.url.encodedPath
            sent = request.body.toByteArray().decodeToString()
            json(HttpStatusCode.OK, """{"changed":true}""")
        }.resetPassword(TOKEN, NEW, NEW)

        assertEquals(PasswordResetResult.Success, result)
        assertEquals("/api/auth/password/reset", path)
        assertTrue(sent!!.contains("\"token\":\"$TOKEN\""))
        assertFalse("l'API a fermé toutes les sessions", testSession.manager.signedIn.value)
        assertNull(testSession.persistent.readRefreshToken())
        assertEquals(SessionEndNotice.PasswordReset, testSession.manager.consumeNotice())
    }

    @Test
    fun `critere - lien expire ou deja utilise`() = runTest {
        assertEquals(PasswordResetResult.ExpiredLink, reset(HttpStatusCode.Gone, EXPIRED_BODY))
        assertEquals(PasswordResetResult.UsedLink, reset(HttpStatusCode.Gone, USED_BODY))
        assertEquals(PasswordResetResult.InvalidLink, reset(HttpStatusCode.BadRequest, INVALID_BODY))
        assertTrue("un lien refusé ne ferme pas la session", testSession.manager.signedIn.value)
    }

    @Test
    fun `critere - mot de passe trop faible selon l'API`() = runTest {
        assertEquals(PasswordResetResult.WeakPassword, reset(HttpStatusCode.BadRequest, WEAK_BODY))
    }

    @Test
    fun `critere - erreur reseau ou serveur, le changement invite a reessayer`() = runTest {
        assertEquals(PasswordResetResult.Failed(FailureReason.SERVER), reset(HttpStatusCode.InternalServerError, SERVER_BODY))
        assertEquals(PasswordResetResult.Failed(FailureReason.OFFLINE), repository { throw UnknownHostException() }.resetPassword(TOKEN, NEW, NEW))
    }

    @Test
    fun `toString ne montre jamais le jeton ni les mots de passe`() {
        val text = ResetPasswordRequest(TOKEN, NEW, NEW).toString()
        assertFalse(text, text.contains(TOKEN))
        assertFalse(text, text.contains(NEW))
    }
}
