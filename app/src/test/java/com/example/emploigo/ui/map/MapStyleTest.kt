package com.example.emploigo.ui.map

import com.example.emploigo.ui.theme.AppTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MapStyleTest {

    private val liberty = File("src/main/assets/map/liberty.json").readText()

    private fun layers(styleJson: String): Map<String, JsonObject> =
        Json.parseToJsonElement(styleJson).jsonObject.getValue("layers").jsonArray
            .associate { it.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject }

    private fun paint(layer: JsonObject?, key: String) =
        layer?.get("paint")?.jsonObject?.get(key)?.jsonPrimitive?.content

    @Test
    fun `le fond, l'eau, les routes et les batiments prennent les couleurs du theme`() {
        val c = mapColorsFor(AppTheme.V2_SOMBRE)
        val l = layers(recolorStyle(liberty, c))
        assertEquals(c.land, paint(l["background"], "background-color"))
        assertEquals(c.water, paint(l["water"], "fill-color"))
        assertEquals(c.motorway, paint(l["road_motorway"], "line-color"))
        assertEquals(c.casing, paint(l["road_motorway_casing"], "line-color"))
        assertEquals(c.roadMinor, paint(l["road_minor"], "line-color"))
        assertEquals(c.building, paint(l["building-3d"], "fill-extrusion-color"))
        assertEquals(c.park, paint(l["park"], "fill-color"))
    }

    @Test
    fun `les etiquettes prennent la couleur de texte et le halo du theme`() {
        val c = mapColorsFor(AppTheme.ML_CLAIR)
        val l = layers(recolorStyle(liberty, c))
        assertEquals(c.label, paint(l["label_city"], "text-color"))
        assertEquals(c.halo, paint(l["label_city"], "text-halo-color"))
        assertEquals(c.waterLabel, paint(l["water_name_point_label"], "text-color"))
        assertEquals(c.roadLabel, paint(l["highway-name-major"], "text-color"))
        assertEquals(c.poiLabel, paint(l["poi_r1"], "text-color"))
    }

    @Test
    fun `le relief raster et les motifs clairs sont retires, le reste du style est garde`() {
        val l = layers(recolorStyle(liberty, mapColorsFor(AppTheme.V2_CLAIR)))
        assertFalse("natural_earth" in l)
        assertFalse("road_area_pattern" in l)
        assertTrue("building-3d" in l)
        assertEquals(layers(liberty).size - 3, l.size)
    }

    @Test
    fun `chaque theme donne une carte differente`() {
        val styles = AppTheme.entries.map { recolorStyle(liberty, mapColorsFor(it)) }.toSet()
        assertEquals(AppTheme.entries.size, styles.size)
    }

    private fun luminance(hex: String): Double {
        val rgb = (0..2).map { hex.substring(1 + 2 * it, 3 + 2 * it).toInt(16) / 255.0 }
            .map { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
    }

    private fun contrast(a: String, b: String): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    /** La route se voit si son remplissage ou son contour atteint 3:1 sur le fond (WCAG 1.4.11). */
    private fun visible(fill: String, casing: String, land: String) =
        maxOf(contrast(fill, land), contrast(casing, land))

    @Test
    fun `routes a au moins 3 sur 1 et etiquettes a au moins 4,5 sur 1 dans chaque theme`() {
        AppTheme.entries.forEach { theme ->
            val c = mapColorsFor(theme)
            assertTrue("$theme petites rues", visible(c.roadMinor, c.casing, c.land) >= 3.0)
            assertTrue("$theme grands axes", visible(c.roadMajor, c.casingMajor, c.land) >= 3.0)
            assertTrue("$theme autoroutes", visible(c.motorway, c.casingMajor, c.land) >= 3.0)
            listOf(c.label, c.roadLabel, c.poiLabel, c.waterLabel).forEach { text ->
                assertTrue("$theme étiquette $text", contrast(text, c.halo) >= 4.5)
            }
        }
    }

    @Test
    fun `les contours des grands axes et des petites rues sont distincts`() {
        val c = mapColorsFor(AppTheme.V2_CLAIR)
        val l = layers(recolorStyle(liberty, c))
        assertEquals(c.casingMajor, paint(l["road_trunk_primary_casing"], "line-color"))
        assertEquals(c.casingMajor, paint(l["road_link_casing"], "line-color"))
        assertEquals(c.casing, paint(l["road_minor_casing"], "line-color"))
    }

    @Test
    fun `une nouvelle tentative change le JSON pour forcer le rechargement`() {
        val c = mapColorsFor(AppTheme.V2_SOMBRE)
        assertNotEquals(recolorStyle(liberty, c, retry = 0), recolorStyle(liberty, c, retry = 1))
    }
}
