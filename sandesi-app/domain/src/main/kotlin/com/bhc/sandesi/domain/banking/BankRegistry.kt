package com.bhc.sandesi.domain.banking

/**
 * Finds the bank name from an SMS sender id (such as "VM-HDFCBK") or from the message text.
 * It is a plain list of "keyword -> name" pairs: to support a new bank, add one line.
 */
object BankRegistry {
    // `listOf(a to b)` builds a list of pairs; order matters because the first keyword found wins.
    private val banks = listOf(
        "hdfc" to "HDFC Bank",
        "sbi" to "SBI",
        "icici" to "ICICI Bank",
        "axis" to "Axis Bank",
        "kotak" to "Kotak Bank",
        "idfc" to "IDFC First Bank",
        "indusind" to "IndusInd Bank",
        "yesbnk" to "Yes Bank",
        "yes bank" to "Yes Bank",
        "federal" to "Federal Bank",
        "pnb" to "Punjab National Bank",
        "bob" to "Bank of Baroda",
        "canara" to "Canara Bank",
        "union bank" to "Union Bank",
        "boi" to "Bank of India",
        "rbl" to "RBL Bank",
        "paytm" to "Paytm Payments Bank",
        "airtel" to "Airtel Payments Bank",
        "amex" to "American Express",
        "sc bank" to "Standard Chartered",
        "scb" to "Standard Chartered",
        "citi" to "Citibank",
        "hsbc" to "HSBC",
    )

    /** Bank for [sender] first (most reliable), else for a bank name mentioned in [body]; `null` if unknown. */
    fun find(sender: String, body: String): String? =
        lookup(sender) ?: lookup(body)

    private fun lookup(text: String): String? {
        val lower = text.lowercase()
        return banks.firstOrNull { (keyword, _) -> lower.contains(keyword) }?.second
    }
}
