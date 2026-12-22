package com.bhc.sandesi.domain.banking

import com.bhc.sandesi.domain.model.SpendCategory

/**
 * Guesses a spend category from the merchant/counterparty and message text using keyword lists.
 * Rules are simple data so they are easy to extend, and everything stays on the device.
 */
object SpendCategorizer {
    private val keywords: List<Pair<SpendCategory, List<String>>> = listOf(
        SpendCategory.FOOD to listOf("zomato", "swiggy", "restaurant", "cafe", "dominos", "pizza", "mcdonald", "kfc", "starbucks", "bakery", "hotel", "biryani"),
        SpendCategory.GROCERIES to listOf("bigbasket", "blinkit", "zepto", "dmart", "grofers", "instamart", "reliance fresh", "supermarket", "grocery", "more retail"),
        SpendCategory.TRAVEL to listOf("uber", "ola", "rapido", "irctc", "redbus", "makemytrip", "goibibo", "indigo", "airline", "metro", "fastag", "cleartrip"),
        SpendCategory.FUEL to listOf("petrol", "fuel", "hpcl", "bpcl", "iocl", "indian oil", "shell"),
        SpendCategory.SHOPPING to listOf("amazon", "flipkart", "myntra", "ajio", "nykaa", "meesho", "croma", "decathlon", "lifestyle", "shoppers"),
        SpendCategory.BILLS to listOf("electricity", "bescom", "airtel", "jio", "vodafone", "broadband", "recharge", "insurance", "lic", "gas", "water", "rent", "emi", "bill"),
        SpendCategory.ENTERTAINMENT to listOf("netflix", "hotstar", "spotify", "bookmyshow", "prime video", "youtube", "pvr", "inox", "gaming"),
        SpendCategory.HEALTH to listOf("pharmacy", "apollo", "medplus", "1mg", "pharmeasy", "hospital", "clinic", "diagnostic", "lab"),
    )

    /** Returns the first matching category, [SpendCategory.TRANSFER] for person-to-person UPI, else OTHER. */
    fun categorize(counterparty: String?, body: String): SpendCategory {
        val haystack = "${counterparty.orEmpty()} $body".lowercase()
        keywords.forEach { (category, words) ->
            if (words.any { haystack.contains(it) }) return category
        }
        return if (counterparty != null && looksLikePerson(counterparty)) SpendCategory.TRANSFER else SpendCategory.OTHER
    }

    // A UPI payee that is a plain name (letters and spaces, no digits or "@") is most likely a person.
    private fun looksLikePerson(name: String) = name.all { it.isLetter() || it == ' ' || it == '.' } && name.trim().length in 3..30
}
