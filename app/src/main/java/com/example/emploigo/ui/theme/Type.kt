package com.example.emploigo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.emploigo.R

val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono_extrabold, FontWeight.ExtraBold))

/** Police standard des textes courants. */
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

/** Lexend (police à graisse variable, licence OFL) : option « Adaptée à la dyslexie » de l'écran 20. */
private fun lexend(weight: FontWeight) =
    Font(R.font.lexend, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val LexendFamily = FontFamily(
    lexend(FontWeight.Normal),
    lexend(FontWeight.Medium),
    lexend(FontWeight.SemiBold),
    lexend(FontWeight.Bold),
)

/** Police de lecture choisie sur l'écran 20, fournie par EmploiGoTheme. */
val LocalReadingFont = staticCompositionLocalOf { InterFamily }

/**
 * Police des textes courants : Inter, ou Lexend si la police adaptée à la dyslexie est choisie.
 * Les titres en JetBrains Mono ne changent pas.
 */
val Inter: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalReadingFont.current

// Set of Material typography styles to start with
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
    /* Other default text styles to override
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
    */
)