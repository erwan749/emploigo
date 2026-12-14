package com.example.emploigo

import androidx.lifecycle.SavedStateHandle
import com.example.emploigo.data.FavoritesSource
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.ui.logbook.FavoritesEffect
import com.example.emploigo.ui.logbook.FavoritesIntent
import com.example.emploigo.ui.logbook.FavoritesViewModel
import com.example.emploigo.ui.logbook.LogbookViewModel
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

/** Carnet de bord (écran 15) et Mes favoris (écran 17). */
@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    private val techNova = EstablishmentSummary("1", "TechNova", "IT_DIGITAL", "Dijon", longitude = 5.0410, latitude = 47.3270)
    private val autoPro = EstablishmentSummary("2", "AutoPro", "AUTOMOTIVE", "Dijon", longitude = null, latitude = null)

    /** Faux dépôt : même comportement que le vrai (cœur changé tout de suite, retour arrière si refus). */
    private class FakeSource(var loadResult: Result<List<EstablishmentSummary>>) : FavoritesSource {
        override val favorites = MutableStateFlow<Set<String>>(emptySet())
        var refuse = false
        var gate: CompletableDeferred<Unit>? = null
        val calls = mutableListOf<Pair<String, Boolean>>()

        override suspend fun loadFavorites(): Result<List<EstablishmentSummary>> {
            loadResult.onSuccess { list -> favorites.value = list.map { it.siret }.toSet() }
            return loadResult
        }

        override suspend fun setFavorite(siret: String, favorite: Boolean): Result<Boolean> {
            calls += siret to favorite
            val before = siret in favorites.value
            favorites.value = if (favorite) favorites.value + siret else favorites.value - siret
            gate?.await()
            if (refuse) {
                favorites.value = if (before) favorites.value + siret else favorites.value - siret
                return Result.failure(IOException("refus"))
            }
            return Result.success(favorite)
        }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun favorites(source: FakeSource, lat: String? = null, lng: String? = null) = FavoritesViewModel(
        SavedStateHandle(buildMap {
            lat?.let { put(FavoritesViewModel.ARG_LATITUDE, it) }
            lng?.let { put(FavoritesViewModel.ARG_LONGITUDE, it) }
        }),
        source,
    )

    @Test
    fun `affiche les favoris et leur nombre`() {
        val vm = favorites(FakeSource(Result.success(listOf(techNova, autoPro))))
        val state = vm.state.value
        assertFalse(state.loading)
        assertEquals(listOf("1", "2"), state.items.map { it.siret })
        assertEquals(2, state.count)
    }

    @Test
    fun `calcule la distance seulement avec la position et des coordonnées`() {
        val vm = favorites(FakeSource(Result.success(listOf(techNova, autoPro))), lat = "47.3220", lng = "5.0410")
        assertEquals(556, vm.state.value.distances["1"])
        assertNull(vm.state.value.distances["2"])
        assertTrue(favorites(FakeSource(Result.success(listOf(techNova)))).state.value.distances.isEmpty())
    }

    @Test
    fun `un cœur retiré garde la ligne mais baisse le nombre`() {
        val vm = favorites(FakeSource(Result.success(listOf(techNova, autoPro))))
        vm.onIntent(FavoritesIntent.FavoriteToggled("1"))
        assertEquals(2, vm.state.value.items.size)
        assertFalse("1" in vm.state.value.favorites)
        assertEquals(1, vm.state.value.count)
    }

    @Test
    fun `un refus de l'API remet le cœur et affiche un message`() = runTest {
        val source = FakeSource(Result.success(listOf(techNova))).apply { refuse = true }
        val vm = favorites(source)
        vm.onIntent(FavoritesIntent.FavoriteToggled("1"))
        assertTrue("1" in vm.state.value.favorites)
        assertEquals(FavoritesEffect.ShowMessage(R.string.establishment_favorite_error), vm.effects.first())
    }

    @Test
    fun `un second toucher pendant l'envoi est ignoré`() {
        val source = FakeSource(Result.success(listOf(techNova))).apply { gate = CompletableDeferred() }
        val vm = favorites(source)
        vm.onIntent(FavoritesIntent.FavoriteToggled("1"))
        vm.onIntent(FavoritesIntent.FavoriteToggled("1"))
        source.gate?.complete(Unit)
        assertEquals(listOf("1" to false), source.calls)
    }

    @Test
    fun `un échec de chargement se rattrape avec Réessayer`() {
        val source = FakeSource(Result.failure(HttpRequestTimeoutException("url", 10_000)))
        val vm = favorites(source)
        assertEquals(LoadFailure.TIMEOUT, vm.state.value.failure)
        source.loadResult = Result.success(listOf(techNova))
        vm.onIntent(FavoritesIntent.Retry)
        assertNull(vm.state.value.failure)
        assertEquals(1, vm.state.value.items.size)
    }

    @Test
    fun `toucher une ligne ouvre la fiche`() = runTest {
        val vm = favorites(FakeSource(Result.success(listOf(techNova))))
        vm.onIntent(FavoritesIntent.ItemClicked("1"))
        assertEquals(FavoritesEffect.OpenEstablishment("1"), vm.effects.first())
    }

    @Test
    fun `le carnet ne garde que les favoris encore cochés`() {
        val source = FakeSource(Result.success(listOf(techNova, autoPro)))
        val vm = LogbookViewModel(source)
        assertEquals(2, vm.state.value.favorites.size)
        source.favorites.value = setOf("2")
        assertEquals(listOf("AutoPro"), vm.state.value.favorites.map { it.name })
    }

    @Test
    fun `le carnet signale un échec de chargement`() {
        val vm = LogbookViewModel(FakeSource(Result.failure(IOException("hors ligne"))))
        assertEquals(LoadFailure.OFFLINE, vm.state.value.failure)
        assertFalse(vm.state.value.loading)
    }
}
