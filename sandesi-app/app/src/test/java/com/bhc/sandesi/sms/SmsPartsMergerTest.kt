package com.bhc.sandesi.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsPartsMergerTest {
    @Test
    fun `fragments from one sender are joined in order`() {
        val merged = SmsPartsMerger.merge(
            listOf(SmsPart("VM-HDFCBK", "Sent Rs 500 ", 10), SmsPart("VM-HDFCBK", "to Raj", 11)),
        )
        assertEquals(listOf(SmsPart("VM-HDFCBK", "Sent Rs 500 to Raj", 10)), merged)
    }

    @Test
    fun `different senders stay separate`() {
        val merged = SmsPartsMerger.merge(listOf(SmsPart("A", "1", 1), SmsPart("B", "2", 2)))
        assertEquals(2, merged.size)
    }
}
