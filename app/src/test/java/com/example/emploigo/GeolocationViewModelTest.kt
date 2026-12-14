package com.example.emploigo

import com.example.emploigo.data.filters.MemoryFiltersStore
import com.example.emploigo.ui.map.MapEffect
import com.example.emploigo.ui.map.MapIntent
import com.example.emploigo.ui.map.MapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import com.example.emploigo.R
import com.example.emploigo.data.model.EstablishmentPoint

/** US #38 : un test par critère d'acceptation de la géolocalisation. */
@OptIn(ExperimentalCoroutinesApi::class)
class GeolocationViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val zone = BoundingBox(west = 5.0, south = 47.3, east = 5.1, north = 47.4)
    private lateinit var source: MapFiltersViewModelTest.FakeSource

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        source = MapFiltersViewModelTest.FakeSource().apply { points = listOf(EstablishmentPoint("1", 5.04, 47.32, "HEALTH")) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = MapViewModel(source, MemoryFiltersStore())

    /** Lance le test en récupérant les effets envoyés à la vue. */
    private fun withEffects(block: (MapViewModel, List<MapEffect>) -> Unit) = runTest(dispatcher) {
        val vm = viewModel()
        val effects = mutableListOf<MapEffect>()
        val job = launch { vm.effects.collect { effects += it } }
        block(vm, effects)
        job.cancel()
    }

    @Test
    fun `activation - le bouton active la géolocalisation et centre la carte sur le jeune`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = false))
        vm.onIntent(MapIntent.LocationPermissionResult(granted = true))
        assertTrue(vm.state.value.geolocationOn)
        assertEquals(MapEffect.CenterOnUser, effects.last())
    }

    @Test
    fun `activation avec la permission déjà donnée - centre tout de suite, sans redemander`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.GeolocationToggled) // déjà activée au départ : on la coupe
        vm.onIntent(MapIntent.GeolocationToggled)
        assertTrue(vm.state.value.geolocationOn)
        assertEquals(MapEffect.CenterOnUser, effects.last())
        assertFalse(MapEffect.RequestLocationPermission in effects)
    }

    @Test
    fun `désactivation - le point disparaît`() {
        val vm = viewModel()
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.GeolocationToggled)
        assertFalse(vm.state.value.geolocationOn)
    }

    @Test
    fun `cohérence - le choix du jeune n'est pas écrasé, et sans permission le bouton est désactivé`() {
        val vm = viewModel()
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.GeolocationToggled)
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true)) // retour sur l'écran
        assertFalse(vm.state.value.geolocationOn)
        vm.onIntent(MapIntent.GeolocationToggled)
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = false)) // permission retirée dans les réglages
        assertFalse(vm.state.value.geolocationOn)
    }

    @Test
    fun `navigation - zoom et déplacement restent possibles pendant la géolocalisation`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.CameraChanged(Position(5.05, 47.35), 12.0, 0.0, zone))
        vm.onIntent(MapIntent.ZoomIn)
        assertTrue(vm.state.value.geolocationOn)
        assertEquals(MapEffect.ZoomTo(13.0), effects.last())
        assertEquals(zone, vm.state.value.visibleBounds)
    }

    @Test
    fun `confidentialité - seule la zone visible part à l'API, jamais la position du jeune`() {
        val vm = viewModel()
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.CameraChanged(Position(5.05, 47.35), 12.0, 0.0, zone))
        // Aucune méthode de MapSource (tout ce que la carte demande à l'API) ne prend de position.
        val methods = com.example.emploigo.data.MapSource::class.java.methods
        assertTrue(methods.any { it.name.startsWith("points") })
        assertFalse(methods.any { m -> m.parameterTypes.any { it == Position::class.java } })
        assertTrue(source.pointCalls.isNotEmpty())
    }

    @Test
    fun `autorisation - la première activation demande l'autorisation`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = false))
        vm.onIntent(MapIntent.GeolocationToggled)
        assertEquals(MapEffect.RequestLocationPermission, effects.last())
        assertFalse(vm.state.value.geolocationOn)
    }

    @Test
    fun `refus - la carte revient sur Dijon, un message explique, et le bouton reste désactivé`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.GeolocationToggled)
        vm.onIntent(MapIntent.LocationPermissionResult(granted = false))
        assertFalse(vm.state.value.geolocationOn)
        assertTrue(effects.any { it is MapEffect.GoTo })
        assertEquals(MapEffect.ShowMessage(R.string.geolocation_denied), effects.last())
    }

    @Test
    fun `position introuvable - un message informe, et la carte continue de fonctionner`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationPermissionSynced(granted = true))
        vm.onIntent(MapIntent.LocationUnavailable)
        assertEquals(MapEffect.ShowMessage(R.string.geolocation_unavailable), effects.last())
        vm.onIntent(MapIntent.CameraChanged(Position(5.05, 47.35), 12.0, 0.0, zone))
        assertEquals(1, vm.state.value.points.size)
    }

    @Test
    fun `position introuvable alors que la géolocalisation est coupée - aucun message`() = withEffects { vm, effects ->
        vm.onIntent(MapIntent.LocationUnavailable)
        assertTrue(effects.isEmpty())
    }
}
