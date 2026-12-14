package com.example.emploigo.data.remote

import com.example.emploigo.data.session.SessionManager
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import org.maplibre.spatialk.geojson.BoundingBox
import java.util.Locale

/** Routes des entreprises, appelées avec le jeton de la session (plus de DEV_TOKEN). */
class EstablishmentApi(private val session: SessionManager) {
    suspend fun points(box: BoundingBox): EstablishmentPointsResponse = session.authorized { auth ->
        client.get("/api/establishments/points") {
            auth()
            val cord = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", box.west, box.south, box.east, box.north)
            header("Search-Bounds", cord)
        }.body()
    }

    suspend fun summaries(sirets: List<String>): EstablishmentSummaryResponse = session.authorized { auth ->
        client.get("/api/establishments") {
            auth()
            sirets.forEach { parameter("siret", it) }
            parameter("pageSize", 50)
        }.body()
    }
}
