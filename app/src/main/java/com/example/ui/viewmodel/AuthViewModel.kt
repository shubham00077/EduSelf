package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isSplashVisible: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val darkModePreference: StateFlow<String> = authRepository.darkModePreferenceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun initializeSession(context: Context) {
        viewModelScope.launch {
            authRepository.trySilentGoogleSignIn(context)
            delay(850L)
            _uiState.update { it.copy(isSplashVisible = false) }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
            val result = authRepository.signInWithGoogle(activityContext)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isSubmitting = false) },
                    onFailure = { err ->
                        state.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Google Sign-In failed."
                        )
                    }
                )
            }
        }
    }

    fun updateProfile(
        userId: String,
        fullName: String,
        mobile: String,
        college: String,
        courseDegree: String,
        avatarUri: String?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, infoMessage = null) }
            val result = authRepository.updateProfile(
                userId = userId,
                fullName = fullName,
                mobileNumber = mobile,
                college = college,
                courseDegree = courseDegree,
                avatarUri = avatarUri
            )
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(isSubmitting = false, infoMessage = "Profile synced to Cloud.") },
                    onFailure = { err ->
                        state.copy(isSubmitting = false, errorMessage = err.message ?: "Update failed.")
                    }
                )
            }
        }
    }

    fun setDarkMode(mode: String) {
        viewModelScope.launch {
            authRepository.setDarkModePreference(mode)
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { AuthUiState(isSplashVisible = false) }
        }
    }

    class Factory(private val repo: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repo) as T
    }
}
