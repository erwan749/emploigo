package com.example.emploigo.history

import com.example.emploigo.R
import com.example.emploigo.data.account.TestSession
import com.example.emploigo.data.account.json
import com.example.emploigo.data.history.HistoryApi
import com.example.emploigo.data.history.HistoryRepositoryImpl
import com.example.emploigo.data.remote.buildApiClient
import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.history.HistoryChangeResult
import com.example.emploigo.domain.history.HistoryEntry
import com.example.emploigo.domain.history.HistoryLoadResult
import com.example.emploigo.domain.history.HistoryPage
import com.example.emploigo.domain.history.HistoryPeriod
import com.example.emploigo.domain.history.HistoryRepository
import com.example.emploigo.domain.history.groupByPeriod
import com.example.emploigo.domain.history.periodOf
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.ui.history.HistoryEffect
import com.example.emploigo.ui.history.HistoryIntent
import com.example.emploigo.ui.history.HistoryViewModel
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.net.UnknownHostException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private val ZONE: ZoneId = ZoneId.of("Europe/Paris")

/** Mardi 15 décembre 2026, 14 h à Dijon. */
private val NOW: Instant = Instant.parse("2026-12-15T13:00:00Z")

private fun entry(siret: String, name: String, viewedAt: Instant = NOW) =
    HistoryEntry(siret, name, "IT_DIGITAL", "Dijon", viewedAt, 1)

// Corps réel de GET /api/history (src/modules/history de l'API).
private const val PAGE_BODY = """{"items":[
    {"establishment":{"siret":"11111111100011","name":"TechNova","sector":"IT_DIGITAL","commune":"Dijon","longitude":5.04,"latitude":47.32,
     "description":null,"imageUrl":null,"jobs":[],"distanceMeters":null},"lastViewedAt":"2026-12-15T12:30:00.000Z","views":3},
    {"establishment":{"siret":"22222222200022","name":"LogiPlus","sector":"TRANSPORT_LOGISTICS","commune":"Chenôve","longitude":null,"latitude":null,
     "description":null,"imageUrl":null,"jobs":[],"distanceMeters":null},"lastViewedAt":"2026-12-10T09:00:00+01:00","views":1}
  ],"page":0,"pageSize":50,"total":2}"""

class HistoryRepositoryImplTest {
    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HistoryRepository {
        val session = TestSession().manager
        return HistoryRepositoryImpl(HistoryApi(buildApiClient(MockEngine(handler)), session))
    }

    @Test
    fun `critere - la page arrive de la plus recente a la plus ancienne, avec le jeton`() = runTest {
        var bearer: String? = null
        var query: String? = null
        val result = repository { request ->
            bearer = request.headers["Authorization"]
            query = request.url.encodedQuery
            json(HttpStatusCode.OK, PAGE_BODY)
        }.page(0, 50)

        val page = (result as HistoryLoadResult.Loaded).page
        assertEquals(listOf("TechNova", "LogiPlus"), page.entries.map { it.name })
        assertEquals(Instant.parse("2026-12-10T08:00:00Z"), page.entries[1].lastViewedAt)
        assertEquals("Bearer access-1", bearer)
        assertEquals("page=0&pageSize=50", query)
    }

    @Test
    fun `critere - retirer une entreprise ou tout effacer`() = runTest {
        val calls = mutableListOf<String>()
        val repository = repository { request ->
            calls += "${request.method.value} ${request.url.encodedPath}"
            respond("", HttpStatusCode.NoContent)
        }
        assertEquals(HistoryChangeResult.Done, repository.remove("11111111100011"))
        assertEquals(HistoryChangeResult.Done, repository.clear())
        assertEquals(listOf("${HttpMethod.Delete.value} /api/history/11111111100011", "${HttpMethod.Delete.value} /api/history"), calls)
    }

    @Test
    fun `critere - echec de chargement, avec sa raison`() = runTest {
        assertEquals(HistoryLoadResult.Failed(FailureReason.OFFLINE), repository { throw UnknownHostException() }.page(0, 50))
        assertEquals(
            HistoryLoadResult.Failed(FailureReason.SERVER),
            repository { json(HttpStatusCode.InternalServerError, """{"code":"INTERNAL_ERROR","message":"Erreur"}""") }.page(0, 50),
        )
    }
}

class HistoryPeriodTest {
    @Test
    fun `rubriques - aujourd'hui, les 6 jours d'avant, plus ancien, a l'heure de Dijon`() {
        assertEquals(HistoryPeriod.TODAY, periodOf(Instant.parse("2026-12-14T23:30:00Z"), NOW, ZONE)) // 0 h 30 le 15
        assertEquals(HistoryPeriod.THIS_WEEK, periodOf(Instant.parse("2026-12-14T22:30:00Z"), NOW, ZONE)) // 23 h 30 le 14
        assertEquals(HistoryPeriod.THIS_WEEK, periodOf(Instant.parse("2026-12-09T12:00:00Z"), NOW, ZONE))
        assertEquals(HistoryPeriod.OLDER, periodOf(Instant.parse("2026-12-08T12:00:00Z"), NOW, ZONE))
    }

    @Test
    fun `critere - l'ordre recu est garde dans chaque rubrique, sans rubrique vide`() {
        val list = listOf(
            entry("1", "TechNova"),
            entry("2", "Boulangerie", NOW.minusSeconds(60)),
            entry("3", "AutoPro", Instant.parse("2026-11-01T10:00:00Z")),
        )
        val sections = groupByPeriod(list, NOW, ZONE)
        assertEquals(listOf(HistoryPeriod.TODAY, HistoryPeriod.OLDER), sections.map { it.first })
        assertEquals(listOf("TechNova", "Boulangerie"), sections[0].second.map { it.name })
    }
}

