package com.bhc.sandesi.domain.dedupe

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TransactionFingerprintTest {
    private fun tx(source: IngestionSource, ref: String?, at: Long = 0L, amount: Long = 100, who: String? = "Raj") =
        ParsedTransaction("id", source, TransactionDirection.DEBIT, amount, ref, who, at)

    @Test
    fun `sms and email with same reference match even on different days`() {
        assertEquals(
            TransactionFingerprint.of(tx(IngestionSource.SMS, "R123", at = 0)),
            TransactionFingerprint.of(tx(IngestionSource.GMAIL, "R123", at = 3 * 86_400_000L)),
        )
    }

    @Test
    fun `different amount or reference differs`() {
        val base = TransactionFingerprint.of(tx(IngestionSource.SMS, "R123"))
        assertNotEquals(base, TransactionFingerprint.of(tx(IngestionSource.SMS, "R123", amount = 200)))
        assertNotEquals(base, TransactionFingerprint.of(tx(IngestionSource.SMS, "R999")))
    }

    @Test
    fun `without reference same day and payee match, other day does not`() {
        val a = TransactionFingerprint.of(tx(IngestionSource.SMS, null, at = 1000, who = "RAJ"))
        assertEquals(a, TransactionFingerprint.of(tx(IngestionSource.GMAIL, null, at = 5000, who = "raj")))
        assertNotEquals(a, TransactionFingerprint.of(tx(IngestionSource.SMS, null, at = 2 * 86_400_000L, who = "RAJ")))
    }
}
