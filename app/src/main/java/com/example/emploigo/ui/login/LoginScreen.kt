package com.example.emploigo.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.ui.res.dimensionResource
import com.example.emploigo.ui.security.textSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.ui.auth.requestGoogleIdToken
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthCheckbox
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.GoogleMark
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.components.SecondaryButton
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

/** Écran 04 « Connexion » (Figma 382:47). */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    onSignup: () -> Unit,
    onGoogleProfileRequired: (registrationId: String) -> Unit,
    viewModel: LoginViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LoginEffect.GoToMap -> onSignedIn()
                LoginEffect.GoToSignup -> onSignup()
                is LoginEffect.GoToGoogleProfile -> onGoogleProfileRequired(effect.registrationId)
                LoginEffect.LaunchGoogle -> {
                    val result = requestGoogleIdToken(context)
                    viewModel.onIntent(LoginIntent.GoogleResult(result.idToken, result.error))
                }
            }
        }
    }
    LoginContent(state, viewModel::onIntent)
}

/** Bannière d'information (pas d'erreur) : demande de suppression enregistrée, avec la date. */
@Composable
private fun LoginNotice(message: String) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(dimensionResource(R.dimen.row_corner))
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .border(dimensionResource(R.dimen.row_border), colors.info, shape)
            .padding(dimensionResource(R.dimen.row_padding))
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.info)
        Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap) / 2)) {
            Text(
                stringResource(R.string.login_notice_deletion_title),
                color = colors.text,
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = textSize(R.dimen.text_row_title),
            )
            Text(message, color = colors.text, fontFamily = Inter, fontSize = textSize(R.dimen.text_small))
        }
    }
}

@Composable
private fun LoginContent(state: LoginUiState, onIntent: (LoginIntent) -> Unit) {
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
        Spacer(Modifier.height(88.dp))
        Text(
            buildAnnotatedString {
                append("EMPLOI ")
                withStyle(SpanStyle(color = colors.primary)) { append("GO") }
            },
            color = colors.text,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_subtitle), color = colors.textSecondary, fontFamily = Inter, fontSize = 16.sp)
        Spacer(Modifier.height(30.dp))

        if (state.notice != null) {
            LoginNotice(state.notice.text())
            Spacer(Modifier.height(dimensionResource(R.dimen.section_gap)))
        }
        AuthTextField(
            value = state.identifier,
            onValueChange = { onIntent(LoginIntent.IdentifierChanged(it)) },
            placeholder = stringResource(R.string.login_identifier),
            icon = Icons.Outlined.MailOutline,
            error = if (state.identifierMissing) required else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            onFocusLost = { onIntent(LoginIntent.IdentifierLeft) },
        )
        Spacer(Modifier.height(12.dp))
        AuthTextField(
            value = state.password,
            onValueChange = { onIntent(LoginIntent.PasswordChanged(it)) },
            placeholder = stringResource(R.string.auth_password),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = if (state.passwordMissing) required else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onIntent(LoginIntent.Submit) }),
            onFocusLost = { onIntent(LoginIntent.PasswordLeft) },
        )
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AuthCheckbox(
                checked = state.remember,
                onCheckedChange = { onIntent(LoginIntent.RememberChanged(it)) },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.login_remember), color = colors.textSecondary, fontFamily = Inter, fontSize = 13.sp)
            }
            // Écran 05 « Mot de passe oublié » : hors de cette US, le lien n'ouvre encore rien.
            Text(
                stringResource(R.string.login_forgot),
                color = colors.textSecondary,
                fontFamily = Inter,
                fontSize = 13.sp,
                textDecoration = TextDecoration.Underline,
            )
        }
        Spacer(Modifier.height(28.dp))

        if (state.error != null) {
            AuthErrorMessage(
                state.error.text(),
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(16.dp))
        }
        PrimaryButton(
            text = stringResource(R.string.login_submit),
            onClick = { onIntent(LoginIntent.Submit) },
            enabled = state.canSubmit,
            loading = state.loading,
        )
        Text(
            stringResource(R.string.auth_or),
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            textAlign = TextAlign.Center,
            color = colors.textSecondary,
            fontFamily = Inter,
            fontSize = 13.sp,
        )
        SecondaryButton(
            text = stringResource(R.string.auth_google),
            onClick = { onIntent(LoginIntent.GoogleClicked) },
            enabled = !state.loading,
            loading = state.googleLoading,
            borderWidth = 1.dp,
            borderColor = colors.textSecondary.copy(alpha = 0.55f),
            leading = { GoogleMark() },
        )
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier.clickable { onIntent(LoginIntent.SignupClicked) }.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.login_no_account), color = colors.textSecondary, fontFamily = Inter, fontSize = 14.sp)
                Text(
                    stringResource(R.string.login_signup),
                    color = colors.link,
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
