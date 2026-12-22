package com.bhc.sandesi.domain.parser

import java.math.BigDecimal
import java.math.RoundingMode

/** Converts amount text like "20,000.50" into whole paise (2000050). Used by the parser and the "add payment" form. */
object AmountParser {
    /** Returns `null` when the text is not a positive number. */
    fun toPaise(text: String): Long? {
        val number = text.replace(",", "").toBigDecimalOrNull() ?: return null
        val paise = number.movePointRight(2).setScale(0, RoundingMode.HALF_UP)
        return if (paise > BigDecimal.ZERO) paise.toLong() else null
    }
}
