package com.example.emploigo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Jeu de tokens sémantiques EmploiGo (voir PALETTES.md).
 * Un token décrit un RÔLE (bg, surface, primary...), jamais une couleur littérale.
 * Les 4 palettes plus bas remplissent exactement les mêmes champs.
 */
@Immutable
data class EmploiGoColors(
    val isDark: Boolean,

    // Fonds
    val bg: Color,
    val bgBar: Color,
    val surface: Color,
    val surfaceInverse: Color,
    val panel: Color,

    // Textes
    val text: Color,
    val textSecondary: Color,
    val textOnSurfaceSecondary: Color,
    val textInverse: Color,
    val textInverseSecondary: Color,

    // Contours
    val border: Color,
    val borderSubtle: Color,
    val borderStrong: Color,

    // Actions et sélection
    val primary: Color,
    val onPrimary: Color,
    /** Accent en premier plan (texte, icônes, chargements) : primary, sauf s'il manque de contraste sur le fond. */
    val accent: Color,
    val selection: Color,
    val onSelection: Color,
    val selectionSubtle: Color,
    val link: Color,

    // Statuts
    val info: Color,
    val favorite: Color,
    val danger: Color,
    val onDanger: Color,

    // Carte
    val location: Color,
    val locationHalo: Color,
    val scrim: Color,
    val company1: Color,
    val company2: Color,
    val company3: Color,
    val company4: Color,
)

// ---------------------------------------------------------------------------
// Final v2 · thème sombre
// ✱ = valeur absente de la maquette, déduite (à valider, voir PALETTES.md)
// ---------------------------------------------------------------------------
val V2SombreColors = EmploiGoColors(
    isDark = true,
    bg = Color(0xFF00394F),
    bgBar = Color(0xFF00394F).copy(alpha = 0.94f),
    surface = Color(0xFF00688F),
    surfaceInverse = Color(0xFFFAFBF3),
    panel = Color(0xFF00688F),
    text = Color(0xFFFAFBF3),
    textSecondary = Color(0xFF80DDFF),
    textOnSurfaceSecondary = Color(0xFFFAFBF3),
    textInverse = Color(0xFF00394F),
    textInverseSecondary = Color(0xFF00688F),
    border = Color(0xFF80DDFF).copy(alpha = 0.20f),
    borderSubtle = Color(0xFF80DDFF).copy(alpha = 0.16f),
    borderStrong = Color(0xFF80DDFF).copy(alpha = 0.35f),
    primary = Color(0xFFD7FF4F),
    onPrimary = Color(0xFF00394F),
    accent = Color(0xFFD7FF4F),
    selection = Color(0xFFD7FF4F),
    onSelection = Color(0xFF00394F),
    selectionSubtle = Color(0xFFD7FF4F).copy(alpha = 0.14f),
    link = Color(0xFFD7FF4F),                      // ✱ = primary
    info = Color(0xFF80DDFF),                      // ✱
    favorite = Color(0xFFF795CE),
    danger = Color(0xFFF795CE),
    onDanger = Color(0xFF00394F),                  // ✱
    location = Color(0xFF80DDFF),
    locationHalo = Color(0xFF80DDFF).copy(alpha = 0.25f),
    scrim = Color(0xFF001F2B).copy(alpha = 0.65f),
    company1 = Color(0xFFB356C0),
    company2 = Color(0xFFD7FF4F),
    company3 = Color(0xFFF795CE),
    company4 = Color(0xFF732163),
)

// ---------------------------------------------------------------------------
// Final v2 · thème clair
// ---------------------------------------------------------------------------
val V2ClairColors = EmploiGoColors(
    isDark = false,
    bg = Color(0xFFFAFBF3),
    bgBar = Color(0xFFFAFBF3).copy(alpha = 0.94f),
    surface = Color(0xFFFFFFFF),
    surfaceInverse = Color(0xFF00394F),
    panel = Color(0xFFFFFFFF),
    text = Color(0xFF00394F),
    textSecondary = Color(0xFF00688F),
    textOnSurfaceSecondary = Color(0xFF00688F),    // ✱ = textSecondary
    textInverse = Color(0xFFFAFBF3),
    textInverseSecondary = Color(0xFF80DDFF),      // ✱
    border = Color(0xFF00688F).copy(alpha = 0.28f),
    borderSubtle = Color(0xFF00688F).copy(alpha = 0.28f), // ✱ = border
    borderStrong = Color(0xFF00688F).copy(alpha = 0.35f),
    primary = Color(0xFFD7FF4F),
    onPrimary = Color(0xFF00394F),
    accent = Color(0xFF00688F),                    // le vert D7FF4F passe sous 3:1 sur fond clair
    selection = Color(0xFF732163),
    onSelection = Color(0xFFFFFFFF),
    selectionSubtle = Color(0xFF732163).copy(alpha = 0.14f),
    link = Color(0xFF732163),
    info = Color(0xFF00688F),                      // ✱
    favorite = Color(0xFFF795CE),
    danger = Color(0xFFF795CE),                    // ✱
    onDanger = Color(0xFF00394F),                  // ✱
    location = Color(0xFF80DDFF),
    locationHalo = Color(0xFF00688F).copy(alpha = 0.20f),
    scrim = Color(0xFF001F2B).copy(alpha = 0.65f),
    company1 = Color(0xFFB356C0),
    company2 = Color(0xFFD7FF4F),
    company3 = Color(0xFFF795CE),
    company4 = Color(0xFF732163),
)

