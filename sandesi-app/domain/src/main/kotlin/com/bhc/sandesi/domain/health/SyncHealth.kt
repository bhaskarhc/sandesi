package com.bhc.sandesi.domain.health

/** Things that can stop reminders or sync from working reliably, each with plain-language wording for the UI. */
enum class HealthIssue(val title: String, val detail: String) {
    BATTERY_OPTIMIZED(
        "Battery optimisation is on",
        "Android may pause Sandesi in the background, which can delay Gmail sync and reminders.",
    ),
    EXACT_ALARMS_DENIED(
        "Exact alarms are not allowed",
        "Payment reminders may arrive a few minutes late.",
    ),
    NOTIFICATIONS_DISABLED(
        "Notifications are turned off",
        "You will not see due-date reminders or \"marked as paid\" messages.",
    ),
    NOT_DEFAULT_SMS(
        "Sandesi is not your default SMS app",
        "Incoming bank messages are not delivered to Sandesi, so payments are not detected automatically.",
    ),
}

/** A snapshot of the phone's settings that matter to Sandesi. Collected by the Android layer. */
data class SyncHealthInput(
    val ignoringBatteryOptimizations: Boolean,
    val exactAlarmsAllowed: Boolean,
    val notificationsEnabled: Boolean,
    val isDefaultSmsApp: Boolean,
    /** `Build.MANUFACTURER`, e.g. "Xiaomi". */
    val manufacturer: String,
)

data class SyncHealthReport(
    val issues: List<HealthIssue>,
    /** Extra steps for phone brands that kill background apps aggressively; `null` when not needed. */
    val oemGuidance: String?,
) {
    val isHealthy: Boolean get() = issues.isEmpty()
}

/**
 * Turns a [SyncHealthInput] into the list of problems to show. Pure function so the rules are
 * unit-tested; the Android layer only gathers the inputs and shows the result.
 */
object SyncHealthEvaluator {
    fun evaluate(input: SyncHealthInput): SyncHealthReport {
        val issues = buildList {
            if (!input.ignoringBatteryOptimizations) add(HealthIssue.BATTERY_OPTIMIZED)
            if (!input.exactAlarmsAllowed) add(HealthIssue.EXACT_ALARMS_DENIED)
            if (!input.notificationsEnabled) add(HealthIssue.NOTIFICATIONS_DISABLED)
            if (!input.isDefaultSmsApp) add(HealthIssue.NOT_DEFAULT_SMS)
        }
        // OEM steps only matter while battery optimisation is still active.
        val guidance = if (HealthIssue.BATTERY_OPTIMIZED in issues) OemGuidance.forManufacturer(input.manufacturer) else null
        return SyncHealthReport(issues, guidance)
    }
}

/** Brand-specific instructions: these phones add their own background-kill rules on top of stock Android. */
object OemGuidance {
    fun forManufacturer(manufacturer: String): String? =
        when (manufacturer.trim().lowercase()) {
            "xiaomi", "redmi", "poco" ->
                "Xiaomi/Redmi/POCO: open Settings > Apps > Sandesi, enable Autostart, and set Battery saver to No restrictions."
            "samsung" ->
                "Samsung: open Settings > Battery > Background usage limits and remove Sandesi from Sleeping apps and Deep sleeping apps."
            "vivo", "iqoo" ->
                "Vivo/iQOO: open Settings > Battery > Background power consumption and allow Sandesi; also enable Autostart in the i Manager app."
            "oppo", "realme", "oneplus" ->
                "Oppo/Realme/OnePlus: open Settings > Battery > App battery management > Sandesi and allow background activity and auto-launch."
            "huawei", "honor" ->
                "Huawei/Honor: open Settings > Battery > App launch > Sandesi and switch to Manage manually with all three toggles on."
            else -> null
        }
}
