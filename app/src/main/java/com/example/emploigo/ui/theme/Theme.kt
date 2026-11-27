package com.example.emploigo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Les 4 thèmes disponibles (un par palette). `label` est affiché dans le sélecteur. */
enum class AppTheme(val label: String, val palette: EmploiGoColors) {
    V2_SOMBRE("V2 · Sombre", V2SombreColors),
    V2_CLAIR("V2 · Clair", V2ClairColors),
    ML_SOMBRE("Mission Locale · Sombre", MlSombreColors),
    ML_CLAIR("Mission Locale · Clair", MlClairColors),
}

/** Palette courante, transmise à tous les composables enfants sans la passer en paramètre. */
val LocalEmploiGoColors = staticCompositionLocalOf { MlSombreColors }

/** Accès aux tokens : EmploiGoTheme.colors.primary, EmploiGoTheme.colors.surface... */
object EmploiGoTheme {
    val colors: EmploiGoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalEmploiGoColors.current
}

/**
 * Thème de l'app, à mettre autour de chaque écran et de chaque Preview.
 * Fournit nos couleurs ([EmploiGoTheme.colors]) et les applique aussi aux composants Material 3.
 */
@Composable
fun EmploiGoTheme(
    appTheme: AppTheme = AppTheme.ML_SOMBRE,
    content: @Composable () -> Unit,
) {
    val c = appTheme.palette

    // Pont vers Material 3 : les composants Material (Button, Text...) reprennent nos couleurs.
    // surfaceContainer* : Card (Highest) = surface ; Dialog, menus, volets (High, Container, Low) = panel (opaque).
    // Sans ces lignes, Material 3 utilise ses couleurs par défaut (violet) pour les Card et les Dialog.
    // surfaceTint transparent : pas de voile coloré ajouté sur les surfaces surélevées.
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
            surfaceTint = Color.Transparent,
            surfaceBright = c.surface,
            surfaceDim = c.surface,
            surfaceContainerLowest = c.surface,
            surfaceContainerLow = c.panel,
            surfaceContainer = c.panel,
            surfaceContainerHigh = c.panel,
            surfaceContainerHighest = c.surface,
            inverseSurface = c.surfaceInverse,
            inverseOnSurface = c.textInverse,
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
            surfaceTint = Color.Transparent,
            surfaceBright = c.surface,
            surfaceDim = c.surface,
            surfaceContainerLowest = c.surface,
            surfaceContainerLow = c.panel,
            surfaceContainer = c.panel,
            surfaceContainerHigh = c.panel,
            surfaceContainerHighest = c.surface,
            inverseSurface = c.surfaceInverse,
            inverseOnSurface = c.textInverse,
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