/** Faux repository : rend ce qu'on lui demande et note les appels. */
private class FakeHistoryRepository : HistoryRepository {
    var load: HistoryLoadResult = HistoryLoadResult.Loaded(HistoryPage(listOf(entry("1", "TechNova"), entry("2", "LogiPlus")), 0, 2))
    var change: HistoryChangeResult = HistoryChangeResult.Done
    val removed = mutableListOf<String>()
    var cleared = 0

    override suspend fun page(page: Int, pageSize: Int) = load
    override suspend fun remove(siret: String) = change.also { removed += siret }
    override suspend fun clear() = change.also { cleared++ }
}

class HistoryViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeHistoryRepository()
    private fun viewModel() = HistoryViewModel(repository, Clock.fixed(NOW, ZONE)).apply { onIntent(HistoryIntent.Refresh) }
    private val HistoryViewModel.names get() = state.value.sections.flatMap { it.second }.map { it.name }

    @Test
    fun `critere - les entreprises consultees, de la plus recente a la plus ancienne`() {
        val vm = viewModel()
        assertFalse(vm.state.value.loading)
        assertEquals(listOf("TechNova", "LogiPlus"), vm.names)
    }

    @Test
    fun `critere - rien consulte, un message clair`() {
        repository.load = HistoryLoadResult.Loaded(HistoryPage(emptyList(), 0, 0))
        val vm = viewModel()
        assertTrue(vm.state.value.isEmpty)
        assertNull(vm.state.value.failure)
    }

    @Test
    fun `critere - en touchant une entreprise, sa page s'ouvre`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onIntent(HistoryIntent.ItemClicked("2"))
        assertEquals(HistoryEffect.OpenEstablishment("2"), vm.effects.first())
    }

    @Test
    fun `ecran 23 - Voir tout l'historique ouvre l'ecran 24`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onIntent(HistoryIntent.SeeAllClicked)
        assertEquals(HistoryEffect.OpenFullHistory, vm.effects.first())
    }

    @Test
    fun `ecran 23 - la barre de recherche ouvre la recherche de la carte`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onIntent(HistoryIntent.SearchFieldClicked)
        assertEquals(HistoryEffect.OpenMapSearch, vm.effects.first())
    }

    @Test
    fun `ecran 23 - les entreprises dans l'ordre, toutes rubriques confondues`() {
        repository.load = HistoryLoadResult.Loaded(
            HistoryPage(listOf(entry("1", "TechNova"), entry("2", "AutoPro", Instant.parse("2026-11-01T10:00:00Z"))), 0, 2),
        )
        assertEquals(listOf("TechNova", "AutoPro"), viewModel().state.value.entries.map { it.name })
    }

    @Test
    fun `critere - au retour d'une page, l'entreprise reconsultee remonte en tete`() {
        val vm = viewModel()
        repository.load = HistoryLoadResult.Loaded(HistoryPage(listOf(entry("2", "LogiPlus"), entry("1", "TechNova")), 0, 2))
        vm.onIntent(HistoryIntent.Refresh)
        assertEquals(listOf("LogiPlus", "TechNova"), vm.names)
    }

    @Test
    fun `critere - retirer une entreprise de l'historique`() {
        val vm = viewModel()
        vm.onIntent(HistoryIntent.RemoveClicked("1"))
        assertEquals(listOf("LogiPlus"), vm.names)
        assertEquals(listOf("1"), repository.removed)
    }

    @Test
    fun `retrait refuse par l'API, l'entreprise revient et un message le dit`() = runTest(main.dispatcher) {
        val vm = viewModel()
        repository.change = HistoryChangeResult.Failed(FailureReason.OFFLINE)
        vm.onIntent(HistoryIntent.RemoveClicked("1"))
        assertEquals(listOf("TechNova", "LogiPlus"), vm.names)
        assertEquals(HistoryEffect.ShowMessage(R.string.history_error_remove), vm.effects.first())
    }

    @Test
    fun `critere - tout effacer seulement apres confirmation`() {
        val vm = viewModel()
        vm.onIntent(HistoryIntent.ClearClicked)
        assertTrue(vm.state.value.confirmClear)
        assertEquals(0, repository.cleared)

        vm.onIntent(HistoryIntent.ClearDismissed)
        assertFalse(vm.state.value.confirmClear)
        assertEquals("annuler n'efface rien", listOf("TechNova", "LogiPlus"), vm.names)

        vm.onIntent(HistoryIntent.ClearClicked)
        vm.onIntent(HistoryIntent.ClearConfirmed)
        assertEquals(1, repository.cleared)
        assertTrue(vm.state.value.isEmpty)
        assertFalse(vm.state.value.confirmClear)
    }

    @Test
    fun `critere - echec du chargement, un message d'erreur et non une liste vide`() {
        repository.load = HistoryLoadResult.Failed(FailureReason.SERVER)
        val vm = viewModel()
        assertEquals(FailureReason.SERVER, vm.state.value.failure)
        assertFalse(vm.state.value.isEmpty)

        repository.load = HistoryLoadResult.Loaded(HistoryPage(listOf(entry("1", "TechNova")), 0, 1))
        vm.onIntent(HistoryIntent.Retry)
        assertNull(vm.state.value.failure)
        assertEquals(listOf("TechNova"), vm.names)
    }
}
