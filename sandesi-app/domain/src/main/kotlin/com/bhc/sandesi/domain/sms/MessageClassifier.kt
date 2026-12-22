package com.bhc.sandesi.domain.sms

/**
 * Decides which inbox tab a message belongs to, using only the sender and the text (no network, no AI,
 * fully on-device and unit-tested).
 *
 * Order matters, most specific first:
 *  1. OTP          - verification codes, even when a bank sent them.
 *  2. TRANSACTION  - money moved (debit/credit/spend), balance alerts, card and EMI notices.
 *  3. PROMOTION    - everything else from a business sender, plus spammy text from ordinary numbers.
 *  4. PERSONAL     - messages from people.
 *
 * India specifics: businesses send from alphanumeric IDs such as "VM-HDFCBK". TRAI adds a suffix for the
 * traffic type: -P promotional, -S service, -T transactional, -G government, so "-P" is a strong spam signal.
 */
object MessageClassifier {

    private val otp = Regex(
        "(?i)\\b(otp|one[- ]?time (password|pin)|verification code|security code|passcode|login code|auth(entication)? code|" +
            "(code|pin) is \\d{4,8}|\\d{4,8} is (your|the) )",
    )

    private val money = Regex("(?i)(rs\\.?|inr|₹)\\s*\\d")

    // A real money movement: a verb and an amount in the same message.
    private val movementVerb = Regex(
        "(?i)\\b(debited|credited|spent|withdrawn|received|paid|sent|transferred|deposited|payment (of|received|successful)|purchase|txn|transaction)\\b",
    )

    // Notices that matter to money even without a movement: balance, statements, dues, cards.
    private val accountNotice = Regex(
        "(?i)(avl\\.? ?bal|available bal|a/c|acct|account (no|ending)|credit card|debit card|statement|minimum due|total due|emi (of|due)|auto ?debit|nach|mandate)",
    )

    private val promoWords = Regex(
        "(?i)(offer|cashback|discount|sale\\b|coupon|voucher|win\\b|reward|pre-?approved|apply now|limited time|t&c|tnc|" +
            "click|visit|download the app|lowest price|% off|free\\b|congratulations|loan|insurance|invest|recharge now|upgrade)",
    )

    private val link = Regex("(?i)(https?://|www\\.|bit\\.ly|\\b[a-z0-9-]+\\.(in|com|co|io|me|ly)/)")

    private val businessSender = Regex("^[A-Za-z]{2}-[A-Za-z0-9]{3,9}(-[A-Za-z])?$|^[A-Za-z][A-Za-z0-9 .&-]{2,}$")
    private val dltSuffix = Regex("-([A-Za-z])$")

    fun classify(sender: String, body: String): SmsCategory {
        val address = sender.trim()
        val text = body.trim()

        if (otp.containsMatchIn(text)) return SmsCategory.OTP

        val business = isBusinessSender(address)
        val hasMoney = money.containsMatchIn(text)
        val promotional = dltSuffix.find(address)?.groupValues?.get(1)?.uppercase() == "P"

        val moneyMoved = hasMoney && movementVerb.containsMatchIn(text)
        val notice = accountNotice.containsMatchIn(text) && (hasMoney || business)
        // "Pre-approved loan of Rs 5 lakh, apply now" mentions money but is an advertisement, not a transaction.
        val advertising = promoWords.containsMatchIn(text) && !Regex("(?i)\\b(debited|credited|spent|withdrawn)\\b").containsMatchIn(text)

        if (!promotional && (moneyMoved || notice) && !advertising) return SmsCategory.TRANSACTION

        if (business) return SmsCategory.PROMOTION
        // Ordinary phone numbers: spam if it pushes a link or an offer, otherwise it is a person.
        if (promoWords.containsMatchIn(text) && link.containsMatchIn(text)) return SmsCategory.PROMOTION
        return SmsCategory.PERSONAL
    }

    /** Phone numbers are people; named or coded senders (letters) are businesses. */
    fun isBusinessSender(sender: String): Boolean {
        val address = sender.trim()
        if (address.isEmpty()) return false
        val digitsOnly = address.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }
        return !digitsOnly && businessSender.matches(address)
    }
}
