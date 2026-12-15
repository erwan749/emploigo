package com.example.emploigo.ui.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.data.accessibility.AccessibilityRepository
import com.example.emploigo.data.accessibility.AccessibilitySettings
import com.example.emploigo.data.theme.ThemeRepository
import com.example.emploigo.data.theme.family
import com.example.emploigo.data.theme.isDark
import com.example.emploigo.ui.theme.AppTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Les choix s'appliquent tout de suite à toute l'app et restent gardés sur l'appareil
 * ([ThemeRepository] pour le thème, [AccessibilityRepository] pour l'accessibilité).
 */
class AppearanceViewModel(
    private val themes: ThemeRepository = AppGraph.theme,
    private val accessibility: AccessibilityRepository = AppGraph.accessibility,
) : ViewModel() {
    val state: StateFlow<AppearanceUiState> = combine(themes.theme, accessibility.settings) { theme, a11y -> state(theme, a11y) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, state(themes.theme.value, accessibility.settings.value))

    fun onIntent(intent: AppearanceIntent) {
        when (intent) {
            is AppearanceIntent.FamilySelected -> themes.selectFamily(intent.family)
            is AppearanceIntent.ModeSelected -> themes.selectMode(intent.dark)
            is AppearanceIntent.TextSizeSelected -> accessibility.setTextSize(intent.size)
            is AppearanceIntent.FontSelected -> accessibility.setFont(intent.font)
            is AppearanceIntent.ColorBlindModeChanged -> accessibility.setColorBlindMode(intent.on)
            is AppearanceIntent.ColorBlindnessSelected -> accessibility.setColorBlindness(intent.type)
        }
    }

    private fun state(theme: AppTheme, a11y: AccessibilitySettings) = AppearanceUiState(theme.family, theme.isDark, a11y)
}
