package com.example.emploigo

import androidx.lifecycle.SavedStateHandle
import com.example.emploigo.data.EstablishmentSource
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.ui.establishment.EstablishmentEffect
import com.example.emploigo.ui.establishment.EstablishmentIntent
import com.example.emploigo.ui.establishment.EstablishmentViewModel
import com.example.emploigo.ui.establishment.formatDistance
import com.example.emploigo.ui.establishment.walkMinutes
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Fiche entreprise (tâche #65) : chargement, erreurs, favori, distance. */
@OptIn(ExperimentalCoroutinesApi::class)
class EstablishmentViewModelTest {
    private val detail = EstablishmentDetail(
        siret = "99900000300013", name = "Code et Cafe", sector = "IT_DIGITAL", activity = null,
        address = "20 Boulevard de la Tremouille", commune = "Dijon", longitude = 5.0410, latitude = 47.3270,
        description = null, imageUrl = null, contactUrl = "https://example.org/recrutement", jobs = emptyList(),
        headcount = null, nearestStop = null, rating = null, isFavorite = false,
    )

    /** Faux accès aux données : réponses programmées, et appels comptés. */
    private class FakeSource(
        var detailResult: Result<EstablishmentDetail>,
        var favoriteResult: Result<Boolean>? = null,
    ) : EstablishmentSource {
        val requested = mutableListOf<String>()
        val favoriteCalls = mutableListOf<Boolean>()
        /** Si défini, l'appel favori attend ce signal : on peut toucher le cœur pendant l'envoi. */
        var favoriteGate: CompletableDeferred<Unit>? = null

        override suspend fun detail(siret: String): Result<EstablishmentDetail> {
            requested += siret
            return detailResult
        }

        override suspend fun setFavorite(siret: String, favorite: Boolean): Result<Boolean> {
            favoriteCalls += favorite
            favoriteGate?.await()
            return favoriteResult ?: Result.success(favorite)
        }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(source: FakeSource, lat: String? = null, lng: String? = null) = EstablishmentViewModel(
        SavedStateHandle(buildMap {
            put(EstablishmentViewModel.ARG_SIRET, "99900000300013")
            lat?.let { put(EstablishmentViewModel.ARG_LATITUDE, it) }
            lng?.let { put(EstablishmentViewModel.ARG_LONGITUDE, it) }
        }),
        source,
    )

    @Test
    fun `charge la fiche de l entreprise demandee`() {
        val source = FakeSource(Result.success(detail))
        val state = viewModel(source).state.value
        assertEquals(listOf("99900000300013"), source.requested)
        assertEquals("Code et Cafe", state.detail?.name)
        assertFalse(state.loading)
        assertNull(state.failure)
        assertNull("sans position partagée, pas de distance", state.distanceMeters)
    }

    @Test
    fun `un echec reseau affiche l erreur, Reessayer recharge`() {
        val source = FakeSource(Result.failure(IOException("hors ligne")))
        val vm = viewModel(source)
        assertEquals(LoadFailure.OFFLINE, vm.state.value.failure)
        assertNull(vm.state.value.detail)

        source.detailResult = Result.success(detail)
        vm.onIntent(EstablishmentIntent.Retry)
        assertNull(vm.state.value.failure)
        assertEquals("Code et Cafe", vm.state.value.detail?.name)
    }

    @Test
    fun `un delai depasse est distingue`() {
        val vm = viewModel(FakeSource(Result.failure(HttpRequestTimeoutException("url", 10_000))))
        assertEquals(LoadFailure.TIMEOUT, vm.state.value.failure)
    }

    @Test
    fun `le favori change tout de suite et suit la reponse de l API`() {
        val source = FakeSource(Result.success(detail))
        val vm = viewModel(source)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        assertTrue(vm.state.value.isFavorite)
        assertEquals(listOf(true), source.favoriteCalls)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        assertFalse(vm.state.value.isFavorite)
        assertEquals(listOf(true, false), source.favoriteCalls)
    }

    @Test
    fun `un double toucher pendant l envoi ne cree pas de doublon`() {
        val source = FakeSource(Result.success(detail)).apply { favoriteGate = CompletableDeferred() }
        val vm = viewModel(source)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        assertEquals(listOf(true), source.favoriteCalls)
        assertTrue(vm.state.value.favoritePending)
        source.favoriteGate!!.complete(Unit)
        assertFalse(vm.state.value.favoritePending)
        assertTrue(vm.state.value.isFavorite)
    }

    @Test
    fun `si l API refuse, le coeur revient en arriere avec un message`() = runTest {
        val source = FakeSource(Result.success(detail), favoriteResult = Result.failure(IOException()))
        val vm = viewModel(source)
        vm.onIntent(EstablishmentIntent.ToggleFavorite)
        assertFalse(vm.state.value.isFavorite)
        assertFalse(vm.state.value.favoritePending)
        assertEquals(EstablishmentEffect.ShowMessage(R.string.establishment_favorite_error), vm.effects.first())
    }

    @Test
    fun `contacter ouvre la page de l entreprise`() = runTest {
        val vm = viewModel(FakeSource(Result.success(detail)))
        vm.onIntent(EstablishmentIntent.ContactClicked)
        assertEquals(EstablishmentEffect.OpenUrl("https://example.org/recrutement"), vm.effects.first())
    }

    @Test
    fun `la distance est calculee seulement avec la position du jeune`() {
        // Place François Rude → 20 boulevard de la Trémouille : environ 500 m.
        val vm = viewModel(FakeSource(Result.success(detail)), lat = "47.3225", lng = "5.0410")
        val meters = vm.state.value.distanceMeters!!
        assertTrue("distance $meters m", meters in 490..510)
    }

    @Test
    fun `distance et temps de marche lisibles`() {
        assertEquals("480 m", formatDistance(480))
        assertEquals("1,3 km", formatDistance(1250))
        assertEquals(7, walkMinutes(500))
        assertEquals(1, walkMinutes(10))
    }
}
