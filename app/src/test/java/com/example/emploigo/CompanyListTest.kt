package com.example.emploigo

import com.example.emploigo.data.model.EstablishmentPage
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.remote.EstablishmentSummaryDto
import com.example.emploigo.ui.map.CompanyList
import com.example.emploigo.ui.map.MapUiState
import com.example.emploigo.ui.map.SheetPosition
import com.example.emploigo.ui.map.sameZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.spatialk.geojson.BoundingBox

/** Volet « Entreprises » : pagination, nombre affiché et lecture de la réponse de l'API. */
class CompanyListTest {
    private val zone = BoundingBox(west = 5.0, south = 47.3, east = 5.1, north = 47.4)
    private val otherZone = BoundingBox(west = 5.1, south = 47.3, east = 5.2, north = 47.4)
    private val points = List(3) { EstablishmentPoint("$it", 5.05, 47.35, "FOOD") }

    @Test
    fun `il reste des pages tant que le total n'est pas atteint`() {
        assertTrue(EstablishmentPage(emptyList(), page = 0, total = 21).hasMore(20))
        assertFalse(EstablishmentPage(emptyList(), page = 0, total = 20).hasMore(20))
        assertFalse(EstablishmentPage(emptyList(), page = 1, total = 40).hasMore(20))
    }

    @Test
    fun `le titre compte les points tant que la liste n'est pas chargée`() {
        assertEquals(3, MapUiState(points = points, visibleBounds = zone).companyCount)
    }

    @Test
    fun `le titre prend le total de la liste quand elle montre la zone visible`() {
        val state = MapUiState(points = points, visibleBounds = zone, list = CompanyList(total = 42, bounds = zone))
        assertEquals(42, state.companyCount)
    }

    @Test
    fun `une liste d'une autre zone ne donne pas le titre`() {
        val state = MapUiState(points = points, visibleBounds = otherZone, list = CompanyList(total = 42, bounds = zone))
        assertEquals(3, state.companyCount)
    }

    @Test
    fun `une commune vide devient null`() {
        val model = EstablishmentSummaryDto("1", "TechNova", "IT_DIGITAL", commune = " ").toModel()
        assertNull(model.commune)
        assertNull(model.latitude)
    }

    @Test
    fun `deux zones à quelques millimètres près sont la même zone`() {
        val almost = BoundingBox(west = 5.0 + 1e-7, south = 47.3, east = 5.1, north = 47.4 - 1e-7)
        assertTrue(zone.sameZone(almost))
        assertFalse(zone.sameZone(otherZone))
        assertFalse(zone.sameZone(null))
        assertTrue((null as BoundingBox?).sameZone(null))
    }

    @Test
    fun `la liste se voit à mi-hauteur et en complet, pas repliée`() {
        assertFalse(CompanyList().expanded)
        assertTrue(CompanyList(position = SheetPosition.HALF).expanded)
        assertTrue(CompanyList(position = SheetPosition.FULL).expanded)
    }

    @Test
    fun `une zone presque identique garde le total de la liste`() {
        val almost = BoundingBox(west = 5.0 + 1e-7, south = 47.3, east = 5.1, north = 47.4)
        val state = MapUiState(points = points, visibleBounds = almost, list = CompanyList(total = 42, bounds = zone))
        assertEquals(42, state.companyCount)
    }
}
