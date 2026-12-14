package com.example.emploigo.data.filters

import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.data.remote.JobGroupDto
import com.example.emploigo.data.remote.SuggestionsDto
import com.example.emploigo.data.remote.jobLabels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** US #33 : filtres de la carte gardés sur l'appareil, et relus sans jamais bloquer l'app. */
class MapFiltersTest {
    private val filters = MapFilters(sectors = setOf("HEALTH", "IT_DIGITAL"), jobs = setOf("Boulanger / Boulangère", "Aide, soignant"))

    @Test
    fun `les filtres enregistrés sont relus tels quels`() {
        assertEquals(filters, decodeFilters(encodeFilters(filters)))
    }

    @Test
    fun `un libellé de métier avec une virgule reste un seul métier`() {
        assertTrue("Aide, soignant" in decodeFilters(encodeFilters(filters)).jobs)
    }

    @Test
    fun `des filtres illisibles redonnent toutes les entreprises`() {
        assertTrue(decodeFilters(null).isEmpty)
        assertTrue(decodeFilters("").isEmpty)
        assertTrue(decodeFilters("{pas du json").isEmpty)
        assertTrue(decodeFilters("[1,2]").isEmpty)
    }

    @Test
    fun `un secteur inconnu est ignoré, les autres filtres restent`() {
        val read = decodeFilters("""{"sectors":["HEALTH","DISPARU"],"jobs":["Boulanger / Boulangère"]}""")
        assertEquals(setOf("HEALTH"), read.sectors)
        assertEquals(setOf("Boulanger / Boulangère"), read.jobs)
    }

    @Test
    fun `le compteur additionne secteurs et métiers`() {
        assertEquals(4, filters.count)
        assertFalse(filters.isEmpty)
        assertTrue(MapFilters().isEmpty)
    }

    @Test
    fun `le magasin en mémoire garde le dernier enregistrement`() {
        val store = MemoryFiltersStore()
        store.save(filters)
        assertEquals(filters, store.read())
    }

    @Test
    fun `les métiers suggérés sont mis à plat sans doublon`() {
        val dto = SuggestionsDto(listOf(JobGroupDto("FOOD", listOf("Boulanger", "Pâtissier")), JobGroupDto("RETAIL", listOf("Boulanger", "Vendeur"))))
        assertEquals(listOf("Boulanger", "Pâtissier", "Vendeur"), dto.jobLabels())
    }
}
