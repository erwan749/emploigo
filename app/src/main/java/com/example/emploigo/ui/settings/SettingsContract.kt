package com.example.emploigo.ui.settings

import com.example.emploigo.data.account.Profile

/**
 * Feuille 22 « Paramètres » : état et intentions (MVI).
 * [profile] null tant qu'il n'est pas chargé ou si le chargement a échoué : la carte profil est cachée.
 */
data class SettingsUiState(val profile: Profile? = null)

sealed interface SettingsIntent {
    /** La feuille s'ouvre : (re)charge le pseudo et l'avatar. */
    data object Opened : SettingsIntent
}
