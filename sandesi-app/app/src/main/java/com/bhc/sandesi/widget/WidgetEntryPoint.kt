package com.bhc.sandesi.widget

import android.content.Context
import com.bhc.sandesi.domain.repository.ScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.reminder.PaymentNotifier
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Widgets are created by the system, not by Hilt, so they cannot use normal `@Inject`.
 * An EntryPoint is Hilt's doorway for such classes: we ask it for what we need on demand.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun payments(): ScheduledPaymentRepository
    fun completePayment(): CompletePaymentUseCase
    fun notifier(): PaymentNotifier

    companion object {
        fun from(context: Context): WidgetEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    }
}
