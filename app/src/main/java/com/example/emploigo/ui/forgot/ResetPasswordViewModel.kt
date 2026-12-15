package com.example.emploigo.ui.forgot

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.account.PasswordResetResult
import com.example.emploigo.domain.account.ResetPassword
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.message
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de l'écran « Nouveau mot de passe ». Le jeton arrive par le lien de l'e-mail
 * (`emploigo://reinitialiser-mot-de-passe?token=…`), via la navigation ([ARG_TOKEN]).
 */
// @JvmOverloads : la fabrique par défaut d'Android trouve ainsi le constructeur (SavedStateHandle).
class ResetPasswordViewModel @JvmOverloads constructor(
    savedState: SavedStateHandle,
    private val resetPassword: ResetPassword = AppGraph.resetPassword,
) : ViewModel() {
    private val token: String? = savedState.get<String>(ARG_TOKEN)

    // Un lien sans jeton ne mène nulle part : on le dit tout de suite, sans faire remplir le formulaire.
    private val _state = MutableStateFlow(
        ResetPasswordUiState(linkProblem = if (token.isNullOrBlank()) LinkProblem.INVALID else null),
    )
    val state: StateFlow<ResetPasswordUiState> = _state.asStateFlow()

    private val _effects = Channel<ResetPasswordEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: ResetPasswordIntent) {
        when (intent) {
            is ResetPasswordIntent.PasswordChanged -> _state.update { it.copy(password = intent.value, passwordError = null) }
            is ResetPasswordIntent.ConfirmationChanged -> _state.update { it.copy(confirmation = intent.value) }
            ResetPasswordIntent.ConfirmationLeft -> _state.update { it.copy(confirmationTouched = true) }
            ResetPasswordIntent.Submit -> submit()
            ResetPasswordIntent.NewLinkClicked -> send(ResetPasswordEffect.RequestNewLink)
        }
    }

    private fun submit() {
        val current = _state.value
        if (!current.canSubmit) {
            _state.update { it.copy(confirmationTouched = true) }
            return
        }
        _state.update { it.copy(loading = true, banner = null, passwordError = null) }
        viewModelScope.launch {
            when (val result = resetPassword(token, current.password, current.confirmation)) {
                PasswordResetResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    send(ResetPasswordEffect.Done)
                }
                PasswordResetResult.WeakPassword ->
                    _state.update { it.copy(loading = false, passwordError = AuthMessage(R.string.reset_error_weak)) }
                PasswordResetResult.ConfirmationMismatch ->
                    _state.update { it.copy(loading = false, confirmationTouched = true) }
                PasswordResetResult.InvalidLink -> linkProblem(LinkProblem.INVALID)
                PasswordResetResult.ExpiredLink -> linkProblem(LinkProblem.EXPIRED)
                PasswordResetResult.UsedLink -> linkProblem(LinkProblem.USED)
                is PasswordResetResult.Failed -> _state.update { it.copy(loading = false, banner = result.reason.message()) }
            }
        }
    }

    /** Le lien ne vaut plus : on oublie la saisie et on propose d'en demander un autre. */
    private fun linkProblem(problem: LinkProblem) {
        _state.update { ResetPasswordUiState(linkProblem = problem) }
    }

    private fun send(effect: ResetPasswordEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    companion object {
        const val ARG_TOKEN = "token"
    }
}
