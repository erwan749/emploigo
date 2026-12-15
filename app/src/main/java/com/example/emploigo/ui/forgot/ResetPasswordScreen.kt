package com.example.emploigo.ui.forgot

import androidx.compose.foundation.background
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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

/**
 * Écran « Nouveau mot de passe », ouvert par le lien reçu après l'écran 05. Pas de maquette dédiée :
 * il reprend l'en-tête de l'écran 05 et les champs de l'écran 21 ter (nouveau mot de passe, ses
 * critères, confirmation). [onDone] : connexion ; [onRequestNewLink] : écran 05.
 */
@Composable
fun ResetPasswordScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onRequestNewLink: () -> Unit,
    viewModel: ResetPasswordViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ResetPasswordEffect.Done -> onDone()
                ResetPasswordEffect.RequestNewLink -> onRequestNewLink()
            }
        }
    }
    ResetPasswordContent(state, viewModel::onIntent, onBack)
}

@Composable
fun ResetPasswordContent(state: ResetPasswordUiState, onIntent: (ResetPasswordIntent) -> Unit, onBack: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val passwordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        BackButton(onBack, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(36.dp))
        AuthTitle(stringResource(R.string.reset_title), stringResource(R.string.reset_subtitle))
        Spacer(Modifier.height(28.dp))

        val problem = state.linkProblem
        if (problem != null) {
            // Lien inutilisable : un message clair et le moyen d'en demander un autre (US 76).
            AuthErrorMessage(stringResource(problem.textId()), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
            Spacer(Modifier.height(24.dp))
            PrimaryButton(text = stringResource(R.string.reset_new_link), onClick = { onIntent(ResetPasswordIntent.NewLinkClicked) })
            Spacer(Modifier.height(24.dp))
            return@Column
        }

        state.banner?.let {
            AuthErrorMessage(it.text(), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
            Spacer(Modifier.height(16.dp))
        }
        AuthTextField(
            value = state.password,
            onValueChange = { onIntent(ResetPasswordIntent.PasswordChanged(it)) },
            placeholder = stringResource(R.string.password_new),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = state.passwordError?.text(),
            enabled = !state.loading,
            keyboardOptions = passwordKeyboard,
        )
        Spacer(Modifier.height(12.dp))
        PasswordRulesList(state.passwordMet)
        Spacer(Modifier.height(20.dp))
        AuthTextField(
            value = state.confirmation,
            onValueChange = { onIntent(ResetPasswordIntent.ConfirmationChanged(it)) },
            placeholder = stringResource(R.string.password_confirmation),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = if (state.confirmationMismatch) stringResource(R.string.signup_error_mismatch) else null,
            enabled = !state.loading,
            keyboardOptions = passwordKeyboard.copy(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onIntent(ResetPasswordIntent.Submit) }),
            onFocusLost = { onIntent(ResetPasswordIntent.ConfirmationLeft) },
        )
        Spacer(Modifier.height(28.dp))
        PrimaryButton(
            text = stringResource(R.string.reset_submit),
            onClick = { onIntent(ResetPasswordIntent.Submit) },
            enabled = state.canSubmit,
            loading = state.loading,
        )
        Spacer(Modifier.height(24.dp))
    }
}

private fun LinkProblem.textId() = when (this) {
    LinkProblem.INVALID -> R.string.reset_error_invalid
    LinkProblem.EXPIRED -> R.string.reset_error_expired
    LinkProblem.USED -> R.string.reset_error_used
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun ResetPasswordDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { ResetPasswordContent(ResetPasswordUiState(password = "Soleil"), {}, {}) }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun ResetPasswordExpiredPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) { ResetPasswordContent(ResetPasswordUiState(linkProblem = LinkProblem.EXPIRED), {}, {}) }
}
