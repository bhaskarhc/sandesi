package com.bhc.sandesi.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.payment.PaymentsOverview
import com.bhc.sandesi.domain.payment.PaymentsOverviewBuilder
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.DeletePaymentUseCase
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Feeds the Payments tab: pending items grouped by urgency, a pending total, and paid history. */
@HiltViewModel
class PaymentsViewModel @Inject constructor(
    repository: ScheduledPaymentRepository,
    private val completePayment: CompletePaymentUseCase,
    private val deletePayment: DeletePaymentUseCase,
    private val widgets: WidgetRefresher,
) : ViewModel() {

    val overview: StateFlow<PaymentsOverview> = repository.observeAll()
        .map { PaymentsOverviewBuilder.build(it, System.currentTimeMillis(), ZoneId.systemDefault()) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            PaymentsOverviewBuilder.build(emptyList(), System.currentTimeMillis(), ZoneId.systemDefault()),
        )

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
