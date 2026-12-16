package com.example.emploigo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.emploigo.data.accessibility.AccessibilitySettings
import com.example.emploigo.data.accessibility.ReadingFont

/** Les 4 thèmes disponibles (un par palette). `label` est affiché dans le sélecteur. */
enum class AppTheme(val label: String, val palette: EmploiGoColors) {
    V2_SOMBRE("Saphir · Sombre", V2SombreColors),
    V2_CLAIR("Saphir · Clair", V2ClairColors),
    ML_SOMBRE("Ruby · Sombre", MlSombreColors),
    ML_CLAIR("Ruby · Clair", MlClairColors),
}

val LocalEmploiGoColors = staticCompositionLocalOf { MlSombreColors }

/** Thème courant, pour les éléments qui ont une variante par thème (le logo, par exemple). */
val LocalAppTheme = staticCompositionLocalOf { AppTheme.ML_SOMBRE }

/** Accès aux tokens : EmploiGoTheme.colors.primary, EmploiGoTheme.colors.surface... */
object EmploiGoTheme {
    val colors: EmploiGoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalEmploiGoColors.current
}

@Composable
fun EmploiGoTheme(
    appTheme: AppTheme = AppTheme.ML_SOMBRE,
    accessibility: AccessibilitySettings = AccessibilitySettings(),
    content: @Composable () -> Unit,
) {
    val c = appTheme.palette.adaptedFor(accessibility.activeColorBlindness)
    // « Taille du texte » : s'ajoute au réglage de taille d'Android.
    val density = LocalDensity.current
    val scaledDensity = Density(density.density, density.fontScale * accessibility.textSize.scale)
    val readingFont = if (accessibility.font == ReadingFont.DYSLEXIA) LexendFamily else InterFamily

    // Pont vers Material 3 : les composants Material (Button, Text...) reprennent nos couleurs.
    val materialColors = if (c.isDark) {
        darkColorScheme(
            primary = c.primary,
            onPrimary = c.onPrimary,
            secondary = c.selection,
            onSecondary = c.onSelection,
            background = c.bg,
            onBackground = c.text,
            surface = c.surface,
            onSurface = c.text,
            surfaceVariant = c.panel,
            onSurfaceVariant = c.textSecondary,
            error = c.danger,
            onError = c.onDanger,
            outline = c.borderStrong,
            outlineVariant = c.border,
            scrim = c.scrim,
            primaryContainer = c.surface,
            onPrimaryContainer = c.text,
        )
    } else {
        lightColorScheme(
            primary = c.primary,
            onPrimary = c.onPrimary,
            secondary = c.selection,
            onSecondary = c.onSelection,
            background = c.bg,
            onBackground = c.text,
            surface = c.surface,
            onSurface = c.text,
            surfaceVariant = c.panel,
            onSurfaceVariant = c.textSecondary,
            error = c.danger,
            onError = c.onDanger,
            outline = c.borderStrong,
            outlineVariant = c.border,
            scrim = c.scrim,
            primaryContainer = c.surface,
            onPrimaryContainer = c.text,
        )
    }

    CompositionLocalProvider(
        LocalEmploiGoColors provides c,
        LocalAppTheme provides appTheme,
        LocalDensity provides scaledDensity,
        LocalReadingFont provides readingFont,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = Typography, // défini dans Type.kt
            content = content,
        )
    }
}