// ---------------------------------------------------------------------------
// Final Mission Locale · thème sombre
// ---------------------------------------------------------------------------
val MlSombreColors = EmploiGoColors(
    isDark = true,
    bg = Color(0xFF390E23),
    bgBar = Color(0xFF390E23).copy(alpha = 0.94f),
    surface = Color(0xFFA4135B).copy(alpha = 0.28f),
    surfaceInverse = Color(0xFFFFFFFF),
    panel = Color(0xFF570F33),
    text = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFFFFFFF).copy(alpha = 0.72f),
    textOnSurfaceSecondary = Color(0xFFFFFFFF).copy(alpha = 0.72f), // ✱ = textSecondary
    textInverse = Color(0xFF390E23),
    textInverseSecondary = Color(0xFF735A66),      // ✱
    border = Color(0xFFFFFFFF).copy(alpha = 0.20f),
    borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.16f),
    borderStrong = Color(0xFFFFFFFF).copy(alpha = 0.35f),
    primary = Color(0xFF92BD20),
    onPrimary = Color(0xFF390E23),
    accent = Color(0xFF92BD20),
    selection = Color(0xFFF0900F),
    onSelection = Color(0xFF390E23),
    selectionSubtle = Color(0xFFF0900F).copy(alpha = 0.14f),
    link = Color(0xFF92BD20),                      // = primary (liens)
    info = Color(0xFF2D93CF),
    favorite = Color(0xFFD40D53),
    danger = Color(0xFFD40D53),
    onDanger = Color(0xFFFFFFFF),
    location = Color(0xFF2D93CF),
    locationHalo = Color(0xFF2D93CF).copy(alpha = 0.30f),
    scrim = Color(0xFF1F0612).copy(alpha = 0.60f),
    company1 = Color(0xFF92BD20),
    company2 = Color(0xFFD40D53),
    company3 = Color(0xFFA4135B),
    company4 = Color(0xFFF0900F),
)

// ---------------------------------------------------------------------------
// Final Mission Locale · thème clair
// ---------------------------------------------------------------------------
val MlClairColors = EmploiGoColors(
    isDark = false,
    bg = Color(0xFFF6F3F4),
    bgBar = Color(0xFFF6F3F4).copy(alpha = 0.94f),
    surface = Color(0xFFFFFFFF),
    surfaceInverse = Color(0xFF390E23),
    panel = Color(0xFFFFFFFF),
    text = Color(0xFF371023),
    textSecondary = Color(0xFF735A66),
    textOnSurfaceSecondary = Color(0xFF735A66),    // ✱ = textSecondary
    textInverse = Color(0xFFFFFFFF),
    textInverseSecondary = Color(0xFFFFFFFF).copy(alpha = 0.72f), // ✱
    border = Color(0xFF371023).copy(alpha = 0.14f),
    borderSubtle = Color(0xFF371023).copy(alpha = 0.14f), // ✱ = border
    borderStrong = Color(0xFF371023).copy(alpha = 0.30f),
    primary = Color(0xFF92BD20),
    onPrimary = Color(0xFF371023),
    accent = Color(0xFF92BD20),
    selection = Color(0xFFA4135B),
    onSelection = Color(0xFFFFFFFF),
    selectionSubtle = Color(0xFFA4135B).copy(alpha = 0.14f),
    link = Color(0xFFA4135B),
    info = Color(0xFF2D93CF),
    favorite = Color(0xFFD40D53),
    danger = Color(0xFFD40D53),
    onDanger = Color(0xFFFFFFFF),
    location = Color(0xFF2D93CF),
    locationHalo = Color(0xFF2D93CF).copy(alpha = 0.30f),
    scrim = Color(0xFF1F0612).copy(alpha = 0.60f),
    company1 = Color(0xFF92BD20),
    company2 = Color(0xFFD40D53),
    company3 = Color(0xFFA4135B),
    company4 = Color(0xFFF0900F),
)
// ---------------------------------------------------------------------------
// Mode daltonien (écran 20, « Palette adaptée ») : les 4 couleurs des groupes d'entreprises
// (étiquettes et points de la carte, logos) sont remplacées par une palette lisible.
// ---------------------------------------------------------------------------
fun colorBlindGroupColors(type: com.example.emploigo.data.accessibility.ColorBlindness): List<Color> = when (type) {
    com.example.emploigo.data.accessibility.ColorBlindness.PROTANOPIA ->
        listOf(Color(0xFF0072B2), Color(0xFFE69F00), Color(0xFFF0E442), Color(0xFF56B4E9))
    com.example.emploigo.data.accessibility.ColorBlindness.DEUTERANOPIA ->
        listOf(Color(0xFF0072B2), Color(0xFFE69F00), Color(0xFFCC79A7), Color(0xFF56B4E9))
    com.example.emploigo.data.accessibility.ColorBlindness.TRITANOPIA ->
        listOf(Color(0xFFD55E00), Color(0xFF009E73), Color(0xFFCC79A7), Color(0xFF6B6B6B))
}

/** La palette, avec les couleurs de groupes adaptées si un mode daltonien est actif. */
fun EmploiGoColors.adaptedFor(type: com.example.emploigo.data.accessibility.ColorBlindness?): EmploiGoColors {
    if (type == null) return this
    val (c1, c2, c3, c4) = colorBlindGroupColors(type)
    return copy(company1 = c1, company2 = c2, company3 = c3, company4 = c4)
}
