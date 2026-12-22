package com.bhc.sandesi.domain.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpiLinkTest {
    @Test
    fun `builds a link with encoded fields and two-decimal amount`() {
        assertEquals(
            "upi://pay?pa=landlord%40okhdfc&pn=House%20rent&am=20000.00&cu=INR&tn=House%20rent",
            UpiLink.build("landlord@okhdfc", "House rent", 20_000_00),
        )
    }

    @Test
    fun `no upi id means no link`() {
        assertNull(UpiLink.build(null, "Rent", 100))
        assertNull(UpiLink.build("  ", "Rent", 100))
    }

    @Test
    fun `paise are kept`() {
        assertEquals("1.05", Regex("am=([0-9.]+)").find(UpiLink.build("a@b", "x", 105)!!)!!.groupValues[1])
    }
}
