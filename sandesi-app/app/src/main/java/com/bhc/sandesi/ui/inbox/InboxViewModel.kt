package com.bhc.sandesi.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.model.Conversation
import com.bhc.sandesi.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Provides the inbox list to [InboxScreen]. */
@HiltViewModel
class InboxViewModel @Inject constructor(repository: SmsRepository) : ViewModel() {

    // stateIn turns the cold repository Flow into a StateFlow the UI can read at any time.
    // WhileSubscribed(5s): keep the observer alive across rotation but stop it when the screen is gone.
    val conversations: StateFlow<List<Conversation>> = repository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
