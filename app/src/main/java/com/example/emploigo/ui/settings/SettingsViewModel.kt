package com.example.emploigo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.emploigo.AppGraph
import com.example.emploigo.data.account.ProfileSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val profiles: ProfileSource = AppGraph.profile) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private var loading: Job? = null

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Opened -> if (loading?.isActive != true) {
                loading = viewModelScope.launch {
                    // Échec : on garde le dernier profil connu (ou rien) ; la feuille reste utilisable.
                    profiles.profile().onSuccess { profile -> _state.update { it.copy(profile = profile) } }
                }
            }
        }
    }
}
