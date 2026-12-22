package com.bhc.sandesi.domain.repository

import kotlinx.coroutines.flow.Flow

/** Small key-value state that survives app restarts (sync bookmarks, not user data). */
interface SyncStateStore {
    /** Gmail `historyId` bookmark: where the next incremental sync should start. */
    val gmailHistoryId: Flow<String?>

    suspend fun setGmailHistoryId(historyId: String?)

    /** Whether the user has granted Gmail access (drives the Settings screen and background sync). */
    val gmailConnected: Flow<Boolean>

    suspend fun setGmailConnected(connected: Boolean)

    /** Whether the user has granted Google Calendar access (payments are then mirrored as events). */
    val calendarConnected: Flow<Boolean>

    suspend fun setCalendarConnected(connected: Boolean)
}
