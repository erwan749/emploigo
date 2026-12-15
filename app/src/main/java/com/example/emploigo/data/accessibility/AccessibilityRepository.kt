package com.example.emploigo.data.accessibility

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** « Taille du texte » de l'écran 20 : multiplie toutes les tailles de texte de l'app. */
enum class TextSize(val scale: Float) { SMALL(0.9f), NORMAL(1f), LARGE(1.15f), EXTRA_LARGE(1.3f) }

/** « Police de lecture » : Inter (standard) ou Lexend (adaptée à la dyslexie). */
enum class ReadingFont { STANDARD, DYSLEXIA }

/** Palette adaptée du « Mode daltonien ». */
enum class ColorBlindness { PROTANOPIA, DEUTERANOPIA, TRITANOPIA }

/** Réglages d'accessibilité ; [colorBlindness] ne s'applique que si [colorBlindMode] est activé. */
data class AccessibilitySettings(
    val textSize: TextSize = TextSize.NORMAL,
    val font: ReadingFont = ReadingFont.STANDARD,
    val colorBlindMode: Boolean = false,
    val colorBlindness: ColorBlindness = ColorBlindness.DEUTERANOPIA,
) {
    /** Palette réellement appliquée, ou null si le mode daltonien est désactivé. */
    val activeColorBlindness: ColorBlindness? get() = colorBlindness.takeIf { colorBlindMode }
}

/** Où les réglages sont gardés : une valeur texte par clé. */
interface AccessibilityStore {
    fun read(key: String): String?
    fun save(key: String, value: String)
}

/** Sur l'appareil, avec le thème (préférences privées « appearance »). */
class PrefsAccessibilityStore(context: Context) : AccessibilityStore {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    override fun read(key: String): String? = prefs.getString(key, null)
    override fun save(key: String, value: String) = prefs.edit().putString(key, value).apply()
}

/** En mémoire, pour les tests. */
class MemoryAccessibilityStore(val saved: MutableMap<String, String> = mutableMapOf()) : AccessibilityStore {
    override fun read(key: String) = saved[key]
    override fun save(key: String, value: String) { saved[key] = value }
}

/**
 * Réglages d'accessibilité de toute l'app, gardés d'une ouverture à l'autre. Une valeur inconnue
 * ou un stockage illisible ramène la valeur par défaut (taille normale, Inter, daltonien désactivé).
 */
class AccessibilityRepository(private val store: AccessibilityStore) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AccessibilitySettings> = _settings.asStateFlow()

    fun setTextSize(size: TextSize) = change { it.copy(textSize = size) }
    fun setFont(font: ReadingFont) = change { it.copy(font = font) }
    fun setColorBlindMode(on: Boolean) = change { it.copy(colorBlindMode = on) }

    /** Choisir une palette l'active aussi. */
    fun setColorBlindness(type: ColorBlindness) = change { it.copy(colorBlindness = type, colorBlindMode = true) }

    private fun change(transform: (AccessibilitySettings) -> AccessibilitySettings) {
        _settings.update(transform)
        val s = _settings.value
        runCatching {
            store.save(KEY_SIZE, s.textSize.name)
            store.save(KEY_FONT, s.font.name)
            store.save(KEY_COLOR_BLIND, s.colorBlindMode.toString())
            store.save(KEY_COLOR_BLINDNESS, s.colorBlindness.name)
        }
    }

    private fun load(): AccessibilitySettings {
        val default = AccessibilitySettings()
        fun read(key: String) = runCatching { store.read(key) }.getOrNull()
        return AccessibilitySettings(
            textSize = TextSize.entries.firstOrNull { it.name == read(KEY_SIZE) } ?: default.textSize,
            font = ReadingFont.entries.firstOrNull { it.name == read(KEY_FONT) } ?: default.font,
            colorBlindMode = read(KEY_COLOR_BLIND)?.toBooleanStrictOrNull() ?: default.colorBlindMode,
            colorBlindness = ColorBlindness.entries.firstOrNull { it.name == read(KEY_COLOR_BLINDNESS) } ?: default.colorBlindness,
        )
    }

    private companion object {
        const val KEY_SIZE = "text_size"
        const val KEY_FONT = "reading_font"
        const val KEY_COLOR_BLIND = "color_blind_mode"
        const val KEY_COLOR_BLINDNESS = "color_blindness"
    }
}
