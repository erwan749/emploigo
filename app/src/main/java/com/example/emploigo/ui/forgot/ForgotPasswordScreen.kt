package com.example.emploigo.ui.forgot

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.InfoNotice
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/** Écran 05 « Mot de passe oublié » (Figma 384:349) branché sur son ViewModel. */
@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, viewModel: ForgotPasswordViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    ForgotPasswordContent(state, viewModel::onIntent, onBack)
}

@Composable
fun ForgotPasswordContent(state: ForgotPasswordUiState, onIntent: (ForgotPasswordIntent) -> Unit, onBack: () -> Unit) {
    val colors = EmploiGoTheme.colors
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
        AuthTitle(stringResource(R.string.forgot_title), stringResource(R.string.forgot_subtitle))
        Spacer(Modifier.height(28.dp))

        if (state.sent) {
            InfoNotice(stringResource(R.string.forgot_sent_title), stringResource(R.string.forgot_sent))
            Spacer(Modifier.height(16.dp))
        }
        AuthTextField(
            value = state.email,
            onValueChange = { onIntent(ForgotPasswordIntent.EmailChanged(it)) },
            placeholder = stringResource(R.string.auth_email),
            icon = Icons.Outlined.MailOutline,
            error = when {
                state.emailMissing -> stringResource(R.string.auth_required)
                state.emailInvalid -> stringResource(R.string.signup_error_email)
                else -> null
            },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onIntent(ForgotPasswordIntent.Submit) }),
            onFocusLost = { onIntent(ForgotPasswordIntent.EmailLeft) },
        )
        Spacer(Modifier.height(24.dp))
        if (state.error != null) {
            AuthErrorMessage(state.error.text(), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
            Spacer(Modifier.height(16.dp))
        }
        PrimaryButton(
            text = stringResource(R.string.forgot_submit),
            onClick = { onIntent(ForgotPasswordIntent.Submit) },
            enabled = state.canSubmit,
            loading = state.loading,
        )
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.forgot_back_to_login),
                modifier = Modifier.clickable(role = Role.Button, onClick = onBack).padding(12.dp),
                color = colors.link,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                textDecoration = TextDecoration.Underline,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun ForgotPasswordDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { ForgotPasswordContent(ForgotPasswordUiState(), {}, {}) }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun ForgotPasswordSentPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) {
        ForgotPasswordContent(ForgotPasswordUiState(email = "neo@exemple.fr", sent = true), {}, {})
    }
}
