package com.bhc.sandesi.util

import java.text.NumberFormat
import java.util.Locale

private val rupeeFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

/** Formats paise as rupees with Indian digit grouping, e.g. 2000000 -> "₹20,000.00". */
fun formatRupees(paise: Long): String = rupeeFormat.format(paise / 100.0)
