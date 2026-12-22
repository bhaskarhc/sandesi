package com.bhc.sandesi.ui.settings

import android.app.PendingIntent
import android.app.Activity
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.billing.PlayBillingManager
import com.bhc.sandesi.data.remote.google.GoogleAuthResult
import com.bhc.sandesi.data.remote.google.GoogleAuthorizer
import com.bhc.sandesi.data.remote.google.GoogleService
import com.bhc.sandesi.domain.calendar.CalendarSync
import com.bhc.sandesi.domain.entitlement.EntitlementPolicy
import com.bhc.sandesi.domain.entitlement.EntitlementStore
import com.bhc.sandesi.domain.entitlement.Plan
import com.bhc.sandesi.domain.entitlement.ProFeature
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.worker.GmailSyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State and actions for Settings: connect/disconnect Gmail and Google Calendar, trigger a Gmail sync. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val state: SyncStateStore,
    private val authorizer: GoogleAuthorizer,
    private val scheduler: GmailSyncScheduler,
    private val calendarSync: CalendarSync,
    private val entitlements: EntitlementStore,
    private val billing: PlayBillingManager,
) : ViewModel() {

    val plan: StateFlow<Plan> = entitlements.plan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Plan.FREE)

    fun upgrade(activity: Activity) = billing.launchUpgrade(activity) { _message.value = it }

    val gmailConnected: StateFlow<Boolean> = state.gmailConnected
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val calendarConnected: StateFlow<Boolean> = state.calendarConnected
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    // Which service the consent screen currently on display belongs to.
    private var consentFor: GoogleService? = null

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Set when Google needs the user to approve access; the screen launches it, then clears it. */
    private val _consent = MutableStateFlow<PendingIntent?>(null)
    val consent: StateFlow<PendingIntent?> = _consent.asStateFlow()

    fun connect(service: GoogleService) {
        viewModelScope.launch {
            val feature = if (service == GoogleService.GMAIL) ProFeature.GMAIL_SYNC else ProFeature.CALENDAR_SYNC
            if (!EntitlementPolicy(entitlements.plan.first()).allows(feature)) {
                _message.value = "${feature.label} is part of Sandesi Pro. Upgrade above to unlock it."
                return@launch
            }
            when (val result = authorizer.authorize(service)) {
                is GoogleAuthResult.Token -> markConnected(service)
                is GoogleAuthResult.NeedsConsent -> {
                    consentFor = service
                    _consent.value = result.pendingIntent
                }
                is GoogleAuthResult.Failed -> _message.value = "Could not connect ${service.label}: ${result.reason}"
            }
        }
    }

    /** Called with the result of the consent screen. */
    fun onConsentResult(data: Intent?) {
        val service = consentFor
        consentFor = null
        _consent.value = null
        if (service == null) return
        viewModelScope.launch {
            if (authorizer.tokenFromConsentResult(data) != null) markConnected(service) else _message.value = "${service.label} access was not granted."
        }
    }

    fun disconnect(service: GoogleService) {
        viewModelScope.launch {
            when (service) {
                GoogleService.GMAIL -> {
                    scheduler.cancelAll()
                    state.setGmailConnected(false)
                    state.setGmailHistoryId(null) // next connect starts with a fresh 7-day search
                }
                // Events already created stay in the calendar; we simply stop syncing.
                GoogleService.CALENDAR -> state.setCalendarConnected(false)
            }
        }
    }

    fun syncGmailNow() = scheduler.syncNow()

    fun messageShown() {
        _message.value = null
    }

    private suspend fun markConnected(service: GoogleService) {
        when (service) {
            GoogleService.GMAIL -> {
                state.setGmailConnected(true)
                scheduler.enablePeriodic()
                scheduler.syncNow()
            }
            GoogleService.CALENDAR -> {
                state.setCalendarConnected(true)
                calendarSync.backfill() // put already-scheduled payments into the calendar
            }
        }
    }
}
