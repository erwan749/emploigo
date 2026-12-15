package com.example.emploigo

import com.example.emploigo.data.accessibility.AccessibilityRepository
import com.example.emploigo.data.accessibility.AccessibilitySettings
import com.example.emploigo.data.accessibility.ColorBlindness
import com.example.emploigo.data.accessibility.MemoryAccessibilityStore
import com.example.emploigo.data.accessibility.ReadingFont
import com.example.emploigo.data.accessibility.TextSize
import com.example.emploigo.data.theme.MemoryThemeStore
import com.example.emploigo.data.theme.ThemeRepository
import com.example.emploigo.ui.appearance.AppearanceIntent
import com.example.emploigo.ui.appearance.AppearanceViewModel
import com.example.emploigo.ui.theme.V2SombreColors
import com.example.emploigo.ui.theme.adaptedFor
import com.example.emploigo.ui.theme.colorBlindGroupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccessibilityTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `premier lancement - taille normale, Inter, daltonien désactivé`() {
        val settings = AccessibilityRepository(MemoryAccessibilityStore()).settings.value
        assertEquals(AccessibilitySettings(), settings)
        assertEquals(TextSize.NORMAL, settings.textSize)
        assertEquals(ReadingFont.STANDARD, settings.font)
        assertFalse(settings.colorBlindMode)
        assertNull(settings.activeColorBlindness)
    }

    @Test
    fun `les réglages sont gardés d'une ouverture à l'autre`() {
        val store = MemoryAccessibilityStore()
        AccessibilityRepository(store).apply {
            setTextSize(TextSize.EXTRA_LARGE)
            setFont(ReadingFont.DYSLEXIA)
            setColorBlindness(ColorBlindness.TRITANOPIA)
        }
        val reopened = AccessibilityRepository(store).settings.value
        assertEquals(TextSize.EXTRA_LARGE, reopened.textSize)
        assertEquals(ReadingFont.DYSLEXIA, reopened.font)
        assertEquals(ColorBlindness.TRITANOPIA, reopened.activeColorBlindness)
    }

    @Test
    fun `valeurs inconnues en stockage - retour aux défauts`() {
        val store = MemoryAccessibilityStore(mutableMapOf("text_size" to "GEANTE", "reading_font" to "??", "color_blind_mode" to "peut-être"))
        assertEquals(AccessibilitySettings(), AccessibilityRepository(store).settings.value)
    }

    @Test
    fun `désactiver le mode daltonien garde la palette choisie pour plus tard`() {
        val repo = AccessibilityRepository(MemoryAccessibilityStore())
        repo.setColorBlindness(ColorBlindness.PROTANOPIA)
        repo.setColorBlindMode(false)
        assertNull(repo.settings.value.activeColorBlindness)
        repo.setColorBlindMode(true)
        assertEquals(ColorBlindness.PROTANOPIA, repo.settings.value.activeColorBlindness)
    }

    @Test
    fun `palette daltonienne - seules les couleurs de groupes changent`() {
        val adapted = V2SombreColors.adaptedFor(ColorBlindness.DEUTERANOPIA)
        assertEquals(colorBlindGroupColors(ColorBlindness.DEUTERANOPIA), listOf(adapted.company1, adapted.company2, adapted.company3, adapted.company4))
        assertEquals(V2SombreColors.copy(company1 = adapted.company1, company2 = adapted.company2, company3 = adapted.company3, company4 = adapted.company4), adapted)
        assertSame(V2SombreColors, V2SombreColors.adaptedFor(null))
    }

    @Test
    fun `écran Apparence - les réglages d'accessibilité s'appliquent tout de suite`() {
        val repo = AccessibilityRepository(MemoryAccessibilityStore())
        val vm = AppearanceViewModel(ThemeRepository(MemoryThemeStore()), repo)
        vm.onIntent(AppearanceIntent.TextSizeSelected(TextSize.LARGE))
        vm.onIntent(AppearanceIntent.FontSelected(ReadingFont.DYSLEXIA))
        vm.onIntent(AppearanceIntent.ColorBlindModeChanged(true))

        val a11y = vm.state.value.accessibility
        assertEquals(TextSize.LARGE, a11y.textSize)
        assertEquals(ReadingFont.DYSLEXIA, a11y.font)
        assertTrue(a11y.colorBlindMode)
        assertEquals(repo.settings.value, a11y)
    }
}
