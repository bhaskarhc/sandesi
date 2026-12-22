package com.bhc.sandesi.ui.settings

import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.data.remote.gmail.GmailAuthResult
import com.bhc.sandesi.data.remote.gmail.GmailAuthorizer
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.worker.GmailSyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State and actions for Settings: connect/disconnect Gmail and trigger a sync. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val state: SyncStateStore,
    private val authorizer: GmailAuthorizer,
    private val scheduler: GmailSyncScheduler,
) : ViewModel() {

    val gmailConnected: StateFlow<Boolean> = state.gmailConnected
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Set when Google needs the user to approve access; the screen launches it, then clears it. */
    private val _consent = MutableStateFlow<PendingIntent?>(null)
    val consent: StateFlow<PendingIntent?> = _consent.asStateFlow()

    fun connectGmail() {
        viewModelScope.launch {
            when (val result = authorizer.authorize()) {
                is GmailAuthResult.Token -> markConnected()
                is GmailAuthResult.NeedsConsent -> _consent.value = result.pendingIntent
                is GmailAuthResult.Failed -> _message.value = "Could not connect Gmail: ${result.reason}"
            }
        }
    }

    /** Called with the result of the consent screen. */
    fun onConsentResult(data: Intent?) {
        _consent.value = null
        viewModelScope.launch {
            if (authorizer.tokenFromConsentResult(data) != null) markConnected() else _message.value = "Gmail access was not granted."
        }
    }

    fun disconnectGmail() {
        viewModelScope.launch {
            scheduler.cancelAll()
            state.setGmailConnected(false)
            state.setGmailHistoryId(null) // next connect starts with a fresh 7-day search
        }
    }

    fun syncNow() = scheduler.syncNow()

    fun messageShown() {
        _message.value = null
    }

    private suspend fun markConnected() {
        state.setGmailConnected(true)
        scheduler.enablePeriodic()
        scheduler.syncNow()
    }
}
