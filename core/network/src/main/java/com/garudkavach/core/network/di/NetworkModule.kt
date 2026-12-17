package com.garudkavach.core.network.di

import com.garudkavach.core.network.BuildConfig
import com.garudkavach.core.network.api.AdminApi
import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.api.CommonApi
import com.garudkavach.core.network.api.CustomerApi
import com.garudkavach.core.network.api.FinanceApi
import com.garudkavach.core.network.api.GuardApi
import com.garudkavach.core.network.api.GuardManagementApi
import com.garudkavach.core.network.api.HrApi
import com.garudkavach.core.network.api.QueryApi
import com.garudkavach.core.network.demo.DemoInterceptor
import com.garudkavach.core.network.interceptor.AuthAuthenticator
import com.garudkavach.core.network.interceptor.AuthInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/** Marks the plain OkHttpClient/Retrofit used only for [AuthApi] (no auth header, no 401-refresh). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthClient

/** Marks the OkHttpClient/Retrofit used for every other, authenticated API. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApiClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        // Falls back to a field's default (e.g. NotificationType.INFO) instead of throwing when
        // the server sends a value outside a closed Kotlin enum — see Notification.kt's kdoc.
        coerceInputValues = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    /** No [AuthInterceptor]/[AuthAuthenticator] — breaks the cycle documented on [AuthAuthenticator]. */
    @Provides
    @Singleton
    @AuthClient
    fun provideAuthOkHttpClient(logging: HttpLoggingInterceptor, demoInterceptor: DemoInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(demoInterceptor) // answers locally during a demo session, else pass-through
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    @ApiClient
    fun provideApiOkHttpClient(
        logging: HttpLoggingInterceptor,
        authInterceptor: AuthInterceptor,
        authAuthenticator: AuthAuthenticator,
        demoInterceptor: DemoInterceptor,
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(demoInterceptor) // answers locally during a demo session, else pass-through
            .addInterceptor(authInterceptor)
            .authenticator(authAuthenticator)
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    @AuthClient
    fun provideAuthRetrofit(@AuthClient client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    @ApiClient
    fun provideApiRetrofit(@ApiClient client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideAuthApi(@AuthClient retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideQueryApi(@ApiClient retrofit: Retrofit): QueryApi = retrofit.create(QueryApi::class.java)

    @Provides
    @Singleton
    fun provideGuardManagementApi(@ApiClient retrofit: Retrofit): GuardManagementApi =
        retrofit.create(GuardManagementApi::class.java)

    @Provides
    @Singleton
    fun provideHrApi(@ApiClient retrofit: Retrofit): HrApi = retrofit.create(HrApi::class.java)

    @Provides
    @Singleton
    fun provideFinanceApi(@ApiClient retrofit: Retrofit): FinanceApi = retrofit.create(FinanceApi::class.java)

    @Provides
    @Singleton
    fun provideAdminApi(@ApiClient retrofit: Retrofit): AdminApi = retrofit.create(AdminApi::class.java)

    @Provides
    @Singleton
    fun provideCustomerApi(@ApiClient retrofit: Retrofit): CustomerApi = retrofit.create(CustomerApi::class.java)

    @Provides
    @Singleton
    fun provideGuardApi(@ApiClient retrofit: Retrofit): GuardApi = retrofit.create(GuardApi::class.java)

    @Provides
    @Singleton
    fun provideCommonApi(@ApiClient retrofit: Retrofit): CommonApi = retrofit.create(CommonApi::class.java)
}
