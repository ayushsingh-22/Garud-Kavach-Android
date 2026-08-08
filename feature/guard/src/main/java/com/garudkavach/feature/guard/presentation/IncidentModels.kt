package com.garudkavach.feature.guard.presentation

import com.garudkavach.core.network.model.IncidentSeverity

data class IncidentDraft(
    val title: String = "",
    val description: String = "",
    val severity: IncidentSeverity = IncidentSeverity.MEDIUM,
)

data class IncidentPhoto(val jpegBytes: ByteArray) {
    override fun equals(other: Any?) = this === other
    override fun hashCode() = System.identityHashCode(this)
}

data class IncidentFormErrors(val title: String? = null) {
    val isValid: Boolean get() = title == null
}

internal fun validateIncidentDraft(draft: IncidentDraft): IncidentFormErrors = IncidentFormErrors(
    title = when {
        draft.title.trim().isEmpty() -> "A short title is required."
        draft.title.trim().length > 150 -> "Title must be 150 characters or fewer."
        else -> null
    },
)

internal fun IncidentSeverity.apiValue(): String = when (this) {
    IncidentSeverity.LOW -> "low"
    IncidentSeverity.MEDIUM -> "medium"
    IncidentSeverity.HIGH -> "high"
    IncidentSeverity.SOS -> "sos"
}
