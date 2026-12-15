package com.example.emploigo.ui.security.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.PasswordRulesList
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/** Écran 21 ter « Mot de passe » (Figma 579:7756). [onDone] : retour à 21 avec la confirmation. */
@Composable
fun ChangePasswordScreen(onBack: () -> Unit, onDone: () -> Unit, viewModel: ChangePasswordViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChangePasswordEffect.Done -> onDone()
            }
        }
    }
    ChangePasswordContent(state, viewModel::onIntent, onBack)
}

@Composable
fun ChangePasswordContent(state: ChangePasswordUiState, onIntent: (ChangePasswordIntent) -> Unit, onBack: () -> Unit) {
    val editable = !state.loading
    val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
    Column(
        Modifier
            .fillMaxSize()
            .background(EmploiGoTheme.colors.bg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Spacer(Modifier.height(dimensionResource(R.dimen.screen_top_gap)))
        BackButton(onClick = onBack)
        AuthTitle(stringResource(R.string.password_title), stringResource(R.string.password_subtitle))
        Spacer(Modifier.height(dimensionResource(R.dimen.small_gap)))

        state.banner?.let {
            AuthErrorMessage(it.text(), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
        }
        AuthTextField(
            value = state.currentPassword,
            onValueChange = { onIntent(ChangePasswordIntent.CurrentChanged(it)) },
            placeholder = stringResource(R.string.password_current),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = state.currentError?.text(),
            enabled = editable,
            keyboardOptions = passwordKeyboard,
        )
        AuthTextField(
            value = state.newPassword,
            onValueChange = { onIntent(ChangePasswordIntent.NewChanged(it)) },
            placeholder = stringResource(R.string.password_new),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = state.newError?.text(),
            enabled = editable,
            keyboardOptions = passwordKeyboard,
        )
        PasswordRulesList(state.passwordMet)
        AuthTextField(
            value = state.confirmation,
            onValueChange = { onIntent(ChangePasswordIntent.ConfirmationChanged(it)) },
            placeholder = stringResource(R.string.password_confirmation),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = if (state.confirmationMismatch) stringResource(R.string.signup_error_mismatch) else null,
            enabled = editable,
            keyboardOptions = passwordKeyboard.copy(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onIntent(ChangePasswordIntent.Submit) }),
            onFocusLost = { onIntent(ChangePasswordIntent.ConfirmationLeft) },
        )
        Spacer(Modifier.height(dimensionResource(R.dimen.small_gap)))
        PrimaryButton(
            text = stringResource(R.string.password_submit),
            onClick = { onIntent(ChangePasswordIntent.Submit) },
            enabled = state.canSubmit,
            loading = state.loading,
        )
        Spacer(Modifier.height(dimensionResource(R.dimen.section_gap)))
    }
}

@Preview
@Composable
private fun ChangePasswordDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { ChangePasswordContent(ChangePasswordUiState(), {}, {}) }
}

@Preview
@Composable
private fun ChangePasswordLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) { ChangePasswordContent(ChangePasswordUiState(newPassword = "Soleil"), {}, {}) }
}
