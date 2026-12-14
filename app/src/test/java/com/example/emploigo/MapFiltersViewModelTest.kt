package com.example.emploigo

import com.example.emploigo.data.FavoriteChange
import com.example.emploigo.data.MapSource
import com.example.emploigo.data.filters.FiltersStore
import com.example.emploigo.data.filters.MemoryFiltersStore
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.EstablishmentName
import com.example.emploigo.data.model.EstablishmentPage
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.ui.map.ActiveFilter
import com.example.emploigo.ui.map.MapIntent
import com.example.emploigo.ui.map.MapViewModel
import com.example.emploigo.ui.map.active
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import java.io.IOException

/** US #33 : un test par critère d'acceptation des filtres de la carte. */
@OptIn(ExperimentalCoroutinesApi::class)
class MapFiltersViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val zone = BoundingBox(west = 5.0, south = 47.3, east = 5.1, north = 47.4)
    private val health = EstablishmentPoint("1", 5.04, 47.32, "HEALTH")
    private val baker = "Boulanger / Boulangère"

    /** Faux dépôt : garde les filtres reçus, renvoie les points qu'on lui donne. */
    private class FakeSource : MapSource {
        var points: List<EstablishmentPoint> = emptyList()
        val pointCalls = mutableListOf<MapFilters>()
        val pageCalls = mutableListOf<MapFilters>()
        var suggestions: Result<List<String>> = Result.success(emptyList())
        val suggestionCalls = mutableListOf<String>()

        override val favorites = MutableStateFlow<Set<String>>(emptySet())
        override val favoriteChanges = MutableSharedFlow<FavoriteChange>()
        override suspend fun points(box: BoundingBox, filters: MapFilters): Result<List<EstablishmentPoint>> {
            pointCalls += filters
            return Result.success(points)
        }
        override suspend fun names(sirets: List<String>): Result<List<EstablishmentName>> = Result.success(emptyList())
        override suspend fun page(box: BoundingBox, page: Int, pageSize: Int, filters: MapFilters): Result<EstablishmentPage> {
            pageCalls += filters
            return Result.success(EstablishmentPage(emptyList(), page, 0))
        }
        override suspend fun suggestJobs(text: String): Result<List<String>> {
            suggestionCalls += text
            return suggestions
        }
        override suspend fun detail(siret: String): Result<EstablishmentDetail> = Result.failure(IOException())
        override suspend fun setFavorite(siret: String, favorite: Boolean) = Result.success(favorite)
        override suspend fun loadFavorites(): Result<List<EstablishmentSummary>> = Result.success(emptyList())
    }

    private lateinit var source: FakeSource
    private lateinit var store: MemoryFiltersStore

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        source = FakeSource().apply { points = listOf(health) }
        store = MemoryFiltersStore()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(filters: FiltersStore = store) = MapViewModel(source, filters).also {
        it.onIntent(MapIntent.CameraChanged(Position(5.05, 47.35), 12.0, 0.0, zone))
    }

    private fun MapViewModel.apply(vararg intents: MapIntent) = intents.forEach(::onIntent)

    @Test
    fun `sélection - plusieurs secteurs et métiers choisis filtrent la carte`() {
        val vm = viewModel()
        vm.apply(
            MapIntent.FiltersClicked,
            MapIntent.FilterSectorToggled("HEALTH"),
            MapIntent.FilterSectorToggled("FOOD"),
            MapIntent.FilterJobToggled(baker),
            MapIntent.FiltersApplied,
        )
        val expected = MapFilters(setOf("HEALTH", "FOOD"), setOf(baker))
        assertEquals(expected, vm.state.value.filters)
        assertEquals(expected, source.pointCalls.last())
        assertNull(vm.state.value.filterSheet)
    }

    @Test
    fun `combinaison - secteur et métier partent ensemble dans le même appel`() {
        val vm = viewModel()
        vm.apply(MapIntent.ListPositionChanged(com.example.emploigo.ui.map.SheetPosition.HALF))
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterSectorToggled("FOOD"), MapIntent.FilterJobToggled(baker), MapIntent.FiltersApplied)
        val both = MapFilters(setOf("FOOD"), setOf(baker))
        assertEquals(both, source.pointCalls.last())
        assertEquals(both, source.pageCalls.last())
    }

    @Test
    fun `retrait - une pastille retire ce filtre seul et la carte se recharge tout de suite`() {
        store.save(MapFilters(setOf("HEALTH"), setOf(baker)))
        val vm = viewModel()
        vm.onIntent(MapIntent.ActiveFilterRemoved(ActiveFilter.Sector("HEALTH")))
        assertEquals(MapFilters(jobs = setOf(baker)), vm.state.value.filters)
        assertEquals(MapFilters(jobs = setOf(baker)), source.pointCalls.last())
    }

    @Test
    fun `réinitialisation - tous les filtres partent d'un geste`() {
        store.save(MapFilters(setOf("HEALTH"), setOf(baker)))
        val vm = viewModel()
        vm.onIntent(MapIntent.AllFiltersCleared)
        assertTrue(vm.state.value.filters.isEmpty)
        assertEquals(MapFilters(), source.pointCalls.last())
        assertTrue(store.read().isEmpty)
    }

    @Test
    fun `réinitialiser dans l'écran 14 vide les choix sans rien appliquer avant Appliquer`() {
        store.save(MapFilters(setOf("HEALTH")))
        val vm = viewModel()
        vm.apply(MapIntent.FiltersClicked, MapIntent.FiltersResetClicked)
        assertTrue(vm.state.value.filterSheet!!.draft.isEmpty)
        assertEquals(setOf("HEALTH"), vm.state.value.filters.sectors)
        vm.onIntent(MapIntent.FiltersApplied)
        assertTrue(vm.state.value.filters.isEmpty)
    }

    @Test
    fun `fermer l'écran 14 abandonne les choix non appliqués`() {
        val vm = viewModel()
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterSectorToggled("HEALTH"), MapIntent.FiltersDismissed)
        assertTrue(vm.state.value.filters.isEmpty)
        assertNull(vm.state.value.filterSheet)
    }

    @Test
    fun `visibilité - le compteur et les pastilles montrent les filtres actifs`() {
        store.save(MapFilters(setOf("HEALTH", "AGRICULTURE"), setOf(baker)))
        val filters = viewModel().state.value.filters
        assertEquals(3, filters.count)
        assertEquals(
            listOf(ActiveFilter.Sector("AGRICULTURE"), ActiveFilter.Sector("HEALTH"), ActiveFilter.Job(baker)),
            filters.active(),
        )
    }

    @Test
    fun `aucun résultat - message seulement si des filtres sont actifs et qu'aucune entreprise ne correspond`() {
        source.points = emptyList()
        assertFalse(viewModel().state.value.noFilterResult)
        store.save(MapFilters(setOf("HEALTH")))
        val vm = viewModel()
        assertTrue(vm.state.value.noFilterResult)
        source.points = listOf(health)
        vm.onIntent(MapIntent.AllFiltersCleared)
        assertFalse(vm.state.value.noFilterResult)
    }

    @Test
    fun `persistance - les filtres appliqués sont retrouvés au prochain lancement`() {
        viewModel().apply(MapIntent.FiltersClicked, MapIntent.FilterSectorToggled("HEALTH"), MapIntent.FiltersApplied)
        val reopened = viewModel()
        assertEquals(setOf("HEALTH"), reopened.state.value.filters.sectors)
        assertEquals(MapFilters(setOf("HEALTH")), source.pointCalls.last())
    }

    @Test
    fun `confidentialité - les filtres ne vont qu'à la demande des entreprises, rien d'autre`() {
        val vm = viewModel()
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterSectorToggled("HEALTH"), MapIntent.FiltersApplied)
        // Seuls points et page reçoivent les filtres ; aucun appel ne les enregistre côté API.
        assertEquals(MapFilters(setOf("HEALTH")), store.read())
        assertTrue(source.pointCalls.isNotEmpty())
    }

    @Test
    fun `erreurs - des filtres illisibles laissent la carte afficher toutes les entreprises`() {
        val broken = object : FiltersStore {
            override fun read(): MapFilters = throw IllegalStateException("fichier abîmé")
            override fun save(filters: MapFilters) = throw IllegalStateException("disque plein")
        }
        val vm = viewModel(broken)
        assertTrue(vm.state.value.filters.isEmpty)
        assertEquals(MapFilters(), source.pointCalls.last())
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterSectorToggled("HEALTH"), MapIntent.FiltersApplied)
        assertEquals(setOf("HEALTH"), vm.state.value.filters.sectors)
    }

    @Test
    fun `métiers proposés une fois la frappe arrêtée, et jamais sous 2 lettres`() = runTest(dispatcher) {
        source.suggestions = Result.success(listOf(baker, "Boucher / Bouchère"))
        val vm = viewModel()
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterJobQueryChanged("b"))
        assertTrue(source.suggestionCalls.isEmpty())
        vm.onIntent(MapIntent.FilterJobQueryChanged("bo"))
        vm.onIntent(MapIntent.FilterJobQueryChanged("bou"))
        advanceTimeBy(400)
        assertEquals(listOf("bou"), source.suggestionCalls)
        assertEquals(listOf(baker, "Boucher / Bouchère"), vm.state.value.filterSheet!!.suggestions)
    }

    @Test
    fun `sans connexion, la recherche de métiers échoue sans bloquer l'écran 14`() = runTest(dispatcher) {
        source.suggestions = Result.failure(IOException())
        val vm = viewModel()
        vm.apply(MapIntent.FiltersClicked, MapIntent.FilterJobQueryChanged("bou"))
        advanceTimeBy(400)
        val sheet = vm.state.value.filterSheet!!
        assertTrue(sheet.suggestionsFailed)
        assertFalse(sheet.suggestionsLoading)
        vm.onIntent(MapIntent.FilterSectorToggled("HEALTH"))
        assertEquals(setOf("HEALTH"), vm.state.value.filterSheet!!.draft.sectors)
    }

}
