package com.bhc.sandesi.domain.entitlement

/** The user's subscription level. */
enum class Plan { FREE, PRO }

/** Features that need Pro. Kept as an enum so adding one later forces every `when` to be reviewed. */
enum class ProFeature(val label: String) {
    UNLIMITED_PAYMENTS("More than $FREE_PENDING_PAYMENT_LIMIT scheduled payments"),
    GMAIL_SYNC("Gmail bill detection"),
    CALENDAR_SYNC("Google Calendar sync"),
}

const val FREE_PENDING_PAYMENT_LIMIT = 5

/**
 * Freemium rules in one place. SMS tracking, reminders and the widget stay free so the app is
 * useful immediately; Pro unlocks volume (unlimited payments) and the Google integrations.
 */
class EntitlementPolicy(private val plan: Plan) {
    fun allows(feature: ProFeature): Boolean = plan == Plan.PRO

    /** Whether one more pending payment may be added given how many are pending now. */
    fun canAddPayment(pendingCount: Int): Boolean = plan == Plan.PRO || pendingCount < FREE_PENDING_PAYMENT_LIMIT
}
