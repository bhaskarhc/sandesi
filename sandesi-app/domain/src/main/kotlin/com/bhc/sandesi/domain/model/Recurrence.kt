package com.bhc.sandesi.domain.model

/**
 * How often a scheduled payment repeats.
 *
 * A `sealed interface` means "exactly these cases and no others", so a `when` over it is
 * checked by the compiler: add a new case later and every place that must handle it fails
 * to compile until updated. That is what makes future upgrades safe.
 */
sealed interface Recurrence {
    /** One-off payment. */
    data object Once : Recurrence

    /** Every month on [dayOfMonth] (1..28 keeps it valid for every month, including February). */
    data class Monthly(val dayOfMonth: Int) : Recurrence {
        init {
            require(dayOfMonth in 1..28) { "dayOfMonth must be 1..28, was $dayOfMonth" }
        }
    }
}
