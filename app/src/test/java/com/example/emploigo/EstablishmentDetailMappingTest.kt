package com.example.emploigo

import com.example.emploigo.data.model.TransitMode
import com.example.emploigo.data.remote.EstablishmentDetailDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** La fiche reçue de l'API devient le modèle sans rien inventer (tâche #64). */
class EstablishmentDetailMappingTest {
    // Même configuration que le client Ktor (ApiClient.kt).
    private val json = Json { ignoreUnknownKeys = true }

    private fun decode(body: String) = json.decodeFromString<EstablishmentDetailDto>(body).toModel()

    @Test
    fun `une fiche complete garde toutes ses informations`() {
        val detail = decode(
            """
            {"siret":"99900000300013","name":"Code et Cafe","companyName":"Code et Cafe",
             "sector":"IT_DIGITAL","activity":"Programmation informatique",
             "address":"20 Boulevard de la Tremouille","commune":"Dijon",
             "longitude":5.041,"latitude":47.327,"description":"Petite entreprise web.",
             "imageUrl":null,"jobsUrl":"https://example.org/recrutement",
             "jobs":["Développeur web","Technicien support"],"headcountRange":"12",
             "headcount":"20 à 49 salariés","companyCategory":"PME","companyCreationYear":2020,
             "ess":false,"nearestStop":{"name":"République","mode":"TRAM","distanceMeters":180},
             "rating":{"score":4.5,"criteria":[{"label":"Temps de réponse","score":4.8}]},
             "logbook":{"favorite":true,"favoritedAt":"2026-12-14T10:00:00Z","status":null,
                        "contactWantedAt":null,"appliedAt":null,"updatedAt":null}}
            """,
        )
        assertEquals("99900000300013", detail.siret)
        assertEquals("Code et Cafe", detail.name)
        assertEquals("https://example.org/recrutement", detail.contactUrl)
        assertEquals(listOf("Développeur web", "Technicien support"), detail.jobs)
        assertEquals("20 à 49 salariés", detail.headcount)
        assertEquals(TransitMode.TRAM, detail.nearestStop?.mode)
        assertEquals(4.5, detail.rating!!.score, 0.0)
        assertEquals("Temps de réponse", detail.rating!!.criteria.single().label)
        assertTrue(detail.isFavorite)
    }

    @Test
    fun `une information absente reste nulle, une chaine vide aussi`() {
        val detail = decode(
            """
            {"siret":"99900000200012","name":"Le Bistrot du Marche","sector":"FOOD_SERVICE",
             "activity":"","address":"  ","description":null,"jobsUrl":null,"jobs":[],
             "headcount":null,"nearestStop":null,"rating":null,
             "logbook":{"favorite":false}}
            """,
        )
        assertNull(detail.activity)
        assertNull(detail.address)
        assertNull(detail.description)
        assertNull(detail.contactUrl)
        assertNull(detail.headcount)
        assertNull(detail.nearestStop)
        assertNull(detail.rating)
        assertTrue(detail.jobs.isEmpty())
        assertFalse(detail.isFavorite)
    }

    @Test
    fun `un mode de transport inconnu ne fait pas planter`() {
        val detail = decode(
            """{"siret":"1","name":"X","sector":"OTHER","nearestStop":{"name":"Gare","mode":"TRAIN","distanceMeters":50}}""",
        )
        assertEquals(TransitMode.UNKNOWN, detail.nearestStop?.mode)
        assertFalse(detail.isFavorite)
    }
}
