package com.garudkavach.feature.customer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.CustomerProfile
import com.garudkavach.core.network.model.CustomerProfileUpdate
import com.garudkavach.feature.customer.data.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val addOnPrices = mapOf(
    "cameraRequired" to 500,
    "vehicleRequired" to 2_500,
    "firstAid" to 150,
    "walkieTalkie" to 500,
    "bulletProof" to 2_000,
    "fireSafety" to 750,
)

data class BookingDraft(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val service: String = "",
    val guardCount: String = "1",
    val durationType: String = "hours",
    val durationValue: String = "",
    val cameraRequired: Boolean = false,
    val vehicleRequired: Boolean = false,
    val firstAid: Boolean = false,
    val walkieTalkie: Boolean = false,
    val bulletProof: Boolean = false,
    val fireSafety: Boolean = false,
    val message: String = "",
)

internal fun estimateBookingCost(draft: BookingDraft): Int {
    var subtotal = (draft.guardCount.toIntOrNull()?.coerceAtLeast(1) ?: 1) * 1_000
    if (draft.cameraRequired) subtotal += addOnPrices.getValue("cameraRequired")
    if (draft.vehicleRequired) subtotal += addOnPrices.getValue("vehicleRequired")
    if (draft.firstAid) subtotal += addOnPrices.getValue("firstAid")
    if (draft.walkieTalkie) subtotal += addOnPrices.getValue("walkieTalkie")
    if (draft.bulletProof) subtotal += addOnPrices.getValue("bulletProof")
    if (draft.fireSafety) subtotal += addOnPrices.getValue("fireSafety")
    return ((subtotal + 1_000) * 1.18).roundToInt()
}

internal fun validateBooking(draft: BookingDraft): String? {
    if (draft.name.trim().isEmpty()) return "Name is required."
    if (draft.name.toByteArray().size > 200) return "Name is too long."
    if (draft.email.isNotBlank() && !Regex("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$").matches(draft.email.trim())) {
        return "Enter a valid email."
    }
    if (draft.service.isBlank()) return "Select a service."
    if ((draft.guardCount.toIntOrNull() ?: 0) <= 0) return "Guard count must be at least 1."
    if ((draft.durationValue.toDoubleOrNull() ?: 0.0) <= 0.0) return "Enter a valid duration."
    return null
}

/** JsonObject preserves the backend's required camelCase keys despite the app's global snake_case strategy. */
internal fun bookingJson(draft: BookingDraft): JsonObject = buildJsonObject {
    put("name", draft.name.trim())
    put("email", draft.email.trim().lowercase())
    put("phone", draft.phone.trim())
    put("service", draft.service)
    put("message", draft.message.trim())
    put("numGuards", draft.guardCount)
    put("durationType", draft.durationType)
    put("durationValue", draft.durationValue)
    put("cameraRequired", draft.cameraRequired)
    put("vehicleRequired", draft.vehicleRequired)
    put("firstAid", draft.firstAid)
    put("walkieTalkie", draft.walkieTalkie)
    put("bulletProof", draft.bulletProof)
    put("fireSafety", draft.fireSafety)
    put("cost", estimateBookingCost(draft))
}

data class BookingWizardState(
    val step: Int = 1,
    val draft: BookingDraft = BookingDraft(),
    val loadingProfile: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
    val submittedId: Int? = null,
    /** Non-blocking — the wizard is still fully usable if the profile preload fails. */
    val profileLoadNotice: String? = null,
)

@HiltViewModel
class BookingWizardViewModel @Inject constructor(private val repository: CustomerRepository) : ViewModel() {
    private val _state = MutableStateFlow(BookingWizardState())
    val state = _state.asStateFlow()

    init { loadProfile() }

