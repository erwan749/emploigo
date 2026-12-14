package com.example.emploigo.ui.map

import com.example.emploigo.data.model.EstablishmentPoint
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

/** Propriété GeoJSON : groupe de couleur (0 à 3) d'une entreprise. */
const val PROP_GROUP = "group"

/** Propriété GeoJSON : SIRET d'une entreprise, pour ouvrir son aperçu au toucher. */
const val PROP_SIRET = "siret"

/** Propriétés ajoutées par MapLibre aux groupes (clusters). */
const val PROP_POINT_COUNT = "point_count"
const val PROP_POINT_COUNT_ABBREVIATED = "point_count_abbreviated"

fun toFeatureCollection(points: List<EstablishmentPoint>): FeatureCollection<Point, JsonObject> =
    FeatureCollection(points.map { p ->
        Feature(
            Point(Position(longitude = p.longitude, latitude = p.latitude)),
            buildJsonObject {
                put(PROP_GROUP, entrepriseGroup(p.sector))
                put(PROP_SIRET, p.siret)
            },
        )
    })
