package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.AppNotification
import com.garudkavach.core.network.model.ChatRequest
import com.garudkavach.core.network.model.ChatResponse
import com.garudkavach.core.network.model.DeviceTokenRegistration
import com.garudkavach.core.network.model.MarkReadRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Available to any authenticated role. */
interface CommonApi {
    @GET("api/notifications")
    suspend fun getNotifications(): List<AppNotification>

    @POST("api/notifications/read")
    suspend fun markRead(@Body body: MarkReadRequest)

    @POST("api/chat")
    suspend fun chat(@Body body: ChatRequest): ChatResponse

    @GET("api/health")
    suspend fun health()

    /** Backend addition, Phase 3 (IMPLEMENTATION_PLAN.md §6.2). */
    @POST("api/devices/register")
    suspend fun registerDevice(@Body body: DeviceTokenRegistration)
}
