package com.bhc.sandesi.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.DeletePaymentUseCase
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Feeds the payments list: pending items first (soonest due on top), then history. */
@HiltViewModel
class PaymentsViewModel @Inject constructor(
    repository: ScheduledPaymentRepository,
    private val completePayment: CompletePaymentUseCase,
    private val deletePayment: DeletePaymentUseCase,
    private val widgets: WidgetRefresher,
) : ViewModel() {

    val payments: StateFlow<List<ScheduledPayment>> = repository.observeAll()
        .map { list -> list.sortedWith(compareBy({ it.status != PaymentStatus.PENDING }, { it.dueAtMillis })) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun markPaid(id: Long) {
        viewModelScope.launch {
            completePayment(id)
            widgets.refresh()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            deletePayment(id)
            widgets.refresh()
        }
    }
}
