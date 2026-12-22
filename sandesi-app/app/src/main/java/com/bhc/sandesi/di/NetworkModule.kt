package com.bhc.sandesi.di

import com.bhc.sandesi.data.remote.calendar.CalendarApiService
import com.bhc.sandesi.data.remote.calendar.RetrofitCalendarRemote
import com.bhc.sandesi.data.remote.gmail.GmailApiService
import com.bhc.sandesi.data.remote.gmail.RetrofitGmailRemote
import com.bhc.sandesi.data.remote.google.GoogleAuthorizer
import com.bhc.sandesi.data.remote.google.GoogleService
import com.bhc.sandesi.domain.calendar.CalendarRemote
import com.bhc.sandesi.domain.gmail.GmailRemote
import com.bhc.sandesi.domain.gmail.GmailSyncUseCase
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Wiring for the Google HTTP stacks (Gmail, Calendar): OkHttp (adds the right OAuth token) ->
 * Retrofit (turns an interface into calls) -> remote class (domain port). The two stacks use
 * separate OkHttp clients because each needs a token for a different scope; `@Named` tells Hilt
 * which one to inject. No logging interceptor on purpose: email and calendar content must never
 * reach the logs.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private val json = Json { ignoreUnknownKeys = true }

    private fun clientFor(authorizer: GoogleAuthorizer, service: GoogleService) =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                // Interceptors run on OkHttp's own background thread, so blocking here is acceptable.
                val token = runBlocking { authorizer.requireToken(service) }
                chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
            }
            .build()

    private fun retrofitFor(baseUrl: String, client: OkHttpClient) =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    @Named("gmail")
    fun provideGmailHttp(authorizer: GoogleAuthorizer): OkHttpClient = clientFor(authorizer, GoogleService.GMAIL)

    @Provides
    @Singleton
    @Named("calendar")
    fun provideCalendarHttp(authorizer: GoogleAuthorizer): OkHttpClient = clientFor(authorizer, GoogleService.CALENDAR)

    @Provides
    @Singleton
    fun provideGmailApi(@Named("gmail") client: OkHttpClient): GmailApiService =
        retrofitFor("https://gmail.googleapis.com/gmail/v1/", client).create(GmailApiService::class.java)

    @Provides
    @Singleton
    fun provideCalendarApi(@Named("calendar") client: OkHttpClient): CalendarApiService =
        retrofitFor("https://www.googleapis.com/calendar/v3/", client).create(CalendarApiService::class.java)

    @Provides
    fun provideGmailSync(
        remote: GmailRemote,
        state: SyncStateStore,
        processMessage: ProcessIncomingMessageUseCase,
    ) = GmailSyncUseCase(remote, state, processMessage)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GoogleBindingModule {
    @Binds abstract fun gmailRemote(impl: RetrofitGmailRemote): GmailRemote

    @Binds abstract fun calendarRemote(impl: RetrofitCalendarRemote): CalendarRemote
}
