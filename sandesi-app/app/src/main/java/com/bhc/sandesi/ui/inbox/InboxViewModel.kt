package com.bhc.sandesi.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.model.SmsEntry
import com.bhc.sandesi.domain.repository.SmsRepository
import com.bhc.sandesi.domain.sms.CategorizedInbox
import com.bhc.sandesi.domain.sms.InboxCategorizer
import com.bhc.sandesi.domain.sms.OtpCleanup
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Provides the four inbox tabs (Personal, Spam & promotions, Transactions, OTP) to [InboxScreen]. */
@HiltViewModel
class InboxViewModel @Inject constructor(private val repository: SmsRepository) : ViewModel() {

    // stateIn turns the cold repository Flow into a StateFlow the UI can read at any time.
    // WhileSubscribed(5s): keep the observer alive across rotation but stop it when the screen is gone.
    private val messages: StateFlow<List<SmsEntry>> = repository.observeAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // map runs the classifier only when messages change (not on every recomposition).
    // The inbox is derived from [messages], so collecting it keeps [messages] live too (needed by clearExpiredOtps).
    val inbox: StateFlow<CategorizedInbox> = messages
        .map { InboxCategorizer.build(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InboxCategorizer.build(emptyList()))

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    /** Deletes OTPs older than a day. Needs Sandesi to be the default SMS app, so we say so when nothing was removed. */
    fun clearExpiredOtps() {
        viewModelScope.launch {
            val ids = OtpCleanup.expiredIds(messages.value, System.currentTimeMillis())
            _notice.value = when {
                ids.isEmpty() -> "No expired OTPs to clear."
                repository.deleteMessages(ids) > 0 -> "Cleared ${ids.size} expired OTP${if (ids.size == 1) "" else "s"}."
                else -> "Could not delete: make Sandesi your default SMS app first."
            }
        }
    }

    fun noticeShown() {
        _notice.value = null
    }
}
