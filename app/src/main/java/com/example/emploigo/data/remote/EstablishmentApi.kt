package com.example.emploigo.data.remote

import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.data.session.SessionManager
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import org.maplibre.spatialk.geojson.BoundingBox
import java.util.Locale

/** Routes des entreprises, appelées avec le jeton de la session (plus de DEV_TOKEN). */
class EstablishmentApi(private val session: SessionManager) {
    suspend fun points(box: BoundingBox, filters: MapFilters): EstablishmentPointsResponse = session.authorized { auth ->
        client.get("/api/establishments/points") {
            auth()
            header("Search-Bounds", bounds(box))
            filters(filters)
        }.body()
    }

    /**
     * Une page de la liste de la carte (écran 11) : les entreprises de la zone visible, les plus
     * proches du centre de l'écran d'abord. La zone passe en en-tête, jamais dans l'URL.
     */
    suspend fun page(box: BoundingBox, filters: MapFilters, page: Int, pageSize: Int): EstablishmentPageDto =
        session.authorized { auth ->
        client.get("/api/establishments") {
            auth()
            header("Search-Bounds", bounds(box))
            filters(filters)
            parameter("sort", "DISTANCE")
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.body()
    }

    /**
     * Recherche d'entreprises par leur nom, leur raison sociale ou leur activité (écran 23), les plus
     * pertinentes d'abord. Le texte part en paramètre `q` : il ne contient pas de donnée personnelle.
     */
    suspend fun search(text: String, pageSize: Int): EstablishmentPageDto = session.authorized { auth ->
        client.get("/api/establishments") {
            auth()
            parameter("q", text)
            parameter("sort", "RELEVANCE")
            parameter("pageSize", pageSize)
        }.body()
    }

    /** Métiers dont le libellé ressemble au texte (2 lettres au moins), pour le champ « Métier » de l'écran 14. */
    suspend fun suggestions(text: String): SuggestionsDto = session.authorized { auth ->
        client.get("/api/establishments/suggestions") {
            auth()
            parameter("q", text)
        }.body()
    }

    /** Les favoris du jeune (écran 17), les plus récents d'abord. */
    suspend fun favorites(): LogbookListDto = session.authorized { auth ->
        client.get("/api/logbook") {
            auth()
            parameter("favorite", true)
        }.body()
    }

    suspend fun summaries(sirets: List<String>): EstablishmentSummaryResponse = session.authorized { auth ->
        client.get("/api/establishments") {
            auth()
            sirets.forEach { parameter("siret", it) }
            parameter("pageSize", 50)
        }.body()
    }

    /** La fiche entreprise ; l'API note aussi la consultation dans l'historique du jeune. */
    suspend fun detail(siret: String): EstablishmentDetailDto = session.authorized { auth ->
        client.get("/api/establishments/$siret") { auth() }.body()
    }

    /**
     * Les filtres en paramètres répétés (?sector=A&sector=B&job=X) : ils servent seulement à choisir
     * les entreprises renvoyées, l'API ne les garde pas.
     */
    private fun HttpRequestBuilder.filters(filters: MapFilters) {
        filters.sectors.sorted().forEach { parameter("sector", it) }
        filters.jobs.sorted().forEach { parameter("job", it) }
    }

    /** En-tête Search-Bounds : « ouest,sud,est,nord » avec un point décimal. */
    private fun bounds(box: BoundingBox) =
        String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", box.west, box.south, box.east, box.north)

    /** Ajoute (PUT) ou retire (DELETE) le favori ; l'API renvoie l'état du carnet à jour. */
    suspend fun setFavorite(siret: String, favorite: Boolean): LogbookEntryDto = session.authorized { auth ->
        val path = "/api/logbook/$siret/favorite"
        if (favorite) client.put(path) { auth() }.body() else client.delete(path) { auth() }.body()
    }
}
