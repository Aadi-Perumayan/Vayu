package com.example.vayu.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val introSeen: StateFlow<Boolean?> = preferencesRepository.introSeen
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val hasSeenWelcome: StateFlow<Boolean?> = preferencesRepository.hasSeenWelcome
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun markIntroSeen() {
        viewModelScope.launch {
            preferencesRepository.setIntroSeen(true)
        }
    }

    fun markWelcomeSeen() {
        viewModelScope.launch {
            preferencesRepository.setHasSeenWelcome(true)
        }
    }
}
