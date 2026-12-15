package com.example.emploigo.ui.profile

import com.example.emploigo.data.account.Profile
import com.example.emploigo.ui.components.Avatar

/**
 * Écran 18 « Mon profil » : état, intentions et effets (MVI).
 * [picking] : la grille 09 est ouverte, avec l'avatar en cours de choix.
 */
data class ProfileUiState(
    val profile: Profile? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val picking: Avatar? = null,
    val saving: Boolean = false,
)

sealed interface ProfileIntent {
    data object Retry : ProfileIntent
    /** Tap sur la bulle avatar (pastille crayon) : ouvre la grille 09. */
    data object AvatarClicked : ProfileIntent
    data class AvatarPicked(val avatar: Avatar) : ProfileIntent
    data object RandomAvatar : ProfileIntent
    data object ConfirmAvatar : ProfileIntent
    /** Retour depuis la grille : rien n'est changé. */
    data object PickerClosed : ProfileIntent
}

sealed interface ProfileEffect {
    /** L'avatar n'a pas pu être enregistré : la grille reste ouverte. */
    data object AvatarNotSaved : ProfileEffect
}
