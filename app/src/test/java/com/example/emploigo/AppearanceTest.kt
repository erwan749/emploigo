package com.example.emploigo

import com.example.emploigo.data.account.Profile
import com.example.emploigo.data.accessibility.AccessibilityRepository
import com.example.emploigo.data.accessibility.MemoryAccessibilityStore
import com.example.emploigo.data.theme.MemoryThemeStore
import com.example.emploigo.data.theme.ThemeFamily
import com.example.emploigo.data.theme.ThemeRepository
import com.example.emploigo.ui.appearance.AppearanceIntent
import com.example.emploigo.ui.appearance.AppearanceUiState
import com.example.emploigo.ui.appearance.AppearanceViewModel
import com.example.emploigo.ui.settings.SettingsIntent
import com.example.emploigo.ui.settings.SettingsViewModel
import com.example.emploigo.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Thème (famille + clair / sombre), écran Apparence et feuille Paramètres. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `premier lancement - V2 sombre par défaut`() {
        assertEquals(AppTheme.V2_SOMBRE, ThemeRepository(MemoryThemeStore()).theme.value)
    }

    @Test
    fun `nom inconnu en stockage - retour au défaut`() {
        assertEquals(AppTheme.V2_SOMBRE, ThemeRepository(MemoryThemeStore("ANCIEN_THEME")).theme.value)
    }

    @Test
    fun `le thème choisi est gardé d'une ouverture à l'autre`() {
        val store = MemoryThemeStore()
        ThemeRepository(store).selectFamily(ThemeFamily.MISSION_LOCALE)
        assertEquals(AppTheme.ML_SOMBRE, ThemeRepository(store).theme.value)
    }

    @Test
    fun `bouton de l'en-tête - bascule clair et sombre sans changer de famille`() {
        val themes = ThemeRepository(MemoryThemeStore(AppTheme.ML_SOMBRE.name))
        themes.toggleMode()
        assertEquals(AppTheme.ML_CLAIR, themes.theme.value)
        themes.toggleMode()
        assertEquals(AppTheme.ML_SOMBRE, themes.theme.value)
    }

    @Test
    fun `changer de famille garde le mode en cours`() {
        val themes = ThemeRepository(MemoryThemeStore(AppTheme.V2_CLAIR.name))
        themes.selectFamily(ThemeFamily.MISSION_LOCALE)
        assertEquals(AppTheme.ML_CLAIR, themes.theme.value)
    }

    @Test
    fun `écran Apparence - les choix s'appliquent tout de suite`() {
        val themes = ThemeRepository(MemoryThemeStore())
        val vm = AppearanceViewModel(themes, AccessibilityRepository(MemoryAccessibilityStore()))
        assertEquals(AppearanceUiState(ThemeFamily.V2, dark = true), vm.state.value)
        vm.onIntent(AppearanceIntent.ModeSelected(dark = false))
        vm.onIntent(AppearanceIntent.FamilySelected(ThemeFamily.MISSION_LOCALE))
        assertEquals(AppTheme.ML_CLAIR, themes.theme.value)
        assertEquals(AppearanceUiState(ThemeFamily.MISSION_LOCALE, dark = false), vm.state.value)
    }

    @Test
    fun `écran Apparence - suit aussi le bouton de l'en-tête`() {
        val themes = ThemeRepository(MemoryThemeStore())
        val vm = AppearanceViewModel(themes, AccessibilityRepository(MemoryAccessibilityStore()))
        themes.toggleMode()
        assertEquals(AppearanceUiState(ThemeFamily.V2, dark = false), vm.state.value)
    }

    @Test
    fun `Paramètres - le pseudo et l'avatar s'affichent une fois chargés`() {
        val vm = SettingsViewModel(FakeProfiles(Result.success(Profile("Neo", "AVATAR_1"))))
        vm.onIntent(SettingsIntent.Opened)
        assertEquals(Profile("Neo", "AVATAR_1"), vm.state.value.profile)
    }

    @Test
    fun `Paramètres - sans réseau, la carte profil reste cachée`() {
        val vm = SettingsViewModel(FakeProfiles(Result.failure(IOException("hors ligne"))))
        vm.onIntent(SettingsIntent.Opened)
        assertNull(vm.state.value.profile)
    }
}
