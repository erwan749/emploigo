package com.example.emploigo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** Les 4 thèmes disponibles (un par palette). `label` est affiché dans le sélecteur. */
enum class AppTheme(val label: String, val palette: EmploiGoColors) {
    V2_SOMBRE("V2 · Sombre", V2SombreColors),
    V2_CLAIR("V2 · Clair", V2ClairColors),
    ML_SOMBRE("Mission Locale · Sombre", MlSombreColors),
    ML_CLAIR("Mission Locale · Clair", MlClairColors),
}

val LocalEmploiGoColors = staticCompositionLocalOf { MlSombreColors }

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
    content: @Composable () -> Unit,
) {
    val c = appTheme.palette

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

    CompositionLocalProvider(LocalEmploiGoColors provides c) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = Typography, // défini dans Type.kt
            content = content,
        )
    }
}