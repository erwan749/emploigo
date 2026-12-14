package com.example.emploigo.ui.security.deletion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.R
import com.example.emploigo.domain.account.DeletionResult
import com.example.emploigo.domain.account.RequestAccountDeletion
import com.example.emploigo.ui.auth.AuthMessage
import com.example.emploigo.ui.auth.message
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeleteAccountViewModel(
    private val requestDeletion: RequestAccountDeletion = AppGraph.requestAccountDeletion,
) : ViewModel() {
    private val _state = MutableStateFlow(DeleteAccountUiState())
    val state: StateFlow<DeleteAccountUiState> = _state.asStateFlow()

    private val _effects = Channel<DeleteAccountEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: DeleteAccountIntent) {
        when (intent) {
            is DeleteAccountIntent.PasswordChanged ->
                _state.update { it.copy(password = intent.value, passwordError = null) }
            is DeleteAccountIntent.AcknowledgedChanged -> _state.update { it.copy(acknowledged = intent.value) }
            DeleteAccountIntent.Submit -> submit()
            DeleteAccountIntent.Cancel -> if (!_state.value.loading) _state.value = DeleteAccountUiState()
        }
    }

    private fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        _state.update { it.copy(loading = true, passwordError = null, banner = null) }
        viewModelScope.launch {
            val result = requestDeletion(current.password, current.acknowledged)
            when (result) {
                is DeletionResult.Scheduled -> {
                    _state.value = DeleteAccountUiState()
                    _effects.send(DeleteAccountEffect.Scheduled(result.erasureDate))
                }
                DeletionResult.WrongPassword -> _state.update {
                    it.copy(loading = false, passwordError = AuthMessage(R.string.delete_error_password))
                }
                // Le bouton est inactif dans ces deux cas : on ne devrait pas les voir.
                DeletionResult.MissingPassword, DeletionResult.NotAcknowledged -> _state.update { it.copy(loading = false) }
                is DeletionResult.Failed -> _state.update { it.copy(loading = false, banner = result.reason.message()) }
            }
        }
    }
}
