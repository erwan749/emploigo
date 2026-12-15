package com.example.emploigo.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.BuildConfig
import com.example.emploigo.R
import com.example.emploigo.data.account.Profile
import com.example.emploigo.ui.components.Avatar
import com.example.emploigo.ui.components.AvatarBadge
import com.example.emploigo.ui.components.AvatarBubble
import com.example.emploigo.ui.components.EmploiGoSheet
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono


/**
 * Feuille 22 « Paramètres » (Figma 486:1888), ouverte par l'onglet « Paramètres » de la barre du bas.
 * Se ferme par la croix, le chevron, un glissement, le voile ou le retour (onDismiss).
 *
 * Pas encore affichés : les liens légaux (pas encore d'adresse pour la politique de
 * confidentialité ni les CGU).
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsSheet(
    onDismiss: () -> Unit,
    onProfile: () -> Unit,
    onAppearance: () -> Unit,
    onSecurity: () -> Unit,
    onLogout: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.onIntent(SettingsIntent.Opened) }
    EmploiGoSheet(onDismissRequest = onDismiss, handle = true) {
        SettingsContent(state, onDismiss, onProfile, onAppearance, onSecurity, onLogout)
    }
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onDismiss: () -> Unit,
    onProfile: () -> Unit,
    onAppearance: () -> Unit,
    onSecurity: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.settings_title),
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_close), tint = colors.text, modifier = Modifier.size(18.dp))
            }
        }
        state.profile?.let { ProfileCard(it, onProfile) }
        Group(stringResource(R.string.settings_group_app)) {
            SettingsRow(Icons.Outlined.Palette, stringResource(R.string.settings_appearance), onAppearance)
        }
        Group(stringResource(R.string.settings_group_account)) {
            SettingsRow(Icons.Outlined.Shield, stringResource(R.string.settings_security), onSecurity)
            SettingsRow(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.settings_logout), onLogout, chevron = false)
        }
        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            modifier = Modifier.fillMaxWidth(),
            color = colors.text,
            fontFamily = Inter,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** « Bouton - Mon profil » : avatar, pseudo et « Voir et modifier mon profil » ; ouvre l'écran 18. */
@Composable
private fun ProfileCard(profile: Profile, onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.bg, shape)
            .border(1.dp, colors.borderSubtle, shape)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar.entries.firstOrNull { it.id == profile.avatar }?.let { AvatarBubble(it, 56.dp, AvatarBadge.NONE) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(profile.username, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(stringResource(R.string.settings_profile_hint), color = colors.textSecondary, fontFamily = Inter, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
    }
}

/** Groupe titré en capitales (« APPLICATION », « COMPTE »). */
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = EmploiGoTheme.colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
        content()
    }
}

/** Ligne de la feuille : icône 18, libellé 15, chevron éventuel ; fond `bg`, coins de 14. */
@Composable
private fun SettingsRow(icon: ImageVector, label: String, onClick: () -> Unit, chevron: Boolean = true) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.bg, shape)
            .border(1.dp, colors.borderSubtle, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(18.dp))
        Text(label, modifier = Modifier.weight(1f), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        if (chevron) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
    }
}

private val previewProfile = Profile("Neo", "AVATAR_1")

@Preview
@Composable
private fun SettingsDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Box(Modifier.background(EmploiGoTheme.colors.surface)) { SettingsContent(SettingsUiState(previewProfile), {}, {}, {}, {}, {}) }
    }
}

@Preview
@Composable
private fun SettingsLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) {
        Box(Modifier.background(Color.White)) { SettingsContent(SettingsUiState(), {}, {}, {}, {}, {}) }
    }
}
