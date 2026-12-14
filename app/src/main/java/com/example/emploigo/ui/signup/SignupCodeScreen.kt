package com.example.emploigo.ui.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTitle
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.CodeInput
import com.example.emploigo.ui.components.FieldError
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.components.SecondaryButton
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

/** Écran 07 « Saisis ton code » (Figma 384:391). */
@Composable
fun SignupCodeScreen(state: SignupUiState, onIntent: (SignupIntent) -> Unit, onBack: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        BackButton(onBack, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
        // Illustration : enveloppe dans un disque de 200 dp, pastille ✓ en haut à droite.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(200.dp).background(colors.surface, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MailOutline, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(96.dp))
            }
            Box(
                Modifier
                    .offset(x = 80.dp, y = (-72).dp)
                    .size(48.dp)
                    .background(colors.primary, CircleShape)
                    .border(0.dp, colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(50.dp))
        AuthTitle(stringResource(R.string.code_title), subtitle = null)
        Spacer(Modifier.height(10.dp))
        Text(
            buildAnnotatedString {
                append(stringResource(R.string.code_sent_to))
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(state.email.trim()) }
                append(stringResource(R.string.code_valid_for))
            },
            color = colors.textSecondary,
            fontFamily = Inter,
            fontSize = 15.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(40.dp))
        CodeInput(
            code = state.code,
            onCodeChange = { onIntent(SignupIntent.CodeChanged(it)) },
            label = stringResource(R.string.code_field),
            isError = state.codeError != null,
            modifier = Modifier.fillMaxWidth(),
        )
        val feedback = state.codeError ?: state.codeInfo
        if (feedback != null) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                if (state.codeError != null) FieldError(feedback.text())
                else Text(feedback.text(), color = colors.textSecondary, fontFamily = Inter, fontSize = 13.sp)
            }
        }
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            AuthErrorMessage(state.error.text(), Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(32.dp))
        PrimaryButton(
            text = stringResource(R.string.code_submit),
            onClick = { onIntent(SignupIntent.SubmitCode) },
            enabled = state.canSubmitCode,
            loading = state.loading,
        )
        Spacer(Modifier.height(16.dp))
        SecondaryButton(
            text = if (state.resendSecondsLeft > 0) {
                stringResource(R.string.code_resend_wait, state.resendSecondsLeft)
            } else {
                stringResource(R.string.code_resend)
            },
            onClick = { onIntent(SignupIntent.ResendCode) },
            enabled = state.resendSecondsLeft == 0 && !state.loading,
        )
        Text(
            stringResource(R.string.code_change_email),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onIntent(SignupIntent.ChangeEmail) }
                .padding(vertical = 18.dp),
            textAlign = TextAlign.Center,
            color = colors.link,
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textDecoration = TextDecoration.Underline,
        )
    }
}
