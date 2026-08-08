package com.garudkavach.feature.auth.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.auth.repository.AuthRepository
import com.garudkavach.core.common.result.AppError
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Mirrors the wizard in `Garud-Kavach/src/Screens/SignUpScreen.jsx`. */
enum class SignupStep { ACCOUNT_TYPE, SECURITY_CODE, ROLE_PICKER, DETAILS, DONE }

enum class AccountType { CUSTOMER, ADMIN }

data class SignupUiState(
    val step: SignupStep = SignupStep.ACCOUNT_TYPE,
    val accountType: AccountType? = null,
    val securityCode: String = "",
    val adminRole: String? = null, // "manager" | "hr" | "finance"
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class SignupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState: StateFlow<SignupUiState> = _uiState.asStateFlow()

    fun selectAccountType(type: AccountType) {
        _uiState.update {
            it.copy(
                accountType = type,
                errorMessage = null,
                step = if (type == AccountType.CUSTOMER) SignupStep.DETAILS else SignupStep.SECURITY_CODE,
            )
        }
    }

    fun onSecurityCodeChange(value: String) {
        _uiState.update { it.copy(securityCode = value, errorMessage = null) }
    }

    fun submitSecurityCode() {
        val code = _uiState.value.securityCode
        if (code.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter the admin security code.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.verifyAdminSecurityCode(code)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoading = false, step = SignupStep.ROLE_PICKER)
                }
                is AppResult.Error -> _uiState.update {
                    val message = when (result.error) {
                        // The server validates the security code as part of this same signup
                        // call, so a 4xx here means "wrong code" — anything else (network/5xx)
                        // gets its real message instead of a misleading "invalid code".
                        is AppError.Http, AppError.Forbidden -> "Invalid security code."
                        else -> result.error.toUserMessage()
                    }
                    it.copy(isLoading = false, errorMessage = message)
                }
                AppResult.Loading -> Unit
            }
        }
    }

    fun selectAdminRole(role: String) {
        _uiState.update { it.copy(adminRole = role, step = SignupStep.DETAILS, errorMessage = null) }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, errorMessage = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }

    fun submitDetails() {
        val state = _uiState.value
        if (state.name.isBlank() || state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Fill in all fields.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = when (state.accountType) {
                AccountType.CUSTOMER -> authRepository.signupCustomer(state.name, state.email, state.password)
                AccountType.ADMIN -> authRepository.signupAdmin(
                    name = state.name,
                    email = state.email,
                    password = state.password,
                    securityCode = state.securityCode,
                    adminRole = requireNotNull(state.adminRole),
                )
                null -> return@launch
            }
            when (result) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, step = SignupStep.DONE) }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }

    fun goBack() {
        _uiState.update {
            val previous = when (it.step) {
                SignupStep.SECURITY_CODE -> SignupStep.ACCOUNT_TYPE
                SignupStep.ROLE_PICKER -> SignupStep.SECURITY_CODE
                SignupStep.DETAILS -> if (it.accountType == AccountType.ADMIN) SignupStep.ROLE_PICKER else SignupStep.ACCOUNT_TYPE
                else -> it.step
            }
            it.copy(step = previous, errorMessage = null)
        }
    }
}
