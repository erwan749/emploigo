package com.example.emploigo

import com.example.emploigo.data.auth.AuthApi
import com.example.emploigo.data.auth.AuthRepository
import com.example.emploigo.data.session.MemorySessionStore
import com.example.emploigo.data.session.SessionManager
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.login.LoginEffect
import com.example.emploigo.ui.login.LoginIntent
import com.example.emploigo.ui.login.LoginViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * US #75 : un test par critère d'acceptation de la connexion. Le vrai code (ViewModel, dépôt,
 * session, appels HTTP) tourne contre une API simulée : seules les réponses du serveur sont fausses.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val calls = mutableListOf<Pair<String, String>>()
    private var loginReply: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { ok(SESSION) }
    private val store = MemorySessionStore()

    // Le faux serveur répond sur le répartiteur du test : tout se déroule dans l'ordre, sans attente réelle.
    private val http = HttpClient(MockEngine) {
        engine { dispatcher = this@LoginTest.dispatcher; addHandler { request ->
        calls += request.url.encodedPath to ((request.body as? TextContent)?.text ?: "")
        when (request.url.encodedPath) {
            "/api/auth/login" -> loginReply(request)
            "/api/auth/refresh" -> ok(SESSION.replace("access-1", "access-2").replace("refresh-1", "refresh-2"))
            "/api/auth/logout" -> respond("", HttpStatusCode.NoContent)
            else -> error("Appel inattendu ${request.url}")
        }
        } }
        expectSuccess = true
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
    private val api = AuthApi(http)
    private val session = SessionManager(store, api)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Saisit l'identifiant et le mot de passe, coche (ou non) « Se souvenir de moi », valide. */
    private fun login(identifier: String, remember: Boolean = true, block: suspend (LoginViewModel, List<LoginEffect>) -> Unit) =
        runTest(dispatcher) {
            val vm = LoginViewModel(AuthRepository(api, session))
            val effects = mutableListOf<LoginEffect>()
            val job = launch { vm.effects.collect { effects += it } }
            vm.onIntent(LoginIntent.IdentifierChanged(identifier))
            vm.onIntent(LoginIntent.PasswordChanged("MotDePasse!2026"))
            vm.onIntent(LoginIntent.RememberChanged(remember))
            vm.onIntent(LoginIntent.Submit)
            block(vm, effects)
            job.cancel()
        }

    @Test
    fun `connexion par e-mail - l'identifiant part tel quel, sans espaces, et ouvre l'accueil`() = login("  neo@example.com ") { _, effects ->
        assertEquals(listOf(LoginEffect.GoToMap), effects)
        assertTrue(calls.single().second.contains("\"identifier\":\"neo@example.com\""))
    }

    @Test
    fun `connexion par pseudo - même parcours`() = login("Neo") { _, effects ->
        assertEquals(listOf(LoginEffect.GoToMap), effects)
        assertTrue(calls.single().second.contains("\"identifier\":\"Neo\""))
        assertTrue(session.signedIn.value)
    }

    @Test
    fun `arrivée sur l'accueil - la session est ouverte`() = login("Neo") { _, _ ->
        assertTrue(session.signedIn.value)
    }

    @Test
    fun `mauvais identifiants - un seul message, que le compte existe ou non`() {
        loginReply = { error(401, "INVALID_CREDENTIALS") }
        login("inconnu@example.com") { vm, effects ->
            assertEquals(AuthMessage(R.string.login_error_credentials), vm.state.value.error)
            assertTrue(effects.isEmpty())
            assertFalse(session.signedIn.value)
        }
    }

    @Test
    fun `trop de tentatives - message d'attente`() {
        loginReply = { error(429, "TOO_MANY_REQUESTS") }
        login("Neo") { vm, _ -> assertEquals(AuthMessage(R.string.auth_error_rate_limited), vm.state.value.error) }
    }

    @Test
    fun `erreur serveur - message, et les champs restent remplis`() {
        loginReply = { respond("oops", HttpStatusCode.InternalServerError) }
        login("Neo") { vm, _ ->
            assertEquals(AuthMessage(R.string.auth_error_server), vm.state.value.error)
            assertEquals("Neo", vm.state.value.identifier)
            assertEquals("MotDePasse!2026", vm.state.value.password)
            assertFalse(vm.state.value.loading)
        }
    }

    @Test
    fun `pas de réseau - message, et les champs restent remplis`() {
        loginReply = { throw IOException("hors ligne") }
        login("Neo") { vm, _ ->
            assertEquals(AuthMessage(R.string.auth_error_offline), vm.state.value.error)
            assertEquals("Neo", vm.state.value.identifier)
            assertEquals("MotDePasse!2026", vm.state.value.password)
        }
    }

    @Test
    fun `réouverture de l'app - la session reste valide et se renouvelle`() = login("Neo", remember = true) { _, _ ->
        // Nouvelle « ouverture » : un SessionManager neuf relit le même stockage de l'appareil.
        val reopened = SessionManager(store, api)
        assertTrue(reopened.signedIn.value)
        assertEquals("access-2", reopened.accessToken())
        assertEquals("refresh-2", store.readRefreshToken())
    }

    @Test
    fun `sans se souvenir de moi - rien n'est gardé sur l'appareil`() = login("Neo", remember = false) { _, _ ->
        assertTrue(session.signedIn.value)
        assertNull(store.readRefreshToken())
        assertFalse(SessionManager(store, api).signedIn.value)
    }

    @Test
    fun `déconnexion - la session est effacée de l'appareil et révoquée côté serveur`() = login("Neo") { _, _ ->
        session.logout()
        assertFalse(session.signedIn.value)
        assertNull(store.readRefreshToken())
        assertEquals("/api/auth/logout", calls.last().first)
        assertTrue(calls.last().second.contains("refresh-1"))
    }

    @Test
    fun `champs vides - aucun appel, les erreurs de saisie s'affichent`() = runTest(dispatcher) {
        val vm = LoginViewModel(AuthRepository(api, session))
        vm.onIntent(LoginIntent.Submit)
        assertTrue(calls.isEmpty())
        assertTrue(vm.state.value.identifierMissing)
        assertTrue(vm.state.value.passwordMissing)
    }

    private fun MockRequestHandleScope.ok(json: String) =
        respond(json, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun MockRequestHandleScope.error(status: Int, code: String) = respond(
        """{"code":"$code","message":"x"}""",
        HttpStatusCode.fromValue(status),
        headersOf(HttpHeaders.ContentType, "application/json"),
    )

    private companion object {
        const val SESSION = """{"accessToken":"access-1","refreshToken":"refresh-1","expiresIn":900,
            "account":{"accountId":"a1","email":"neo@example.com","username":"Neo","avatar":"AVATAR_1"}}"""
    }
}
