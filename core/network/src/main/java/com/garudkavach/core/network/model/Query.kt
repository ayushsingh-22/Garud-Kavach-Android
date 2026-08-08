@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Query statuses as they are represented by the Go API. */
@Serializable
enum class QueryStatus(val displayName: String) {
    @SerialName("Pending")
    PENDING("Pending"),

    @SerialName("In Progress")
    IN_PROGRESS("In Progress"),

    @SerialName("Resolved")
    RESOLVED("Resolved"),

    @SerialName("Rejected")
    REJECTED("Rejected"),
}

@Serializable
data class BookingAddons(
    val cameraRequired: Boolean = false,
    val vehicleRequired: Boolean = false,
    val firstAid: Boolean = false,
    val walkieTalkie: Boolean = false,
    val bulletProof: Boolean = false,
    val fireSafety: Boolean = false,
)

@Serializable
data class Geofence(
    val lat: Double,
    val lng: Double,
    val radiusMeters: Int,
)

@Serializable
data class AssignedGuard(
    @JsonNames("guardId")
    @SerialName("guardId") val guardId: Int,
    @JsonNames("guardName")
    @SerialName("guardName") val guardName: String,
    @JsonNames("shiftId")
    @SerialName("shiftId") val shiftId: Int? = null,
)

/**
 * Response model for manager/superadmin and customer query lists.
 *
 * The server intentionally mixes snake_case and camelCase JSON names. Explicit
 * [SerialName] annotations keep this contract stable even though the application's
 * global JSON strategy is snake_case.
 */
@Serializable
data class BookingQuery(
    val id: Int,
    val name: String,
    val email: String = "",
    val phone: String = "",
    @SerialName("service") val serviceType: String,
    val message: String = "",
    @SerialName("submitted_at") val submittedAt: String,
    @JsonNames("numGuards") @SerialName("numGuards") val guardCount: String = "1",
    @JsonNames("durationType") @SerialName("durationType") val durationType: String = "hours",
    @JsonNames("durationValue") @SerialName("durationValue") val durationValue: String = "0",
    @JsonNames("cameraRequired") @SerialName("cameraRequired") val cameraRequired: Boolean = false,
    @JsonNames("vehicleRequired") @SerialName("vehicleRequired") val vehicleRequired: Boolean = false,
    @JsonNames("firstAid") @SerialName("firstAid") val firstAid: Boolean = false,
    @JsonNames("walkieTalkie") @SerialName("walkieTalkie") val walkieTalkie: Boolean = false,
    @JsonNames("bulletProof") @SerialName("bulletProof") val bulletProof: Boolean = false,
    @JsonNames("fireSafety") @SerialName("fireSafety") val fireSafety: Boolean = false,
    val status: QueryStatus,
    val cost: Double = 0.0,
    @JsonNames("assignedGuards")
    @SerialName("assignedGuards") val assignedGuards: List<AssignedGuard> = emptyList(),
)

/** Body for `POST /api/add-query` (public) and the customer New Booking wizard. */
@Serializable
data class BookingRequest(
    val name: String,
    val email: String,
    val phone: String,
    @SerialName("service") val serviceType: String,
    val message: String? = null,
    @SerialName("numGuards") val guardCount: String,
    @SerialName("durationType") val durationType: String,
    @SerialName("durationValue") val durationValue: String,
    @SerialName("cameraRequired") val cameraRequired: Boolean = false,
    @SerialName("vehicleRequired") val vehicleRequired: Boolean = false,
    @SerialName("firstAid") val firstAid: Boolean = false,
    @SerialName("walkieTalkie") val walkieTalkie: Boolean = false,
    @SerialName("bulletProof") val bulletProof: Boolean = false,
    @SerialName("fireSafety") val fireSafety: Boolean = false,
    val cost: Double,
)

@Serializable
data class UpdateStatusRequest(
    @SerialName("id") val queryId: Int,
    val status: QueryStatus,
)

@Serializable
data class UpdateStatusResponse(
    val status: String,
    @JsonNames("guardsRemoved") @SerialName("guardsRemoved") val guardsRemoved: Boolean = false,
    @JsonNames("assignedGuards") @SerialName("assignedGuards") val assignedGuards: List<AssignedGuard> = emptyList(),
    @JsonNames("assignMessage") @SerialName("assignMessage") val assignMessage: String? = null,
    @JsonNames("autoAssignWarning") @SerialName("autoAssignWarning") val autoAssignWarning: String? = null,
)

@Serializable
data class AssignRequest(
    @SerialName("query_id") val queryId: Int,
)

@Serializable
data class AutoAssignResult(
    @JsonNames("assignedGuards")
    @SerialName("assignedGuards") val assignedGuards: List<AssignedGuard>,
    val message: String,
)
