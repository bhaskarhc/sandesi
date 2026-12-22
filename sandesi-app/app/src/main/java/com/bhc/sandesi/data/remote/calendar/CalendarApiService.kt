package com.bhc.sandesi.data.remote.calendar

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Calendar REST shapes (only the fields we use). */
@Serializable data class EventTimeDto(val dateTime: String, val timeZone: String)

@Serializable data class EventRemindersDto(val useDefault: Boolean = true)

@Serializable
data class EventDto(
    val summary: String,
    val description: String,
    val start: EventTimeDto,
    val end: EventTimeDto,
    val reminders: EventRemindersDto = EventRemindersDto(),
)

@Serializable data class EventIdDto(val id: String)

/** Google Calendar v3 calls on the user's primary calendar, limited to what the `calendar.events` scope allows. */
interface CalendarApiService {
    @POST("calendars/primary/events")
    suspend fun insert(@Body event: EventDto): EventIdDto

    @PATCH("calendars/primary/events/{id}")
    suspend fun patch(@Path("id") id: String, @Body event: EventDto): EventIdDto

    @DELETE("calendars/primary/events/{id}")
    suspend fun delete(@Path("id") id: String)
}
