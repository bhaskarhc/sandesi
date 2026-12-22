package com.bhc.sandesi.ui.compose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Sends a brand-new message (recipient typed by the user or supplied by another app). */
@HiltViewModel
class ComposeMessageViewModel @Inject constructor(
    private val repository: SmsRepository,
) : ViewModel() {

    sealed interface State {
        data object Editing : State
        data object Sent : State
        data class Failed(val reason: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Editing)
    val state: StateFlow<State> = _state.asStateFlow()

    fun send(recipient: String, body: String) {
        if (recipient.isBlank() || body.isBlank()) {
            _state.value = State.Failed("Enter a recipient and a message.")
            return
        }
        viewModelScope.launch {
            _state.value = runCatching { repository.send(recipient.trim(), body.trim()) }
                .fold(onSuccess = { State.Sent }, onFailure = { State.Failed("Could not send. Is Sandesi your default SMS app?") })
        }
    }
}
