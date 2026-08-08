package com.garudkavach.shared.guards.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.GuardManagementApi
import com.garudkavach.core.network.model.AssignRequest
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.util.safeApiCall
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

data class GuardDraft(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val licenseNo: String = "",
    val licenseExpiry: String = "",
    val status: GuardStatus = GuardStatus.ACTIVE,
    val hourlyRate: String = "0",
)

data class GuardPhoto(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)

data class GuardFormErrors(
    val name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val licenseExpiry: String? = null,
    val hourlyRate: String? = null,
    val photo: String? = null,
) {
    val isValid: Boolean
        get() = listOf(name, phone, email, licenseExpiry, hourlyRate, photo).all { it == null }

    val firstMessage: String?
        get() = listOf(name, phone, email, licenseExpiry, hourlyRate, photo).firstOrNull { it != null }
}

private val emailRegex = Regex("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$")
private const val MAX_PHOTO_BYTES = 5 * 1024 * 1024

fun validateGuardDraft(
    draft: GuardDraft,
    photo: GuardPhoto? = null,
    today: LocalDate = LocalDate.now(),
): GuardFormErrors {
    val trimmedName = draft.name.trim()
    val expiry = draft.licenseExpiry.trim()
    val parsedExpiry = expiry.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val rate = draft.hourlyRate.trim().toDoubleOrNull()

    return GuardFormErrors(
        name = when {
            trimmedName.isEmpty() -> "Guard name is required."
            trimmedName.toByteArray().size > 200 -> "Guard name must not exceed 200 characters."
            else -> null
        },
        phone = draft.phone.takeIf { it.isNotBlank() && it.none(Char::isDigit) }
            ?.let { "Phone number must contain digits." },
        email = draft.email.takeIf { it.isNotBlank() && !emailRegex.matches(it.trim()) }
            ?.let { "Enter a valid email address." },
        licenseExpiry = when {
            expiry.isEmpty() -> null
            parsedExpiry == null -> "Use a valid date in YYYY-MM-DD format."
            !parsedExpiry.isAfter(today) -> "License expiry must be a future date."
            else -> null
        },
        hourlyRate = when {
            rate == null -> "Enter a valid hourly rate."
            rate < 0 -> "Hourly rate cannot be negative."
            else -> null
        },
        photo = when {
            photo == null -> null
            !photo.mimeType.startsWith("image/") -> "Select an image file."
            photo.bytes.size > MAX_PHOTO_BYTES -> "Photo must be 5 MB or smaller."
            photo.bytes.isEmpty() -> "The selected photo is empty."
            else -> null
        },
    )
}

interface GuardRepository {
    suspend fun getGuards(): AppResult<List<Guard>>
    suspend fun createGuard(draft: GuardDraft, photo: GuardPhoto?): AppResult<Guard>
    suspend fun updateGuard(id: Int, draft: GuardDraft, photo: GuardPhoto?): AppResult<Guard>
    suspend fun deleteGuard(id: Int): AppResult<Unit>
    suspend fun assignGuard(id: Int, queryId: Int): AppResult<Unit>
}

@Singleton
class DefaultGuardRepository @Inject constructor(
    private val api: GuardManagementApi,
    private val dispatchers: DispatcherProvider,
) : GuardRepository {
    override suspend fun getGuards(): AppResult<List<Guard>> =
        safeApiCall(dispatchers) { api.listGuards() }

    override suspend fun createGuard(draft: GuardDraft, photo: GuardPhoto?): AppResult<Guard> =
        safeApiCall(dispatchers) { api.createGuard(draft.toParts(), photo.toPartOrNull()) }

    override suspend fun updateGuard(
        id: Int,
        draft: GuardDraft,
        photo: GuardPhoto?,
    ): AppResult<Guard> = safeApiCall(dispatchers) {
        api.updateGuard(id, draft.toParts(), photo.toPartOrNull())
    }

    override suspend fun deleteGuard(id: Int): AppResult<Unit> =
        safeApiCall(dispatchers) { api.deleteGuard(id) }

    override suspend fun assignGuard(id: Int, queryId: Int): AppResult<Unit> =
        safeApiCall(dispatchers) { api.assignGuard(id, AssignRequest(queryId)) }
}

internal fun GuardDraft.toParts(): Map<String, RequestBody> = buildMap {
    fun add(name: String, value: String) {
        put(name, value.toRequestBody("text/plain".toMediaType()))
    }
    add("name", name.trim())
    add("phone", phone.trim())
    add("email", email.trim())
    add("address", address.trim())
    add("license_no", licenseNo.trim())
    add("license_expiry", licenseExpiry.trim())
    add("status", status.apiValue)
    add("hourly_rate", hourlyRate.trim().toDouble().toString())
}

internal fun GuardPhoto?.toPartOrNull(): MultipartBody.Part? {
    if (this == null) return null
    val body = bytes.toRequestBody(mimeType.toMediaType())
    return MultipartBody.Part.createFormData("photo", fileName, body)
}
