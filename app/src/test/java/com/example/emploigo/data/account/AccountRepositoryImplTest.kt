package com.example.emploigo.data.account

import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.account.PasswordChangeResult
import com.example.emploigo.domain.account.SessionEndNotice
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.LocalDate

private const val CURRENT = "Actuel-2026!"
private const val NEW = "Soleil-Dijon-2026"

class AccountDtosTest {
    @Test
    fun `toString ne montre jamais les mots de passe`() {
        val change = ChangePasswordRequest(CURRENT, NEW, NEW).toString()
        val delete = DeleteAccountRequest(CURRENT).toString()
        listOf(change, delete).forEach { text ->
            assertFalse(text, text.contains(CURRENT))
            assertFalse(text, text.contains(NEW))
        }
    }
}

class ChangePasswordRepositoryTest {
    private suspend fun answer(status: HttpStatusCode, body: String, testSession: TestSession = TestSession()) =
        repositoryAnswering(testSession) { json(status, body) }.changePassword(CURRENT, NEW, NEW)

    @Test
    fun `200 remplace la session dans le meme stockage`() = runTest {
        val testSession = TestSession(remember = true)
        var sent: String? = null
        var method: HttpMethod? = null
        var path: String? = null
        var bearer: String? = null
        val repository = repositoryAnswering(testSession) { request ->
            sent = request.body.toByteArray().decodeToString()
            method = request.method
            path = request.url.encodedPath
            bearer = request.headers["Authorization"]
            json(HttpStatusCode.OK, SESSION_BODY)
        }

        assertEquals(PasswordChangeResult.Success, repository.changePassword(CURRENT, NEW, NEW))
        assertEquals(HttpMethod.Put, method)
        assertEquals("/api/me/password", path)
        assertEquals("Bearer access-1", bearer)
        assertTrue(sent!!.contains("\"currentPassword\":\"$CURRENT\""))
        assertEquals("refresh-2", testSession.persistent.readRefreshToken())
        assertEquals("access-2", testSession.manager.accessToken())
    }

    @Test
    fun `401 INVALID_CREDENTIALS donne les essais restants`() = runTest {
        assertEquals(PasswordChangeResult.WrongCurrentPassword(2), answer(HttpStatusCode.Unauthorized, WRONG_CURRENT_BODY))
    }

    @Test
    fun `429 PASSWORD_LOCKED donne l'heure de fin`() = runTest {
        assertEquals(
            PasswordChangeResult.Locked(Instant.parse("2026-12-14T13:32:00Z")),
            answer(HttpStatusCode.TooManyRequests, LOCKED_BODY),
        )
    }

    @Test
    fun `429 du limiteur global`() = runTest {
        assertEquals(
            PasswordChangeResult.Failed(FailureReason.RATE_LIMITED),
            answer(HttpStatusCode.TooManyRequests, """{"code":"RATE_LIMITED","message":"Trop de requêtes"}"""),
        )
    }

    @Test
    fun `400 SAME_PASSWORD, WEAK_PASSWORD et INVALID_INPUT`() = runTest {
        assertEquals(PasswordChangeResult.SamePassword, answer(HttpStatusCode.BadRequest, SAME_BODY))
        assertEquals(PasswordChangeResult.WeakPassword, answer(HttpStatusCode.BadRequest, WEAK_BODY))
        assertEquals(PasswordChangeResult.InvalidInput, answer(HttpStatusCode.BadRequest, MISMATCH_BODY))
    }

    @Test
    fun `5xx, hors ligne et delai depasse, la session reste la meme`() = runTest {
        val testSession = TestSession()
        assertEquals(PasswordChangeResult.Failed(FailureReason.SERVER), answer(HttpStatusCode.InternalServerError, SERVER_BODY, testSession))
        assertEquals(
            PasswordChangeResult.Failed(FailureReason.OFFLINE),
            repositoryAnswering(testSession) { throw UnknownHostException("api") }.changePassword(CURRENT, NEW, NEW),
        )
        assertEquals(
            PasswordChangeResult.Failed(FailureReason.TIMEOUT),
            repositoryAnswering(testSession) { throw SocketTimeoutException("lent") }.changePassword(CURRENT, NEW, NEW),
        )
        assertEquals("access-1", testSession.manager.accessToken())
        assertTrue(testSession.manager.signedIn.value)
    }
}

class RequestDeletionRepositoryTest {
    @Test
    fun `202 vide la session et publie la date d'effacement`() = runTest {
        val testSession = TestSession(remember = true)
        var method: HttpMethod? = null
        var sent: String? = null
        val repository = repositoryAnswering(testSession) { request ->
            method = request.method
            sent = request.body.toByteArray().decodeToString()
            json(HttpStatusCode.Accepted, SCHEDULED_BODY)
        }

        val date = LocalDate.of(2026, 12, 24)
        assertEquals(DeletionResult.Scheduled(date), repository.requestDeletion(CURRENT))
        assertEquals(HttpMethod.Delete, method)
        assertEquals("""{"password":"$CURRENT"}""", sent)
        assertFalse(testSession.manager.signedIn.value)
        assertNull(testSession.persistent.readRefreshToken())
        assertEquals(SessionEndNotice.AccountDeletionScheduled(date), testSession.manager.consumeNotice())
    }

    @Test
    fun `critere - en cas d'erreur serveur ou de mot de passe faux, rien n'est enregistre et le compte reste actif`() = runTest {
        listOf(
            Triple(HttpStatusCode.Unauthorized, WRONG_PASSWORD_BODY, DeletionResult.WrongPassword),
            Triple(HttpStatusCode.InternalServerError, SERVER_BODY, DeletionResult.Failed(FailureReason.SERVER)),
            Triple(HttpStatusCode.ServiceUnavailable, SERVER_BODY, DeletionResult.Failed(FailureReason.SERVER)),
        ).forEach { (status, body, expected) ->
            val testSession = TestSession(remember = true)
            assertEquals(expected, repositoryAnswering(testSession) { json(status, body) }.requestDeletion(CURRENT))
            assertTrue(testSession.manager.signedIn.value)
            assertEquals("refresh-1", testSession.persistent.readRefreshToken())
            assertNull(testSession.manager.consumeNotice())
        }
    }

    @Test
    fun `hors ligne, le compte reste actif`() = runTest {
        val testSession = TestSession()
        val result = repositoryAnswering(testSession) { throw UnknownHostException("api") }.requestDeletion(CURRENT)
        assertEquals(DeletionResult.Failed(FailureReason.OFFLINE), result)
        assertTrue(testSession.manager.signedIn.value)
    }

    @Test
    fun `204 de l'API actuelle, sans date, n'est pas pris pour une demande enregistree`() = runTest {
        val testSession = TestSession()
        val result = repositoryAnswering(testSession) { respond("", HttpStatusCode.NoContent) }.requestDeletion(CURRENT)
        assertEquals(DeletionResult.Failed(FailureReason.SERVER), result)
        assertNotNull(testSession.manager.accessToken())
    }
}
