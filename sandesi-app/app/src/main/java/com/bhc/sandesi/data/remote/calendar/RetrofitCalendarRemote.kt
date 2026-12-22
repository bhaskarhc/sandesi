package com.bhc.sandesi.data.remote.calendar

import com.bhc.sandesi.domain.calendar.CalendarEvent
import com.bhc.sandesi.domain.calendar.CalendarRemote
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import retrofit2.HttpException

/** [CalendarRemote] backed by the Google Calendar REST API. */
class RetrofitCalendarRemote @Inject constructor(
    private val api: CalendarApiService,
) : CalendarRemote {

    override suspend fun create(event: CalendarEvent): String = api.insert(event.toDto()).id

    override suspend fun update(eventId: String, event: CalendarEvent) {
        try {
            api.patch(eventId, event.toDto())
        } catch (e: HttpException) {
            // The user deleted the event in Google Calendar: nothing to update.
            if (e.code() != HTTP_NOT_FOUND && e.code() != HTTP_GONE) throw e
        }
    }

    override suspend fun delete(eventId: String) {
        try {
            api.delete(eventId)
        } catch (e: HttpException) {
            // Already deleted (404/410) is the outcome we wanted anyway.
            if (e.code() != HTTP_NOT_FOUND && e.code() != HTTP_GONE) throw e
        }
    }

    private fun CalendarEvent.toDto(): EventDto {
        val zone = ZoneId.systemDefault()
        fun time(millis: Long) = EventTimeDto(
            // RFC 3339 with offset, e.g. 2026-03-01T09:00:00+05:30, which Calendar requires.
            dateTime = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(millis).atZone(zone)),
            timeZone = zone.id,
        )
        return EventDto(summary = title, description = description, start = time(startMillis), end = time(endMillis))
    }

    private companion object {
        const val HTTP_NOT_FOUND = 404
        const val HTTP_GONE = 410
    }
}
