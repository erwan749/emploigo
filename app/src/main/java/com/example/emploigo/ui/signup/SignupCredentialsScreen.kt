package com.example.emploigo.ui.signup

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthCheckbox
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.PasswordRulesList
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/** Écran 06 « Créer un compte » (Figma 382:79) : e-mail, mot de passe, confirmation, CGU. */
@Composable
fun SignupCredentialsScreen(state: SignupUiState, onIntent: (SignupIntent) -> Unit, onBack: () -> Unit, onLogin: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val required = stringResource(R.string.auth_required)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        BackButton(onBack, Modifier.padding(top = 8.dp).padding(start = 0.dp))
        Spacer(Modifier.height(36.dp))
        AuthTitle(stringResource(R.string.signup_title), stringResource(R.string.signup_subtitle))
        Spacer(Modifier.height(28.dp))

        AuthTextField(
            value = state.email,
            onValueChange = { onIntent(SignupIntent.EmailChanged(it)) },
            placeholder = stringResource(R.string.auth_email),
            icon = Icons.Outlined.MailOutline,
            error = when {
                state.emailMissing -> required
                state.emailInvalid -> stringResource(R.string.signup_error_email)
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            onFocusLost = { onIntent(SignupIntent.EmailLeft) },
        )
        Spacer(Modifier.height(16.dp))
        AuthTextField(
            value = state.password,
            onValueChange = { onIntent(SignupIntent.PasswordChanged(it)) },
            placeholder = stringResource(R.string.auth_password),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = if (state.passwordMissing) required else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            onFocusLost = { onIntent(SignupIntent.PasswordLeft) },
        )
        Spacer(Modifier.height(12.dp))
        PasswordRulesList(state.passwordMet)
        Spacer(Modifier.height(20.dp))
        AuthTextField(
            value = state.confirmation,
            onValueChange = { onIntent(SignupIntent.ConfirmationChanged(it)) },
            placeholder = stringResource(R.string.signup_confirmation),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = when {
                state.confirmationMissing -> required
                state.confirmationMismatch -> stringResource(R.string.signup_error_mismatch)
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onFocusLost = { onIntent(SignupIntent.ConfirmationLeft) },
        )
        Spacer(Modifier.height(24.dp))
        AuthCheckbox(state.termsAccepted, { onIntent(SignupIntent.TermsChanged(it)) }) {
            Text(stringResource(R.string.signup_terms), color = colors.text, fontFamily = Inter, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Spacer(Modifier.height(32.dp))

        if (state.error != null) {
            AuthErrorMessage(state.error.text(), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
            Spacer(Modifier.height(16.dp))
        }
        PrimaryButton(
            text = stringResource(R.string.signup_continue),
            onClick = { onIntent(SignupIntent.SubmitCredentials) },
            enabled = state.canSubmitCredentials,
            loading = state.loading,
        )
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                buildAnnotatedString {
                    append(stringResource(R.string.signup_has_account))
                    append(" ")
                    withStyle(SpanStyle(color = colors.link, textDecoration = TextDecoration.Underline)) {
                        append(stringResource(R.string.signup_login))
                    }
                },
                modifier = Modifier.clickable(onClick = onLogin).padding(12.dp),
                color = colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
