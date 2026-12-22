package com.bhc.sandesi.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageNormalizerTest {
    @Test
    fun `currency spellings become Rs`() {
        assertEquals("Rs 500 and Rs 20,000.00", MessageNormalizer.normalize("Rs.500 and INR  20,000.00"))
        assertEquals("paid Rs 99", MessageNormalizer.normalize("paid ₹99"))
    }

    @Test
    fun `words containing rs are untouched and whitespace collapses`() {
        assertEquals("first user", MessageNormalizer.normalize("  first \n user "))
    }
}
