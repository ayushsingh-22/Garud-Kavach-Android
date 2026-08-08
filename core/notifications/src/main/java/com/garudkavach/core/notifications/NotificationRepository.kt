package com.garudkavach.core.notifications

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.CommonApi
import com.garudkavach.core.network.model.AppNotification
import com.garudkavach.core.network.model.MarkReadRequest
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface NotificationRepository {
    /** `GET /api/notifications` only ever returns unread items (see handlers/notifications.go). */
    suspend fun getUnread(): AppResult<List<AppNotification>>
    suspend fun markRead(ids: List<Int>): AppResult<Unit>
}

@Singleton
class DefaultNotificationRepository @Inject constructor(
    private val api: CommonApi,
    private val dispatchers: DispatcherProvider,
) : NotificationRepository {
    override suspend fun getUnread() = safeApiCall(dispatchers) { api.getNotifications() }
    override suspend fun markRead(ids: List<Int>) = safeApiCall(dispatchers) { api.markRead(MarkReadRequest(ids)) }
}
