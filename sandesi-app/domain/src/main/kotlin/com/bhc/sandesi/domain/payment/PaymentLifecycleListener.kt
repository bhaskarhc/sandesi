package com.bhc.sandesi.domain.payment

import com.bhc.sandesi.domain.model.ScheduledPayment

/**
 * "Something happened to a payment" notifications. Use cases call these hooks, and extras such as
 * the Google Calendar sync listen without the use cases knowing about them. New integrations
 * (e.g. a backup trigger) can plug in here later without editing the core logic.
 *
 * Methods have empty default bodies, so a listener only overrides what it cares about.
 */
interface PaymentLifecycleListener {
    suspend fun onCreated(payment: ScheduledPayment) {}
    suspend fun onUpdated(payment: ScheduledPayment) {}
    suspend fun onCompleted(payment: ScheduledPayment) {}
    suspend fun onDeleted(payment: ScheduledPayment) {}

    /** Listener that does nothing; the default so existing code and tests need no changes. */
    object None : PaymentLifecycleListener
}
