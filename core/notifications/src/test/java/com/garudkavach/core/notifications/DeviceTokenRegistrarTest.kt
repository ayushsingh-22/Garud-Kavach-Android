package com.garudkavach.core.notifications

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.CommonApi
import com.garudkavach.core.network.model.AppNotification
import com.garudkavach.core.network.model.ChatRequest
import com.garudkavach.core.network.model.ChatResponse
import com.garudkavach.core.network.model.DeviceTokenRegistration
import com.garudkavach.core.network.model.MarkReadRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val immediateDispatchers = object : DispatcherProvider {
    override val io = Dispatchers.Unconfined
    override val default = Dispatchers.Unconfined
    override val main = Dispatchers.Unconfined
}

private class FakeCommonApi(private val onRegister: (DeviceTokenRegistration) -> Unit = {}) : CommonApi {
    override suspend fun getNotifications(): List<AppNotification> = emptyList()
    override suspend fun markRead(body: MarkReadRequest) = Unit
    override suspend fun chat(body: ChatRequest): ChatResponse = ChatResponse("", "")
    override suspend fun health() = Unit
    override suspend fun registerDevice(body: DeviceTokenRegistration) = onRegister(body)
}

class DeviceTokenRegistrarTest {

    @Test
    fun `registerToken sends fcm token and defaults platform to android`() = runBlocking {
        var captured: DeviceTokenRegistration? = null
        val registrar = DeviceTokenRegistrar(FakeCommonApi { captured = it }, immediateDispatchers)

        val result = registrar.registerToken("token-123")

        assertTrue(result is AppResult.Success)
        assertEquals("token-123", captured?.fcmToken)
        assertEquals("android", captured?.platform)
    }

    @Test
    fun `registerToken surfaces failure as AppResult Error`() = runBlocking {
        val failing = object : CommonApi by FakeCommonApi() {
            override suspend fun registerDevice(body: DeviceTokenRegistration) {
                throw java.io.IOException("offline")
            }
        }
        val registrar = DeviceTokenRegistrar(failing, immediateDispatchers)

        val result = registrar.registerToken("token-456")

        assertTrue(result is AppResult.Error)
    }
}
