package com.example.emploigo.search

import com.example.emploigo.domain.account.FailureReason
import com.example.emploigo.domain.search.CompanyResult
import com.example.emploigo.domain.search.CompanySearch
import com.example.emploigo.domain.search.CompanySearchResult
import com.example.emploigo.fakes.MainDispatcherRule
import com.example.emploigo.ui.search.SearchEffect
import com.example.emploigo.ui.search.SearchIntent
import com.example.emploigo.ui.search.SearchViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private fun company(siret: String, name: String) = CompanyResult(siret, name, "FOOD", "Dijon")

/** Faux moteur : note les textes cherchés et rend la réponse prévue. */
private class FakeSearch : CompanySearch {
    val queries = mutableListOf<String>()
    var answer: CompanySearchResult = CompanySearchResult.Found(listOf(company("1", "Boulangerie de la Gare")), 1)
    override suspend fun search(text: String) = answer.also { queries += text }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val search = FakeSearch()

    @Test
    fun `taper un nom cherche les entreprises une fois la saisie finie`() = runTest(main.dispatcher) {
        val vm = SearchViewModel(search)
        "boul".forEachIndexed { i, _ -> vm.onIntent(SearchIntent.QueryChanged("boul".take(i + 1))) }
        assertTrue(vm.state.value.searching)
        assertTrue(search.queries.isEmpty())

        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        runCurrent()
        assertEquals("une seule recherche, avec le dernier texte", listOf("boul"), search.queries)
        assertEquals(listOf("Boulangerie de la Gare"), vm.state.value.results?.map { it.name })
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun `la touche Rechercher lance tout de suite`() = runTest(main.dispatcher) {
        val vm = SearchViewModel(search)
        vm.onIntent(SearchIntent.QueryChanged(" Garage "))
        vm.onIntent(SearchIntent.Submit)
        runCurrent()
        assertEquals(listOf("Garage"), search.queries)
    }

    @Test
    fun `aucun resultat, un message clair`() = runTest(main.dispatcher) {
        search.answer = CompanySearchResult.Found(emptyList(), 0)
        val vm = SearchViewModel(search)
        vm.onIntent(SearchIntent.QueryChanged("zzz"))
        vm.onIntent(SearchIntent.Submit)
        runCurrent()
        assertTrue(vm.state.value.noResult)
    }

    @Test
    fun `echec, un message d'erreur et Reessayer relance`() = runTest(main.dispatcher) {
        search.answer = CompanySearchResult.Failed(FailureReason.OFFLINE)
        val vm = SearchViewModel(search)
        vm.onIntent(SearchIntent.QueryChanged("boul"))
        vm.onIntent(SearchIntent.Submit)
        runCurrent()
        assertEquals(FailureReason.OFFLINE, vm.state.value.failure)
        assertFalse(vm.state.value.noResult)

        search.answer = CompanySearchResult.Found(listOf(company("1", "Boulangerie de la Gare")), 1)
        vm.onIntent(SearchIntent.Retry)
        runCurrent()
        assertNull(vm.state.value.failure)
        assertEquals(1, vm.state.value.results?.size)
    }

    @Test
    fun `effacer la saisie revient aux recherches recentes`() = runTest(main.dispatcher) {
        val vm = SearchViewModel(search)
        vm.onIntent(SearchIntent.QueryChanged("boul"))
        vm.onIntent(SearchIntent.QueryCleared)
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        runCurrent()
        assertFalse(vm.state.value.searching)
        assertNull(vm.state.value.results)
        assertTrue("la recherche en attente est annulee", search.queries.isEmpty())
    }

    @Test
    fun `toucher une entreprise trouvee ouvre sa page`() = runTest(main.dispatcher) {
        val vm = SearchViewModel(search)
        vm.onIntent(SearchIntent.ResultClicked("1"))
        assertEquals(SearchEffect.OpenEstablishment("1"), vm.effects.first())
    }
}
