package com.example.emploigo.ui.company

import androidx.lifecycle.SavedStateHandle
import com.example.emploigo.R
import com.example.emploigo.data.CompanyRepository
import com.example.emploigo.data.FakeCompanyRepository
import com.example.emploigo.model.Company
import com.example.emploigo.navigation.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests du ViewModel de la fiche, avec le faux repository : ils tournent sur le PC, sans émulateur ni API.
 * Lancer : clic droit sur la classe → Run, ou `./gradlew :app:testDebugUnitTest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CompanyDetailViewModelTest {

    // viewModelScope tourne sur le thread principal Android, absent en test : on le remplace par
    // un dispatcher de test qui exécute les coroutines tout de suite.
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Crée le ViewModel comme le ferait la navigation, avec l'identifiant dans le SavedStateHandle. */
    private fun viewModel(companyId: String?, repository: CompanyRepository = FakeCompanyRepository()) =
        CompanyDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.COMPANY_ID_ARG to companyId)),
            repository = repository,
        )

    @Test
    fun `affiche l'entreprise selectionnee et pas une autre`() {
        val state = viewModel("3").state.value

        assertTrue(state is CompanyDetailState.Success)
        assertEquals("3", (state as CompanyDetailState.Success).company.id)
    }

    @Test
    fun `entreprise inconnue - message introuvable`() {
        assertEquals(
            CompanyDetailState.Error(R.string.company_detail_error_not_found),
            viewModel("999").state.value,
        )
    }

    @Test
    fun `identifiant absent - message introuvable sans planter`() {
        assertEquals(
            CompanyDetailState.Error(R.string.company_detail_error_not_found),
            viewModel(null).state.value,
        )
    }

    @Test
    fun `toggle favori - la fiche se met a jour et le favori est partage`() = runTest {
        val repository = FakeCompanyRepository()
        val vm = viewModel("2", repository)
        assertFalse((vm.state.value as CompanyDetailState.Success).company.isFavorite)

        vm.onIntent(CompanyDetailIntent.ToggleFavorite)
        advanceUntilIdle()

        assertTrue((vm.state.value as CompanyDetailState.Success).company.isFavorite)
        // Le même repository est vu par la carte / la liste : le favori y est aussi
        assertTrue(repository.companies.value.first { it.id == "2" }.isFavorite)
        // Une fiche rouverte (nouveau ViewModel) voit toujours le favori
        assertTrue((viewModel("2", repository).state.value as CompanyDetailState.Success).company.isFavorite)
    }

    @Test
    fun `erreur inattendue - message clair, puis Reessayer fonctionne`() {
        val repository = FailingOnceRepository(FakeCompanyRepository())
        val vm = viewModel("1", repository)
        assertEquals(CompanyDetailState.Error(R.string.company_detail_error_unexpected), vm.state.value)

        vm.onIntent(CompanyDetailIntent.Retry)

        assertTrue(vm.state.value is CompanyDetailState.Success)
    }

    @Test
    fun `echec du favori - la fiche reste affichee et un message est emis`() = runTest {
        val repository = FailingFavoriteRepository(FakeCompanyRepository())
        val vm = viewModel("1", repository)

        vm.onIntent(CompanyDetailIntent.ToggleFavorite)

        assertEquals(CompanyDetailEffect.ShowMessage(R.string.company_detail_error_favorite), vm.effects.first())
        assertTrue(vm.state.value is CompanyDetailState.Success)
    }

    /** Échoue au premier chargement, réussit ensuite. */
    private class FailingOnceRepository(private val delegate: CompanyRepository) : CompanyRepository {
        private var failed = false
        override val companies: StateFlow<List<Company>> = delegate.companies
        override suspend fun refreshCompanies() = delegate.refreshCompanies()
        override fun observeCompany(id: String): Flow<Company?> =
            if (!failed) {
                failed = true
                flow { throw IllegalStateException("panne simulée") }
            } else {
                delegate.observeCompany(id)
            }
        override suspend fun toggleFavorite(id: String) = delegate.toggleFavorite(id)
    }

    /** Tout fonctionne sauf le favori (`by delegate` : les autres fonctions sont celles du faux repository). */
    private class FailingFavoriteRepository(private val delegate: CompanyRepository) : CompanyRepository by delegate {
        override suspend fun toggleFavorite(id: String) = throw IllegalStateException("réseau indisponible")
    }
}
