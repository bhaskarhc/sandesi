package com.bhc.sandesi.domain.calendar

/** A calendar entry, independent of any provider (Google today, others possible). */
data class CalendarEvent(
    val title: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long,
)

/**
 * What the calendar sync needs from a calendar provider. The Google Calendar REST implementation
 * lives in the app module; tests use a fake. All three calls throw on network failure.
 */
interface CalendarRemote {
    /** Creates the event and returns its provider id. */
    suspend fun create(event: CalendarEvent): String

    suspend fun update(eventId: String, event: CalendarEvent)

    /** Deletes the event. Deleting one that is already gone must NOT throw. */
    suspend fun delete(eventId: String)
}
