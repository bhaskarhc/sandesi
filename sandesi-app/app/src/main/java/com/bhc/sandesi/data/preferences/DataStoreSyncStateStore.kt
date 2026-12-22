package com.bhc.sandesi.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bhc.sandesi.domain.repository.SyncStateStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Property delegate: creates the DataStore file once per process and reuses it.
private val Context.syncDataStore by preferencesDataStore(name = "sync_state")

/** [SyncStateStore] backed by Jetpack DataStore (a safe, async replacement for SharedPreferences). */
@Singleton
class DataStoreSyncStateStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SyncStateStore {

    override val gmailHistoryId: Flow<String?> =
        context.syncDataStore.data.map { it[HISTORY_ID] }

    override suspend fun setGmailHistoryId(historyId: String?) {
        context.syncDataStore.edit { prefs ->
            if (historyId == null) prefs.remove(HISTORY_ID) else prefs[HISTORY_ID] = historyId
        }
    }

    override val gmailConnected: Flow<Boolean> =
        context.syncDataStore.data.map { it[GMAIL_CONNECTED] ?: false }

    override suspend fun setGmailConnected(connected: Boolean) {
        context.syncDataStore.edit { it[GMAIL_CONNECTED] = connected }
    }

    override val calendarConnected: Flow<Boolean> =
        context.syncDataStore.data.map { it[CALENDAR_CONNECTED] ?: false }

    override suspend fun setCalendarConnected(connected: Boolean) {
        context.syncDataStore.edit { it[CALENDAR_CONNECTED] = connected }
    }

    private companion object {
        val HISTORY_ID: Preferences.Key<String> = stringPreferencesKey("gmail_history_id")
        val GMAIL_CONNECTED: Preferences.Key<Boolean> = booleanPreferencesKey("gmail_connected")
        val CALENDAR_CONNECTED: Preferences.Key<Boolean> = booleanPreferencesKey("calendar_connected")
    }
}
