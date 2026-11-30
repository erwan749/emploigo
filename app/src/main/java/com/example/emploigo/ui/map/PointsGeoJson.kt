package com.example.emploigo.ui.map

import com.example.emploigo.data.model.EstablishmentPoint
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

fun toFeatureCollection(points: List<EstablishmentPoint>): FeatureCollection<Point, JsonObject> =
    FeatureCollection(points.map { p ->
        Feature(Point(Position(longitude = p.longitude, latitude = p.latitude)), buildJsonObject { put("group",
            entrepriseGroup(p.sector)) })
    }
)