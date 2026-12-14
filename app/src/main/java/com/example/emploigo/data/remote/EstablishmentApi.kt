package com.example.emploigo.data.remote

import com.example.emploigo.data.session.SessionManager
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
    suspend fun points(box: BoundingBox): EstablishmentPointsResponse = session.authorized { auth ->
        client.get("/api/establishments/points") {
            auth()
            header("Search-Bounds", bounds(box))
        }.body()
    }

    /**
     * Une page de la liste de la carte (écran 11) : les entreprises de la zone visible, les plus
     * proches du centre de l'écran d'abord. La zone passe en en-tête, jamais dans l'URL.
     */
    suspend fun page(box: BoundingBox, page: Int, pageSize: Int): EstablishmentPageDto = session.authorized { auth ->
        client.get("/api/establishments") {
            auth()
            header("Search-Bounds", bounds(box))
            parameter("sort", "DISTANCE")
            parameter("page", page)
            parameter("pageSize", pageSize)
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

    /** En-tête Search-Bounds : « ouest,sud,est,nord » avec un point décimal. */
    private fun bounds(box: BoundingBox) =
        String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", box.west, box.south, box.east, box.north)

    /** Ajoute (PUT) ou retire (DELETE) le favori ; l'API renvoie l'état du carnet à jour. */
    suspend fun setFavorite(siret: String, favorite: Boolean): LogbookEntryDto = session.authorized { auth ->
        val path = "/api/logbook/$siret/favorite"
        if (favorite) client.put(path) { auth() }.body() else client.delete(path) { auth() }.body()
    }
}
