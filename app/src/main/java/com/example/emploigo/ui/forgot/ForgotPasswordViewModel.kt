package com.example.emploigo.ui.forgot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.account.RequestPasswordResetLink
import com.example.emploigo.domain.account.ResetLinkResult
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.message
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** ViewModel de l'écran 05 « Mot de passe oublié ». */
class ForgotPasswordViewModel(
    private val requestLink: RequestPasswordResetLink = AppGraph.requestPasswordResetLink,
) : ViewModel() {
    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val state: StateFlow<ForgotPasswordUiState> = _state.asStateFlow()

    fun onIntent(intent: ForgotPasswordIntent) {
        when (intent) {
            // Une autre adresse : le message « lien envoyé » ne vaut plus pour elle.
            is ForgotPasswordIntent.EmailChanged -> _state.update { it.copy(email = intent.value, sent = false, error = null) }
            ForgotPasswordIntent.EmailLeft -> _state.update { it.copy(emailTouched = true) }
            ForgotPasswordIntent.Submit -> submit()
        }
    }

    private fun submit() {
        val current = _state.value
        if (!current.canSubmit) {
            _state.update { it.copy(emailTouched = true) }
            return
        }
        _state.update { it.copy(loading = true, error = null, sent = false) }
        viewModelScope.launch {
            val result = requestLink(current.email)
            _state.update {
                when (result) {
                    ResetLinkResult.Sent -> it.copy(loading = false, sent = true)
                    ResetLinkResult.InvalidEmail -> it.copy(loading = false, error = AuthMessage(R.string.signup_error_email))
                    is ResetLinkResult.Failed -> it.copy(loading = false, error = result.reason.message())
                }
            }
        }
    }
}
