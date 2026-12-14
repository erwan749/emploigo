package com.example.emploigo

import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.toLoadFailure
import com.example.emploigo.ui.map.MapError
import com.example.emploigo.ui.map.MapErrorSource
import com.example.emploigo.ui.map.MapUiState
import io.ktor.client.plugins.HttpRequestTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.UnknownHostException

class MapErrorStateTest {

    @Test
    fun `une zone sans entreprise n'est pas une erreur`() {
        assertNull(MapUiState(points = emptyList()).error)
    }

    @Test
    fun `l'echec du fond de carte passe avant celui des entreprises`() {
        val state = MapUiState(basemapFailed = true, companiesFailure = LoadFailure.TIMEOUT)
        assertEquals(MapError(MapErrorSource.BASEMAP, LoadFailure.SERVER), state.error)
    }

    @Test
    fun `hors ligne, le message parle de la connexion`() {
        assertEquals(LoadFailure.OFFLINE, MapUiState(isOnline = false).error?.failure)
        assertEquals(LoadFailure.OFFLINE, MapUiState(isOnline = false, basemapFailed = true).error?.failure)
    }

    @Test
    fun `l'echec des entreprises garde sa raison`() {
        assertEquals(
            MapError(MapErrorSource.COMPANIES, LoadFailure.TIMEOUT),
            MapUiState(companiesFailure = LoadFailure.TIMEOUT).error,
        )
    }

    @Test
    fun `les exceptions reseau sont classees`() {
        assertEquals(LoadFailure.OFFLINE, UnknownHostException("api").toLoadFailure())
        assertEquals(LoadFailure.TIMEOUT, HttpRequestTimeoutException("/api", 10_000L).toLoadFailure())
        assertEquals(LoadFailure.SERVER, IllegalStateException().toLoadFailure())
    }
}