    fun updateDraft(transform: (BookingDraft) -> BookingDraft) = _state.update {
        it.copy(draft = transform(it.draft), error = null)
    }
    fun next() {
        val draft = _state.value.draft
        val error = when (_state.value.step) {
            1 -> when {
                draft.name.isBlank() -> "Name is required."
                draft.service.isBlank() -> "Select a service."
                (draft.guardCount.toIntOrNull() ?: 0) <= 0 -> "Guard count must be at least 1."
                (draft.durationValue.toDoubleOrNull() ?: 0.0) <= 0 -> "Enter a valid duration."
                else -> null
            }
            else -> null
        }
        if (error != null) _state.update { it.copy(error = error) }
        else _state.update { it.copy(step = (it.step + 1).coerceAtMost(3), error = null) }
    }
    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(1), error = null) }
    fun reset() = _state.update { BookingWizardState(loadingProfile = false, draft = it.draft.copy(service = "", durationValue = "", message = "")) }

    fun submit() {
        val draft = _state.value.draft
        validateBooking(draft)?.let { message ->
            _state.update { it.copy(error = message) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }
            when (val result = repository.submitBooking(bookingJson(draft))) {
                is AppResult.Success -> _state.update { it.copy(submitting = false, submittedId = result.data.id) }
                is AppResult.Error -> _state.update { it.copy(submitting = false, error = result.error.toUserMessage()) }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun loadProfile() = viewModelScope.launch {
        when (val result = repository.getProfile()) {
            is AppResult.Success -> _state.update {
                it.copy(
                    loadingProfile = false,
                    draft = it.draft.copy(
                        name = result.data.name.orEmpty(),
                        email = result.data.email,
                        phone = result.data.phone.orEmpty(),
                    ),
                )
            }
            is AppResult.Error -> _state.update {
                it.copy(
                    loadingProfile = false,
                    profileLoadNotice = "Couldn't preload your profile — you can still fill this in manually.",
                )
            }
            AppResult.Loading -> Unit
        }
    }
}

data class MyBookingsState(
    val bookings: List<BookingQuery> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class MyBookingsViewModel @Inject constructor(private val repository: CustomerRepository) : ViewModel() {
    private val _state = MutableStateFlow(MyBookingsState())
    val state = _state.asStateFlow()
    init { load() }
    fun retry() = load()
    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.getBookings()) {
            is AppResult.Success -> _state.update { it.copy(bookings = result.data, loading = false) }
            is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
}

data class ProfileDraft(val name: String = "", val phone: String = "", val company: String = "", val address: String = "")
data class CustomerProfileState(
    val profile: CustomerProfile? = null,
    val draft: ProfileDraft = ProfileDraft(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class CustomerProfileViewModel @Inject constructor(private val repository: CustomerRepository) : ViewModel() {
    private val _state = MutableStateFlow(CustomerProfileState())
    val state = _state.asStateFlow()
    init { load() }
    fun retry() = load()
    fun updateDraft(transform: (ProfileDraft) -> ProfileDraft) = _state.update { it.copy(draft = transform(it.draft)) }
    fun dismissNotice() = _state.update { it.copy(notice = null) }

    fun saveProfile() {
        val draft = _state.value.draft
        if (draft.name.length > 200 || draft.company.length > 200 || draft.address.length > 500) {
            _state.update { it.copy(notice = "One or more profile fields are too long.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val body = CustomerProfileUpdate(draft.name.trim(), draft.phone.trim(), draft.company.trim(), draft.address.trim())
            when (val result = repository.updateProfile(body)) {
                is AppResult.Success -> _state.update { it.copy(saving = false, notice = result.data.message) }
                is AppResult.Error -> _state.update { it.copy(saving = false, notice = result.error.toUserMessage()) }
                AppResult.Loading -> Unit
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, confirmation: String) {
        when {
            oldPassword.isBlank() -> { _state.update { it.copy(notice = "Enter your current password.") }; return }
            newPassword.length < 8 -> { _state.update { it.copy(notice = "New password must be at least 8 characters.") }; return }
            newPassword != confirmation -> { _state.update { it.copy(notice = "New passwords do not match.") }; return }
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val body = buildJsonObject {
                put("oldPassword", oldPassword)
                put("newPassword", newPassword)
            }
            when (val result = repository.updatePassword(body)) {
                is AppResult.Success -> _state.update { it.copy(saving = false, notice = result.data.message) }
                is AppResult.Error -> _state.update { it.copy(saving = false, notice = result.error.toUserMessage()) }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.getProfile()) {
            is AppResult.Success -> _state.update {
                val profile = result.data
                it.copy(
                    profile = profile,
                    draft = ProfileDraft(profile.name.orEmpty(), profile.phone.orEmpty(), profile.company.orEmpty(), profile.address.orEmpty()),
                    loading = false,
                )
            }
            is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
}
