package com.garudkavach.core.network.util

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppError
import com.garudkavach.core.common.result.AppResult
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

/**
 * Wraps a Retrofit suspend call. By the time an [HttpException] with code 401 reaches here,
 * [com.garudkavach.core.network.interceptor.AuthAuthenticator] has already attempted (and
 * failed) a silent refresh, so it's mapped to [AppError.SessionExpired] — callers should
 * react by routing back to the login/auth nav graph.
 */
suspend fun <T> safeApiCall(
    dispatchers: DispatcherProvider,
    block: suspend () -> T,
): AppResult<T> = withContext(dispatchers.io) {
    try {
        AppResult.Success(block())
    } catch (e: HttpException) {
        when (e.code()) {
            401 -> AppResult.Error(AppError.SessionExpired)
            403 -> AppResult.Error(AppError.Forbidden)
            else -> AppResult.Error(AppError.Http(e.code(), e.serverMessage() ?: e.message()))
        }
    } catch (e: IOException) {
        AppResult.Error(AppError.Network(e))
    } catch (e: Exception) {
        AppResult.Error(AppError.Unknown(e))
    }
}

private fun HttpException.serverMessage(): String? = runCatching {
    val body = response()?.errorBody()?.string()?.takeIf { it.isNotBlank() } ?: return@runCatching null
    Json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.contentOrNull
}.getOrNull()
