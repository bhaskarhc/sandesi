package com.bhc.sandesi.domain.sms

/** The four inbox tabs. Every message belongs to exactly one. */
enum class SmsCategory(val title: String) {
    PERSONAL("Personal"),
    PROMOTION("Spam & promotions"),
    TRANSACTION("Transactions"),
    OTP("OTP"),
}
