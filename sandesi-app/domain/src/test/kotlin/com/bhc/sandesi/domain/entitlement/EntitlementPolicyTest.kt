package com.bhc.sandesi.domain.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementPolicyTest {
    @Test
    fun `free plan is capped at the pending payment limit`() {
        val free = EntitlementPolicy(Plan.FREE)
        assertTrue(free.canAddPayment(FREE_PENDING_PAYMENT_LIMIT - 1))
        assertFalse(free.canAddPayment(FREE_PENDING_PAYMENT_LIMIT))
    }

    @Test
    fun `pro plan is unlimited and unlocks every feature`() {
        val pro = EntitlementPolicy(Plan.PRO)
        assertTrue(pro.canAddPayment(10_000))
        assertTrue(ProFeature.entries.all(pro::allows))
    }

    @Test
    fun `free plan locks every pro feature`() {
        assertEquals(emptyList<ProFeature>(), ProFeature.entries.filter(EntitlementPolicy(Plan.FREE)::allows))
    }
}
