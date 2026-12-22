package com.bhc.sandesi.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Database row for a scheduled payment. Entities are the *storage* shape; the domain's
 * `ScheduledPayment` is the *business* shape. Keeping them separate means a database change
 * never forces a change in business code. Enums are stored as text (their `name`) so the
 * column stays readable and survives reordering enum cases.
 */
@Entity(tableName = "scheduled_payments")
data class ScheduledPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val recurrenceType: String,
    /** Only used when [recurrenceType] is MONTHLY. */
    val recurrenceDay: Int?,
    val dueAtMillis: Long,
    val status: String,
    /** Added in DB version 2 (see Migrations). */
    val payeeUpi: String? = null,
    /** Added in DB version 3: Google Calendar event id. */
    val calendarEventId: String? = null,
)
