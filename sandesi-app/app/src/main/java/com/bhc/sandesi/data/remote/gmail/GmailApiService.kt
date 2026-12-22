package com.bhc.sandesi.data.remote.gmail

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit turns this interface into a working HTTP client: each annotated function is one
 * Gmail REST call. `suspend` makes them coroutine-friendly (no blocking the main thread).
 * Only read endpoints are declared, matching the read-only `gmail.readonly` scope.
 */
interface GmailApiService {
    @GET("users/me/profile")
    suspend fun profile(): ProfileDto

    @GET("users/me/messages")
    suspend fun listMessages(@Query("q") query: String, @Query("maxResults") maxResults: Int = 100): MessageListDto

    @GET("users/me/history")
    suspend fun history(
        @Query("startHistoryId") startHistoryId: String,
        @Query("pageToken") pageToken: String?,
        @Query("historyTypes") historyTypes: String = "messageAdded",
    ): HistoryDto

    /** `format=metadata` returns only headers (cheap); `format=full` includes the body. */
    @GET("users/me/messages/{id}")
    suspend fun message(
        @Path("id") id: String,
        @Query("format") format: String,
        @Query("metadataHeaders") metadataHeaders: List<String>? = null,
    ): MessageDto
}
