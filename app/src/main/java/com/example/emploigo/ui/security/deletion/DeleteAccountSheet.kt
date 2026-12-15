package com.example.emploigo.ui.security.deletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.ui.auth.text
import com.example.emploigo.ui.components.AuthCheckbox
import com.example.emploigo.ui.components.AuthErrorMessage
import com.example.emploigo.ui.components.AuthTextField
import com.example.emploigo.ui.components.SecondaryButton
import com.example.emploigo.ui.security.textSize
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

const val DELETE_SUBMIT_TAG = "delete_submit"

/**
 * Feuille 21 bis « Supprimer ton compte ? » (Figma 550:7676). Après une demande enregistrée,
 * la session est déjà fermée : AppNavHost passe à la connexion, qui affiche la date.
 * Pendant l'envoi, la feuille ne se ferme pas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountSheet(onDismiss: () -> Unit, viewModel: DeleteAccountViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val loading by rememberUpdatedState(state.loading)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !loading },
    )
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DeleteAccountEffect.Scheduled -> onDismiss()
            }
        }
    }
    val dismiss = {
        if (!loading) {
            viewModel.onIntent(DeleteAccountIntent.Cancel)
            onDismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        // La surface ML sombre est translucide : on la rend opaque sur le fond de l'app.
        containerColor = EmploiGoTheme.colors.surface.compositeOver(EmploiGoTheme.colors.bg),
        scrimColor = EmploiGoTheme.colors.scrim,
    ) {
        DeleteAccountContent(state, viewModel::onIntent, onCancel = dismiss)
    }
}

@Composable
fun DeleteAccountContent(state: DeleteAccountUiState, onIntent: (DeleteAccountIntent) -> Unit, onCancel: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = dimensionResource(R.dimen.sheet_padding))
            .padding(bottom = dimensionResource(R.dimen.sheet_bottom_gap)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.item_gap)),
    ) {
        Text(
            stringResource(R.string.delete_title),
            color = colors.text,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = textSize(R.dimen.text_sheet_title),
        )
        Text(
            stringResource(R.string.delete_message),
            color = colors.text,
            fontFamily = Inter,
            fontSize = textSize(R.dimen.text_body),
            lineHeight = textSize(R.dimen.text_body_line),
        )
        state.banner?.let {
            AuthErrorMessage(it.text(), Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
        }
        AuthTextField(
            value = state.password,
            onValueChange = { onIntent(DeleteAccountIntent.PasswordChanged(it)) },
            placeholder = stringResource(R.string.delete_password),
            icon = Icons.Outlined.Lock,
            isPassword = true,
            error = state.passwordError?.text(),
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onIntent(DeleteAccountIntent.Submit) }),
        )
        AuthCheckbox(
            checked = state.acknowledged,
            onCheckedChange = { if (!state.loading) onIntent(DeleteAccountIntent.AcknowledgedChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.delete_acknowledge), color = colors.text, fontFamily = Inter, fontSize = textSize(R.dimen.text_small))
        }
        Button(
            onClick = { onIntent(DeleteAccountIntent.Submit) },
            enabled = state.canSubmit,
            shape = RoundedCornerShape(dimensionResource(R.dimen.row_corner)),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.danger,
                contentColor = colors.onDanger,
                disabledContainerColor = colors.danger.copy(alpha = 0.4f),
                disabledContentColor = colors.onDanger.copy(alpha = 0.6f),
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = dimensionResource(R.dimen.button_height)).testTag(DELETE_SUBMIT_TAG),
        ) {
            if (state.loading) {
                CircularProgressIndicator(Modifier.size(dimensionResource(R.dimen.row_icon_size)), color = colors.onDanger)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap))) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Text(stringResource(R.string.delete_submit), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = textSize(R.dimen.text_body))
                }
            }
        }
        SecondaryButton(text = stringResource(R.string.delete_cancel), onClick = onCancel, enabled = !state.loading)
    }
}

@Preview
@Composable
private fun DeleteAccountDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) { DeleteAccountContent(DeleteAccountUiState(), {}, {}) }
}

@Preview
@Composable
private fun DeleteAccountLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) { DeleteAccountContent(DeleteAccountUiState(password = "x", acknowledged = true), {}, {}) }
}
