package com.bhc.sandesi.domain.payment

import java.math.BigDecimal
import java.net.URLEncoder

/**
 * Builds a UPI payment deep link (`upi://pay?...`). Tapping it opens the user's UPI app
 * (GPay, PhonePe, ...) with payee, amount and note pre-filled, so "Pay via UPI" is one tap.
 */
object UpiLink {
    /** Returns `null` when the payment has no UPI id, in which case no pay button is offered. */
    fun build(payeeUpi: String?, payeeName: String, amountPaise: Long): String? {
        if (payeeUpi.isNullOrBlank()) return null
        val amount = BigDecimal(amountPaise).movePointLeft(2).setScale(2).toPlainString() // "20000.00"
        return "upi://pay?pa=${encode(payeeUpi)}&pn=${encode(payeeName)}&am=$amount&cu=INR&tn=${encode(payeeName)}"
    }

    // UPI apps expect %20 for spaces, while URLEncoder produces '+'.
    private fun encode(value: String) = URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")
}
