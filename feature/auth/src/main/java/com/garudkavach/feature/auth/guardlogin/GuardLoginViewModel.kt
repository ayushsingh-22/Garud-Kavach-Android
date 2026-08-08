package com.garudkavach.feature.auth.guardlogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.auth.repository.AuthRepository
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GuardLoginUiState(
    val licenseNumber: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Post JWT-migration (IMPLEMENTATION_PLAN.md §6.1), a valid license number returns a normal
 * token pair, so — just like [com.garudkavach.feature.auth.login.LoginViewModel] — success
 * doesn't navigate directly; it flips SessionManager to `LoggedIn(role = GUARD)` and
 * RootNavGraph swaps to the Guard nav host.
 */
@HiltViewModel
class GuardLoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GuardLoginUiState())
    val uiState: StateFlow<GuardLoginUiState> = _uiState.asStateFlow()

    fun onLicenseNumberChange(value: String) {
        _uiState.update { it.copy(licenseNumber = value, errorMessage = null) }
    }

    fun submit() {
        val license = _uiState.value.licenseNumber.trim()
        if (license.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your guard license number.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.guardLogin(license)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false) }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }
}
