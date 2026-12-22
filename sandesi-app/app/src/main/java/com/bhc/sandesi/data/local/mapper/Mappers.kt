package com.bhc.sandesi.data.local.mapper

import com.bhc.sandesi.data.local.entity.ScheduledPaymentEntity
import com.bhc.sandesi.data.local.entity.TransactionEntity
import com.bhc.sandesi.domain.model.AccountType
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.SpendCategory
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.PaymentStatus
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.model.TransactionDirection

/*
 * Converters between storage shapes (entities) and business shapes (domain models).
 * Extension functions (`fun A.toB()`) read naturally at call sites: `entity.toDomain()`.
 * Kept as pure functions so they are covered by fast JVM unit tests.
 */

private const val RECURRENCE_ONCE = "ONCE"
private const val RECURRENCE_MONTHLY = "MONTHLY"

fun ScheduledPayment.toEntity(): ScheduledPaymentEntity {
    // `when` on a sealed interface must cover every case, or the code will not compile.
    val (type, day) = when (val r = recurrence) {
        Recurrence.Once -> RECURRENCE_ONCE to null
        is Recurrence.Monthly -> RECURRENCE_MONTHLY to r.dayOfMonth
    }
    return ScheduledPaymentEntity(id, title, amountPaise, type, day, dueAtMillis, status.name, payeeUpi, calendarEventId)
}

fun ScheduledPaymentEntity.toDomain(): ScheduledPayment {
    val recurrence = when (recurrenceType) {
        RECURRENCE_MONTHLY -> Recurrence.Monthly(requireNotNull(recurrenceDay) { "MONTHLY row without day" })
        else -> Recurrence.Once
    }
    return ScheduledPayment(id, title, amountPaise, recurrence, dueAtMillis, PaymentStatus.valueOf(status), payeeUpi, calendarEventId)
}

fun ParsedTransaction.toEntity(fingerprint: String) = TransactionEntity(
    fingerprint = fingerprint,
    sourceId = sourceId,
    source = source.name,
    direction = direction.name,
    amountPaise = amountPaise,
    reference = reference,
    counterparty = counterparty,
    occurredAtMillis = occurredAtMillis,
    bankName = bankName,
    accountType = accountType?.name,
    accountLast4 = accountLast4,
    balancePaise = balancePaise,
    category = category?.name,
)

fun TransactionEntity.toDomain() = ParsedTransaction(
    sourceId = sourceId,
    source = IngestionSource.valueOf(source),
    direction = TransactionDirection.valueOf(direction),
    amountPaise = amountPaise,
    reference = reference,
    counterparty = counterparty,
    occurredAtMillis = occurredAtMillis,
    bankName = bankName,
    // `?.let` converts the stored text back to an enum only when present (old rows have null).
    accountType = accountType?.let { AccountType.valueOf(it) },
    accountLast4 = accountLast4,
    balancePaise = balancePaise,
    category = category?.let { SpendCategory.valueOf(it) },
)
