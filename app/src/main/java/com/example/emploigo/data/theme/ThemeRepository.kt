package com.example.emploigo.data.theme

import android.content.Context
import com.example.emploigo.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Famille de couleurs choisie sur l'écran Apparence ; le bouton de l'en-tête bascule seulement clair / sombre. */
enum class ThemeFamily { V2, MISSION_LOCALE }

val AppTheme.family: ThemeFamily
    get() = when (this) {
        AppTheme.V2_SOMBRE, AppTheme.V2_CLAIR -> ThemeFamily.V2
        AppTheme.ML_SOMBRE, AppTheme.ML_CLAIR -> ThemeFamily.MISSION_LOCALE
    }

val AppTheme.isDark: Boolean get() = palette.isDark

fun appThemeOf(family: ThemeFamily, dark: Boolean): AppTheme = when (family) {
    ThemeFamily.V2 -> if (dark) AppTheme.V2_SOMBRE else AppTheme.V2_CLAIR
    ThemeFamily.MISSION_LOCALE -> if (dark) AppTheme.ML_SOMBRE else AppTheme.ML_CLAIR
}

/** Où le thème est gardé : le nom de l'[AppTheme] choisi. */
interface ThemeStore {
    fun read(): String?
    fun save(name: String)
}

/** Sur l'appareil (préférences privées de l'app). */
class PrefsThemeStore(context: Context) : ThemeStore {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    override fun read(): String? = prefs.getString(KEY, null)
    override fun save(name: String) = prefs.edit().putString(KEY, name).apply()

    private companion object {
        const val KEY = "theme"
    }
}

/** En mémoire, pour les tests. */
class MemoryThemeStore(var saved: String? = null) : ThemeStore {
    override fun read() = saved
    override fun save(name: String) { saved = name }
}

/**
 * Thème de toute l'app, gardé d'une ouverture à l'autre. V2 sombre par défaut ; un nom inconnu
 * (ancienne version) ou un stockage illisible ramène au défaut.
 */
class ThemeRepository(private val store: ThemeStore) {
    private val _theme = MutableStateFlow(
        runCatching { store.read() }.getOrNull()
            ?.let { name -> AppTheme.entries.firstOrNull { it.name == name } }
            ?: DEFAULT,
    )
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    /** Écran Apparence : garde le mode clair ou sombre en cours. */
    fun selectFamily(family: ThemeFamily) = set(appThemeOf(family, _theme.value.isDark))

    /** Écran Apparence : garde la famille en cours. */
    fun selectMode(dark: Boolean) = set(appThemeOf(_theme.value.family, dark))

    /** Bouton de l'en-tête. */
    fun toggleMode() = selectMode(!_theme.value.isDark)

    private fun set(theme: AppTheme) {
        _theme.value = theme
        runCatching { store.save(theme.name) }
    }

    companion object {
        val DEFAULT = AppTheme.V2_SOMBRE
    }
}
