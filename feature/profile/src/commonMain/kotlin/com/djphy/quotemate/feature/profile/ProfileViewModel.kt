package com.djphy.quotemate.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.Gstin
import com.djphy.quotemate.core.domain.repository.BusinessProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(val profile: BusinessProfile? = null, val showErrors: Boolean = false) {
    val nameError get() = "Enter your business name".takeIf { profile?.name.isNullOrBlank() }
    val gstinError
        get() = "A GSTIN has 15 characters, like 29AABCU9603R1ZM".takeIf {
            !profile?.gstin.isNullOrBlank() && !Gstin.isValid(profile.gstin)
        }
}

class ProfileViewModel(private val repository: BusinessProfileRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch { mutableState.value = ProfileUiState(repository.observe().first()) }
    }

    fun update(change: BusinessProfile.() -> BusinessProfile) =
        mutableState.update { it.copy(profile = it.profile?.change()) }

    fun save(onSaved: () -> Unit) {
        val current = state.value
        val profile = current.profile ?: return
        if (current.nameError != null || current.gstinError != null) {
            mutableState.update { it.copy(showErrors = true) }
            return
        }
        viewModelScope.launch {
            repository.save(profile.copy(name = profile.name.trim()))
            onSaved()
        }
    }
}
