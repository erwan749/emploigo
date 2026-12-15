package com.example.emploigo.ui.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthCheckbox
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.UsernameRulesList
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.AvatarBadge
import com.example.emploigo.ui.components.AvatarBubble
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/**
 * Écran 08 « Personnalise ton profil » (Figma 384:438) : avatar (attribué au hasard, modifiable
 * par l'écran 09) et pseudo. « Créer mon compte » crée le compte et ouvre la session.
 * Les blocs facultatifs « Domaines d'intérêt » et « Compétences » de la maquette relèvent d'une
 * autre US (pop-ups 08a et 08b) : ils ne sont pas encore affichés.
 */
@Composable
fun SignupProfileScreen(state: SignupUiState, onIntent: (SignupIntent) -> Unit, onBack: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val required = stringResource(R.string.auth_required)
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        // En-tête fixe
        BackButton(onBack, Modifier.padding(start = 24.dp, top = 8.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            AuthTitle(stringResource(R.string.profile_title), stringResource(R.string.profile_subtitle), titleSize = 24)

            // Bloc avatar : toucher la bulle ouvre l'écran 09.
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surface, shape)
                    .border(1.dp, colors.textSecondary, shape)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.profile_change_avatar)) {
                        onIntent(SignupIntent.OpenAvatarPicker)
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarBubble(state.avatar, 84.dp, AvatarBadge.EDIT)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.profile_avatar), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(stringResource(R.string.profile_avatar_hint), color = colors.text, fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.profile_username), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                AuthTextField(
                    value = state.username,
                    onValueChange = { onIntent(SignupIntent.UsernameChanged(it)) },
                    placeholder = stringResource(R.string.profile_username_placeholder),
                    icon = Icons.Outlined.PersonOutline,
                    error = when {
                        state.usernameError != null -> state.usernameError.text()
                        state.usernameMissing -> required
                        state.usernameInvalid -> stringResource(R.string.profile_username_rule)
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onFocusLost = { onIntent(SignupIntent.UsernameLeft) },
                )
                UsernameRulesList(state.usernameMet)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.favorite, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.profile_username_private), color = colors.text, fontFamily = Inter, fontSize = 13.sp)
                }
            }

            if (state.fromGoogle) {
                // Inscription Google : l'écran 06 (et sa case CGU) n'a pas été vu.
                HorizontalDivider(color = colors.textSecondary)
                AuthCheckbox(state.termsAccepted, { onIntent(SignupIntent.TermsChanged(it)) }) {
                    Text(stringResource(R.string.signup_terms), color = colors.text, fontFamily = Inter, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
            if (state.error != null) AuthErrorMessage(state.error.text(), Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        // Barre d'actions fixe (trait supérieur `textSecondary`).
        HorizontalDivider(color = colors.textSecondary)
        PrimaryButton(
            text = stringResource(R.string.profile_create),
            onClick = { onIntent(SignupIntent.CreateAccount) },
            enabled = state.canCreateAccount,
            loading = state.loading,
            modifier = Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
        )
    }
}
