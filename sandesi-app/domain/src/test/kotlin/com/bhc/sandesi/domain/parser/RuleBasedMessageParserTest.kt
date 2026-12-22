package com.bhc.sandesi.domain.parser

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Runs the bundled rules against a corpus of SYNTHETIC messages (never real user data). */
class RuleBasedMessageParserTest {

    private val parser = RuleBasedMessageParser(ParserRuleLoader.loadDefault())

    private fun sms(sender: String, body: String) =
        RawIncomingMessage("1", IngestionSource.SMS, sender, null, body, 1_000L)

    @Test
    fun `hdfc upi sent`() {
        val tx = parser.parse(
            sms("VM-HDFCBK", "Sent Rs.20000.00 From HDFC Bank A/C *1234 To RAJESH KUMAR On 01/12/24 Ref 434512345678 Not You? Call 18002586161"),
        )!!
        assertEquals(TransactionDirection.DEBIT, tx.direction)
        assertEquals(20_000_00L, tx.amountPaise)
        assertEquals("RAJESH KUMAR", tx.counterparty)
        assertEquals("434512345678", tx.reference)
    }

    @Test
    fun `sbi upi debit`() {
        val tx = parser.parse(
            sms("AX-SBIUPI", "Dear UPI user A/C X1234 debited by 20000.0 on date 01Dec24 trf to RAJESH Refno 434512345678. If not you call 1800"),
        )!!
        assertEquals(20_000_00L, tx.amountPaise)
        assertEquals("RAJESH", tx.counterparty)
        assertEquals("434512345678", tx.reference)
    }

    @Test
    fun `icici debit with comma amount`() {
        val tx = parser.parse(
            sms("VK-ICICIB", "ICICI Bank Acct XX123 debited for Rs 20,000.00 on 01-Dec-24; RAJESH credited. UPI:434512345678."),
        )!!
        assertEquals(20_000_00L, tx.amountPaise)
        assertEquals("434512345678", tx.reference)
    }

    @Test
    fun `generic credit`() {
        val tx = parser.parse(sms("AD-AXISBK", "INR 1,500.50 credited to your A/C XX9876. UTR 123456789012"))!!
        assertEquals(TransactionDirection.CREDIT, tx.direction)
        assertEquals(1_500_50L, tx.amountPaise)
        assertEquals("123456789012", tx.reference) // from the fallback referencePattern
    }

    @Test
    fun `gmail subject and body are both searched`() {
        val mail = RawIncomingMessage("m1", IngestionSource.GMAIL, "alerts@hdfcbank.net", "Rs 750 debited", "UPI Ref 111122223333", 5L)
        val tx = parser.parse(mail)!!
        assertEquals(750_00L, tx.amountPaise)
        assertEquals("111122223333", tx.reference)
        assertEquals(IngestionSource.GMAIL, tx.source)
    }

    @Test
    fun `otp and future debit messages are ignored`() {
        assertNull(parser.parse(sms("VM-HDFCBK", "123456 is your OTP for Rs 500 payment. Do not share.")))
        assertNull(parser.parse(sms("VM-HDFCBK", "Rs 20000 will be debited from your account on 01-Jan")))
    }

    @Test
    fun `non transaction message returns null`() {
        assertNull(parser.parse(sms("ZOMATO", "Get 50% off your next order! Use code FEAST")))
    }

    @Test
    fun `broken regex rule is skipped not fatal`() {
        val rules = ParserRuleLoader.fromJson(
            """{"version":1,"rules":[
              {"id":"bad","direction":"DEBIT","bodyPattern":"(unclosed"},
              {"id":"ok","direction":"DEBIT","bodyPattern":"paid Rs (?<amount>\\d+)"}]}""",
        )
        assertNotNull(RuleBasedMessageParser(rules).parse(sms("X", "You paid Rs 99")))
    }

    @Test
    fun `rules json with unknown fields still loads`() {
        val rules = ParserRuleLoader.fromJson("""{"version":2,"futureField":true,"rules":[]}""")
        assertEquals(2, rules.version)
    }
}
