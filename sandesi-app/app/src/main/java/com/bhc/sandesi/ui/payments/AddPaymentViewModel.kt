package com.bhc.sandesi.ui.payments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhc.sandesi.domain.entitlement.EntitlementPolicy
import com.bhc.sandesi.domain.entitlement.EntitlementStore
import com.bhc.sandesi.domain.entitlement.FREE_PENDING_PAYMENT_LIMIT
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.parser.AmountParser
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.SchedulePaymentUseCase
import com.bhc.sandesi.domain.usecase.UpdatePaymentUseCase
import com.bhc.sandesi.widget.WidgetRefresher
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Validates the payment form and hands valid input to the add or edit use case, depending on whether an id was passed. */
@HiltViewModel
class AddPaymentViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val payments: ScheduledPaymentRepository,
    private val schedulePayment: SchedulePaymentUseCase,
    private val updatePayment: UpdatePaymentUseCase,
    private val entitlements: EntitlementStore,
    private val widgets: WidgetRefresher,
) : ViewModel() {

    sealed interface State {
        data object Editing : State
        data object Saved : State
        data class Invalid(val message: String) : State
    }

    /** Set when editing an existing payment (route "payments/{paymentId}/edit"); `null` when adding. */
    val editingId: Long? = savedState.get<Long>("paymentId")?.takeIf { it > 0 }

    private val _initial = MutableStateFlow<ScheduledPayment?>(null)
    /** The payment being edited, once loaded, so the form can be pre-filled. */
    val initial: StateFlow<ScheduledPayment?> = _initial.asStateFlow()

    private val _state = MutableStateFlow<State>(State.Editing)
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        editingId?.let { id -> viewModelScope.launch { _initial.value = payments.getById(id) } }
    }

    fun save(title: String, amountText: String, payeeUpi: String, monthly: Boolean, dueDate: LocalDate) {
        val amountPaise = AmountParser.toPaise(amountText)
        val error = when {
            title.isBlank() -> "Enter a title."
            amountPaise == null -> "Enter a valid amount."
            // Monthly payments are limited to days 1-28 so every month has that day.
            monthly && dueDate.dayOfMonth !in 1..28 -> "Monthly payments must fall on day 1-28."
            else -> null
        }
        if (error != null || amountPaise == null) {
            _state.value = State.Invalid(error ?: "Invalid input.")
            return
        }

        val recurrence = if (monthly) Recurrence.Monthly(dueDate.dayOfMonth) else Recurrence.Once
        // Reminders fire at 9:00 local time on the due date.
        val dueAtMillis = dueDate.atTime(LocalTime.of(9, 0)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        viewModelScope.launch {
            if (editingId == null) {
                // Free plan limit: checked here, where the pending count and the plan are both known.
                val pendingCount = payments.getPending().size
                if (!EntitlementPolicy(entitlements.plan.first()).canAddPayment(pendingCount)) {
                    _state.value = State.Invalid("The free plan allows $FREE_PENDING_PAYMENT_LIMIT pending payments. Upgrade to Pro in Settings for unlimited.")
                    return@launch
                }
                schedulePayment(title, amountPaise, recurrence, dueAtMillis, payeeUpi)
            } else {
                updatePayment(editingId, title, amountPaise, recurrence, dueAtMillis, payeeUpi)
            }
            widgets.refresh()
            _state.value = State.Saved
        }
    }
}
