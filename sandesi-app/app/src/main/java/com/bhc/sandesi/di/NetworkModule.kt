package com.bhc.sandesi.di

import com.bhc.sandesi.data.remote.gmail.GmailApiService
import com.bhc.sandesi.data.remote.gmail.GmailAuthorizer
import com.bhc.sandesi.data.remote.gmail.RetrofitGmailRemote
import com.bhc.sandesi.domain.gmail.GmailRemote
import com.bhc.sandesi.domain.gmail.GmailSyncUseCase
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Wiring for the Gmail HTTP stack: OkHttp (adds the auth header) -> Retrofit (turns the interface
 * into calls) -> RetrofitGmailRemote (domain port). No logging interceptor on purpose: email
 * content must never reach the logs.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttp(authorizer: GmailAuthorizer): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                // Interceptors run on OkHttp's own background thread, so blocking here is acceptable.
                val token = runBlocking { authorizer.requireToken() }
                chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
            }
            .build()

    @Provides
    @Singleton
    fun provideGmailApi(client: OkHttpClient): GmailApiService =
        Retrofit.Builder()
            .baseUrl("https://gmail.googleapis.com/gmail/v1/")
            .client(client)
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(GmailApiService::class.java)

    @Provides
    fun provideGmailSync(
        remote: GmailRemote,
        state: SyncStateStore,
        processMessage: ProcessIncomingMessageUseCase,
    ) = GmailSyncUseCase(remote, state, processMessage)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GmailBindingModule {
    @Binds abstract fun gmailRemote(impl: RetrofitGmailRemote): GmailRemote
}
