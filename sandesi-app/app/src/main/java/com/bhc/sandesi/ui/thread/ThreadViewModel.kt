package com.bhc.sandesi.ui.thread

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.model.SmsEntry
import com.bhc.sandesi.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State for one conversation. The thread id and address arrive through [SavedStateHandle],
 * which Navigation fills with the route arguments.
 */
@HiltViewModel
class ThreadViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: SmsRepository,
) : ViewModel() {

    private val threadId: Long = checkNotNull(savedState[ARG_THREAD_ID])
    val address: String = savedState[ARG_ADDRESS] ?: ""

    val messages: StateFlow<List<SmsEntry>> = repository.observeThread(threadId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        // Opening a conversation marks it read.
        viewModelScope.launch { repository.markThreadRead(threadId) }
    }

    fun send(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            // runCatching turns an exception (e.g. permission denied) into a value we can show.
            runCatching { repository.send(address, text.trim()) }
                .onFailure { _error.value = "Could not send. Is Sandesi your default SMS app?" }
        }
    }

    fun dismissError() {
        _error.value = null
    }

    companion object {
        const val ARG_THREAD_ID = "threadId"
        const val ARG_ADDRESS = "address"
    }
}
