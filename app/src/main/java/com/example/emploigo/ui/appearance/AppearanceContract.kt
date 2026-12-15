package com.example.emploigo.ui.appearance

import com.example.emploigo.data.accessibility.AccessibilitySettings
import com.example.emploigo.data.accessibility.ColorBlindness
import com.example.emploigo.data.accessibility.ReadingFont
import com.example.emploigo.data.accessibility.TextSize
import com.example.emploigo.data.theme.ThemeFamily

/** Écran 20 « Apparence » : état et intentions (MVI). */
data class AppearanceUiState(
    val family: ThemeFamily,
    val dark: Boolean,
    val accessibility: AccessibilitySettings = AccessibilitySettings(),
)

sealed interface AppearanceIntent {
    data class FamilySelected(val family: ThemeFamily) : AppearanceIntent
    data class ModeSelected(val dark: Boolean) : AppearanceIntent
    data class TextSizeSelected(val size: TextSize) : AppearanceIntent
    data class FontSelected(val font: ReadingFont) : AppearanceIntent
    data class ColorBlindModeChanged(val on: Boolean) : AppearanceIntent
    data class ColorBlindnessSelected(val type: ColorBlindness) : AppearanceIntent
}
