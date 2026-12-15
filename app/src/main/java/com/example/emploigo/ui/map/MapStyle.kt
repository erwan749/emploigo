package com.example.emploigo.ui.map

import com.example.emploigo.ui.theme.AppTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Couleurs du fond de carte pour un thème (hex « #RRGGBB »).
 * Un seul style (liberty d'OpenFreeMap, embarqué dans assets/map) est recoloré avec ces valeurs :
 * la carte suit Saphir et Ruby, en clair comme en sombre, sans changer de style de carte.
 */
data class MapColors(
    val land: String,
    val residential: String,
    val park: String,
    val water: String,
    val building: String,
    val roadMinor: String,
    val roadMajor: String,
    val motorway: String,
    /** Contour des petites rues ; en clair, c'est lui qui porte le contraste (≥ 3:1 sur le fond). */
    val casing: String,
    /** Contour des grands axes (primaires, secondaires, autoroutes, bretelles). */
    val casingMajor: String,
    val rail: String,
    val boundary: String,
    val label: String,
    val roadLabel: String,
    val poiLabel: String,
    val waterLabel: String,
    val halo: String,
)

fun mapColorsFor(theme: AppTheme): MapColors = when (theme) {
    AppTheme.V2_SOMBRE -> MapColors(
        land = "#002F42", residential = "#003349", park = "#0A4547", water = "#001F33",
        building = "#0A4A63", roadMinor = "#3F7F99", roadMajor = "#6FB0C9", motorway = "#B3E9FA",
        casing = "#001C28", casingMajor = "#001C28", rail = "#2A5F75", boundary = "#4A8BA6",
        label = "#E6F7FF", roadLabel = "#B3E3F2", poiLabel = "#80DDFF", waterLabel = "#7FC0DB",
        halo = "#002F42",
    )
    AppTheme.V2_CLAIR -> MapColors(
        land = "#F3F5EA", residential = "#ECEEE4", park = "#DCEBD2", water = "#BFE6F5",
        building = "#E1E4DA", roadMinor = "#FFFFFF", roadMajor = "#FFFFFF", motorway = "#BFE9F7",
        casing = "#6F8389", casingMajor = "#00688F", rail = "#C3CBC8", boundary = "#7FA3B3",
        label = "#00394F", roadLabel = "#00586F", poiLabel = "#00586F", waterLabel = "#00586F",
        halo = "#FAFBF3",
    )
    AppTheme.ML_SOMBRE -> MapColors(
        land = "#2E0A1C", residential = "#351021", park = "#3B1A24", water = "#1F0714",
        building = "#4A1630", roadMinor = "#9A5876", roadMajor = "#C27A9B", motorway = "#F2B8D0",
        casing = "#1C0410", casingMajor = "#1C0410", rail = "#5A2A40", boundary = "#8A5A70",
        label = "#FFE9F2", roadLabel = "#EBC3D4", poiLabel = "#F0B5CE", waterLabel = "#C9A0B4",
        halo = "#2E0A1C",
    )
    AppTheme.ML_CLAIR -> MapColors(
        land = "#F4EFF1", residential = "#EEE7EA", park = "#E6EBD8", water = "#C9E3F2",
        building = "#E4DADF", roadMinor = "#FFFFFF", roadMajor = "#FFFFFF", motorway = "#F9D3E1",
        casing = "#85707A", casingMajor = "#A4135B", rail = "#C9B8C0", boundary = "#A48A97",
        label = "#371023", roadLabel = "#5E4652", poiLabel = "#5E4652", waterLabel = "#24618A",
        halo = "#F6F3F4",
    )
}

/** Couches retirées : relief raster et motifs aux couleurs claires figées, qui jureraient en sombre. */
private val REMOVED_LAYERS = setOf("natural_earth", "landcover_wetland", "road_area_pattern")

private val PARK_LAYERS = setOf(
    "park", "park_outline", "landcover_wood", "landcover_grass",
    "landuse_pitch", "landuse_track", "landuse_cemetery",
)
private val AREA_LAYERS = setOf(
    "landuse_residential", "landuse_hospital", "landuse_school",
    "aeroway_fill", "landcover_ice", "landcover_sand",
)

/** Couleur de remplissage ou de trait d'une couche (null = couche laissée telle quelle). */
internal fun baseColorFor(id: String, c: MapColors): String? = when {
    id == "background" -> c.land
    id in PARK_LAYERS -> c.park
    id in AREA_LAYERS -> c.residential
    id == "water" || id.startsWith("waterway_") && !id.endsWith("_label") -> c.water
    id.startsWith("aeroway_") -> c.roadMinor
    id == "building" || id == "building-3d" -> c.building
    id.startsWith("boundary_") -> c.boundary
    id.contains("casing") && (id.contains("motorway") || id.contains("trunk_primary") ||
        id.contains("secondary_tertiary") || id.contains("_link_")) -> c.casingMajor
    id.contains("casing") -> c.casing
    id.contains("rail") -> c.rail
    id.contains("motorway") -> c.motorway
    id.contains("trunk_primary") || id.contains("secondary_tertiary") || id.endsWith("_link") -> c.roadMajor
    id.contains("path_pedestrian") || id.contains("service_track") ||
        id.contains("minor") || id.contains("street") -> c.roadMinor
    else -> null
}

/** Couleur du texte d'une couche d'étiquettes. */
internal fun labelColorFor(id: String, c: MapColors): String = when {
    id.startsWith("water") -> c.waterLabel
    id.startsWith("poi_") || id == "airport" -> c.poiLabel
    id.startsWith("highway-name") -> c.roadLabel
    else -> c.label
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * Recolore le style liberty avec [colors]. [retry] > 0 change le JSON pour forcer
 * MapLibre à recharger le fond de carte après un échec.
 */
fun recolorStyle(styleJson: String, colors: MapColors, retry: Int = 0): String {
    val style = json.parseToJsonElement(styleJson).jsonObject
    val layers = style.getValue("layers").jsonArray
        .map { it.jsonObject }
        .filter { it["id"]?.jsonPrimitive?.content !in REMOVED_LAYERS }
        .map { recolorLayer(it, colors) }
    val result = style.toMutableMap()
    result["layers"] = JsonArray(layers)
    if (retry > 0) result["metadata"] = JsonObject(mapOf("emploigo:retry" to JsonPrimitive(retry)))
    return JsonObject(result).toString()
}

private fun recolorLayer(layer: JsonObject, c: MapColors): JsonObject {
    val id = layer["id"]?.jsonPrimitive?.content ?: return layer
    val type = layer["type"]?.jsonPrimitive?.content ?: return layer
    val paint = (layer["paint"] as? JsonObject)?.toMutableMap() ?: mutableMapOf<String, JsonElement>()

    if (type == "symbol") {
        if (paint.containsKey("text-color")) {
            paint["text-color"] = JsonPrimitive(labelColorFor(id, c))
            paint["text-halo-color"] = JsonPrimitive(c.halo)
        }
    } else {
        val color = baseColorFor(id, c) ?: return layer
        val key = when (type) {
            "background" -> "background-color"
            "fill" -> "fill-color"
            "line" -> "line-color"
            "fill-extrusion" -> "fill-extrusion-color"
            else -> return layer
        }
        paint[key] = JsonPrimitive(color)
        // Les contours d'origine (vert vif des parcs, gris des bâtiments) gardaient les teintes de liberty.
        paint.remove("fill-outline-color")
    }
    return JsonObject(layer + ("paint" to JsonObject(paint)))
}
