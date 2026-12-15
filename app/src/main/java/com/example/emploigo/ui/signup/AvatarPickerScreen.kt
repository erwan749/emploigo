package com.example.emploigo.ui.signup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.emploigo.R
import com.example.emploigo.ui.components.Avatar
import com.example.emploigo.ui.components.AvatarBadge
import com.example.emploigo.ui.components.AvatarBubble
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.components.SecondaryButton
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Écran 09 « Choisis ton avatar » (Figma 382:108) : grille des 8 avatars, « Avatar au hasard »,
 * « Valider cet avatar ». La bulle « Personnalisé » (écran 09a, création d'avatar) relève d'une
 * autre US et n'est pas encore affichée.
 */
@Composable
fun AvatarPickerScreen(state: SignupUiState, onIntent: (SignupIntent) -> Unit, onBack: () -> Unit) {
    AvatarPicker(
        selected = state.pendingAvatar,
        onPick = { onIntent(SignupIntent.AvatarPicked(it)) },
        onRandom = { onIntent(SignupIntent.RandomAvatar) },
        onConfirm = { onIntent(SignupIntent.ConfirmAvatar) },
        onBack = onBack,
    )
}

/**
 * Contenu de l'écran 09, sans état : utilisé par l'inscription et par « Mon profil » (écran 18).
 * [saving] désactive « Valider cet avatar » pendant l'envoi.
 */
@Composable
fun AvatarPicker(
    selected: Avatar?,
    onPick: (Avatar) -> Unit,
    onRandom: () -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    saving: Boolean = false,
) {
    val colors = EmploiGoTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
        BackButton(onBack, Modifier.padding(top = 8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(36.dp))
            AuthTitle(stringResource(R.string.avatar_title), stringResource(R.string.avatar_subtitle))
            Spacer(Modifier.height(28.dp))
            // Grille de 3 colonnes fixes : gauche, centre, droite. Une ligne incomplète garde
            // l'alignement des colonnes (pas de trou au milieu).
            val columns = listOf(Alignment.CenterStart, Alignment.Center, Alignment.CenterEnd)
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Avatar.entries.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        columns.forEachIndexed { index, alignment ->
                            Box(Modifier.weight(1f), contentAlignment = alignment) {
                                val avatar = row.getOrNull(index) ?: return@Box
                                val isSelected = avatar == selected
                                AvatarBubble(
                                    avatar = avatar,
                                    size = 96.dp,
                                    badge = if (isSelected) AvatarBadge.SELECTED else AvatarBadge.NONE,
                                    // Pas de découpe en cercle ici : la pastille ✓ déborde de la bulle.
                                    modifier = Modifier.selectable(
                                        selected = isSelected,
                                        interactionSource = null,
                                        indication = ripple(bounded = false, radius = 48.dp),
                                        role = Role.RadioButton,
                                    ) { onPick(avatar) },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        SecondaryButton(
            text = stringResource(R.string.avatar_random),
            onClick = onRandom,
            leading = { Icon(Icons.Filled.Shuffle, contentDescription = null, tint = colors.text, modifier = Modifier.size(18.dp)) },
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = stringResource(R.string.avatar_confirm),
            onClick = onConfirm,
            loading = saving,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}
