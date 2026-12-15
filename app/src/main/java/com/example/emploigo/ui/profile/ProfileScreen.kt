package com.example.emploigo.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.data.account.Profile
import com.example.emploigo.ui.components.Avatar
import com.example.emploigo.ui.components.AvatarBadge
import com.example.emploigo.ui.components.AvatarBubble
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.signup.AvatarPicker
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

@Composable
fun ProfileRoute(appTheme: AppTheme, onBack: () -> Unit, viewModel: ProfileViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val notSaved = stringResource(R.string.my_profile_avatar_error)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ProfileEffect.AvatarNotSaved -> snackbar.showSnackbar(notSaved)
            }
        }
    }
    Box(Modifier.fillMaxSize().background(EmploiGoTheme.colors.bg)) {
        val picking = state.picking
        if (picking != null) {
            // Grille 09 par-dessus le profil : retour = on garde l'avatar actuel.
            BackHandler { viewModel.onIntent(ProfileIntent.PickerClosed) }
            AvatarPicker(
                selected = picking,
                onPick = { viewModel.onIntent(ProfileIntent.AvatarPicked(it)) },
                onRandom = { viewModel.onIntent(ProfileIntent.RandomAvatar) },
                onConfirm = { viewModel.onIntent(ProfileIntent.ConfirmAvatar) },
                onBack = { viewModel.onIntent(ProfileIntent.PickerClosed) },
                saving = state.saving,
            )
        } else {
            ProfileScreen(state, appTheme, onBack, viewModel::onIntent)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/**
 * Écran 18 « Mon profil » (Figma 382:859) : avatar modifiable et pseudo.
 * Pas encore affichés, faute de route dans l'API : « Modifier le profil » (pseudo), la carte
 * niveau / quêtes (écran 19) et les champs Domaines d'intérêt et Compétences.
 */
@Composable
fun ProfileScreen(state: ProfileUiState, appTheme: AppTheme, onBack: () -> Unit, onIntent: (ProfileIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        BackButton(onBack, Modifier.padding(start = 14.dp, top = 8.dp))
        Column(Modifier.padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.my_profile_title), color = colors.text, fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Spacer(Modifier.height(3.dp))
            Text(stringResource(R.string.my_profile_subtitle), color = colors.textSecondary, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            val profile = state.profile
            when {
                profile != null -> Identity(profile, onIntent)
                state.loading -> CircularProgressIndicator(color = colors.primary, modifier = Modifier.padding(top = 24.dp).align(Alignment.CenterHorizontally))
                state.failed -> ErrorBanner(
                    title = stringResource(R.string.my_profile_error_title),
                    message = stringResource(R.string.my_profile_error_message),
                    appTheme = appTheme,
                    icon = Icons.Outlined.CloudOff,
                    actionLabel = stringResource(R.string.my_profile_retry),
                    onAction = { onIntent(ProfileIntent.Retry) },
                )
            }
        }
    }
}

/** Bulle avatar (pastille crayon, ouvre la grille 09) et pseudo. */
@Composable
private fun Identity(profile: Profile, onIntent: (ProfileIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    val avatar = Avatar.entries.firstOrNull { it.id == profile.avatar } ?: Avatar.entries.first()
    val change = stringResource(R.string.profile_change_avatar)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .clickable(role = Role.Button, onClickLabel = change) { onIntent(ProfileIntent.AvatarClicked) }
                .semantics { contentDescription = change },
        ) {
            AvatarBubble(avatar, 92.dp, AvatarBadge.EDIT)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(profile.username, color = colors.text, fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(stringResource(R.string.my_profile_active), color = colors.textSecondary, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        }
    }
}

@Preview(heightDp = 600)
@Composable
private fun ProfileScreenPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        ProfileScreen(ProfileUiState(profile = Profile("Neo", "AVATAR_1"), loading = false), AppTheme.V2_SOMBRE, {}, {})
    }
}
