package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class CustomerProfile(
    val id: Int,
    val name: String? = null,
    val email: String,
    val phone: String? = null,
    val company: String? = null,
    val address: String? = null,
)

@Serializable
data class CustomerProfileUpdate(
    val name: String,
    val phone: String,
    val company: String,
    val address: String,
)

@Serializable
data class ApiMessage(val message: String)

@Serializable
data class BookingSubmissionResponse(
    val message: String,
    val id: Int,
)
