package com.example.emploigo.data.remote

import com.example.emploigo.BuildConfig
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import org.maplibre.spatialk.geojson.BoundingBox
import java.util.Locale

class EstablishmentApi {
    suspend fun points(box: BoundingBox): EstablishmentPointsResponse =
        client.get("/api/establishments/points") {
            val cord = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", box.west, box.south, box.east, box.north)
            header("Authorization", "Bearer ${BuildConfig.DEV_TOKEN}")
            header("Search-Bounds",cord)
        }.body()


}