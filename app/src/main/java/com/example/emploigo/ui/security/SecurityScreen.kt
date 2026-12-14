package com.example.emploigo.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.emploigo.R
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.security.deletion.DeleteAccountSheet
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Écran 21 « Sécurité du compte » (Figma 387:871), sans la ligne e-mail (hors MVP).
 * [passwordChanged] : vrai au retour d'une modification réussie, pour afficher la confirmation une fois.
 */
@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    passwordChanged: Boolean,
    onPasswordChangedShown: () -> Unit,
) {
    var showDeletion by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val confirmation = stringResource(R.string.security_password_changed)
    // Le snackbar vit dans un scope à part : remettre le drapeau à false relance l'effet,
    // ce qui annulerait l'affichage s'il était fait dans l'effet lui-même.
    val scope = rememberCoroutineScope()
    LaunchedEffect(passwordChanged) {
        if (passwordChanged) {
            scope.launch { snackbar.showSnackbar(confirmation) }
            onPasswordChangedShown()
        }
    }
    Box(Modifier.fillMaxSize().background(EmploiGoTheme.colors.bg)) {
        SecurityContent(onBack, onChangePassword, onDelete = { showDeletion = true })
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) { data ->
            Snackbar(data, containerColor = EmploiGoTheme.colors.surfaceInverse, contentColor = EmploiGoTheme.colors.textInverse)
        }
    }
    if (showDeletion) DeleteAccountSheet(onDismiss = { showDeletion = false })
}

@Composable
private fun SecurityContent(onBack: () -> Unit, onChangePassword: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Spacer(Modifier.height(dimensionResource(R.dimen.screen_top_gap)))
        BackButton(onClick = onBack)
        AuthTitle(stringResource(R.string.security_title), stringResource(R.string.security_subtitle))
        Spacer(Modifier.height(dimensionResource(R.dimen.small_gap)))
        SecurityRow(
            Icons.Outlined.Lock,
            stringResource(R.string.security_password),
            subtitle = stringResource(R.string.security_password_hint),
            onClick = onChangePassword,
        )
        SecurityRow(
            Icons.Outlined.Delete,
            stringResource(R.string.security_delete),
            subtitle = stringResource(R.string.security_delete_hint),
            onClick = onDelete,
            danger = true,
        )
    }
}

@Preview
@Composable
private fun SecurityDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { SecurityContent({}, {}, {}) }
}

@Preview
@Composable
private fun SecurityLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) { SecurityContent({}, {}, {}) }
}
