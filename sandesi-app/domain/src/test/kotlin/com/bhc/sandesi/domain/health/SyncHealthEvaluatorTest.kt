package com.bhc.sandesi.domain.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncHealthEvaluatorTest {
    private val healthy = SyncHealthInput(
        ignoringBatteryOptimizations = true,
        exactAlarmsAllowed = true,
        notificationsEnabled = true,
        isDefaultSmsApp = true,
        manufacturer = "Google",
    )

    @Test
    fun `everything fine means healthy`() {
        val report = SyncHealthEvaluator.evaluate(healthy)
        assertTrue(report.isHealthy)
        assertNull(report.oemGuidance)
    }

    @Test
    fun `each broken setting yields its own issue`() {
        val report = SyncHealthEvaluator.evaluate(
            healthy.copy(exactAlarmsAllowed = false, notificationsEnabled = false, isDefaultSmsApp = false),
        )
        assertEquals(
            listOf(HealthIssue.EXACT_ALARMS_DENIED, HealthIssue.NOTIFICATIONS_DISABLED, HealthIssue.NOT_DEFAULT_SMS),
            report.issues,
        )
    }

    @Test
    fun `battery optimisation on a Xiaomi phone adds brand guidance`() {
        val report = SyncHealthEvaluator.evaluate(healthy.copy(ignoringBatteryOptimizations = false, manufacturer = "Xiaomi"))
        assertEquals(listOf(HealthIssue.BATTERY_OPTIMIZED), report.issues)
        assertNotNull(report.oemGuidance)
    }

    @Test
    fun `brand guidance is hidden once battery optimisation is off or for stock phones`() {
        assertNull(SyncHealthEvaluator.evaluate(healthy.copy(manufacturer = "Samsung")).oemGuidance)
        assertNull(SyncHealthEvaluator.evaluate(healthy.copy(ignoringBatteryOptimizations = false, manufacturer = "Google")).oemGuidance)
    }

    @Test
    fun `manufacturer matching ignores case and spaces`() {
        assertNotNull(OemGuidance.forManufacturer("  SAMSUNG "))
    }
}
