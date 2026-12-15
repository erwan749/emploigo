package com.example.emploigo.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.data.account.ProfileSource
import com.example.emploigo.ui.components.Avatar
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(private val profiles: ProfileSource = AppGraph.profile) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _effects = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: ProfileIntent) {
        when (intent) {
            ProfileIntent.Retry -> load()
            ProfileIntent.AvatarClicked -> _state.value.profile?.let { profile ->
                _state.update { it.copy(picking = Avatar.entries.firstOrNull { a -> a.id == profile.avatar } ?: Avatar.entries.first()) }
            }
            is ProfileIntent.AvatarPicked -> _state.update { it.copy(picking = intent.avatar) }
            ProfileIntent.RandomAvatar -> _state.update { state ->
                state.copy(picking = (Avatar.entries - setOfNotNull(state.picking)).random())
            }
            ProfileIntent.ConfirmAvatar -> confirm()
            ProfileIntent.PickerClosed -> if (!_state.value.saving) _state.update { it.copy(picking = null) }
        }
    }

    private fun load() {
        _state.update { it.copy(loading = true, failed = false) }
        viewModelScope.launch {
            profiles.profile()
                .onSuccess { profile -> _state.update { it.copy(profile = profile, loading = false) } }
                .onFailure { _state.update { it.copy(loading = false, failed = it.profile == null) } }
        }
    }

    private fun confirm() {
        val current = _state.value
        val avatar = current.picking ?: return
        if (current.saving) return
        // Même avatar : rien à envoyer.
        if (avatar.id == current.profile?.avatar) {
            _state.update { it.copy(picking = null) }
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            profiles.updateAvatar(avatar.id)
                .onSuccess { profile -> _state.update { it.copy(profile = profile, picking = null, saving = false) } }
                .onFailure {
                    _state.update { it.copy(saving = false) }
                    _effects.send(ProfileEffect.AvatarNotSaved)
                }
        }
    }
}
