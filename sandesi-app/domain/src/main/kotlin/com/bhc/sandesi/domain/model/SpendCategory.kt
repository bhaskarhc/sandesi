package com.bhc.sandesi.domain.model

/** Where money was spent; drives the Insights tab. `title` is what the user sees. */
enum class SpendCategory(val title: String) {
    FOOD("Food & dining"),
    GROCERIES("Groceries"),
    SHOPPING("Shopping"),
    TRAVEL("Travel & transport"),
    FUEL("Fuel"),
    BILLS("Bills & utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health"),
    TRANSFER("Transfers"),
    OTHER("Other"),
}
