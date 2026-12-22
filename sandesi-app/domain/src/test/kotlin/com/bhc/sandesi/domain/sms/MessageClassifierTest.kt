package com.bhc.sandesi.domain.sms

import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import org.junit.Assert.assertEquals
import org.junit.Test

/** Synthetic messages only (no real user data). Each case documents a rule of the classifier. */
class MessageClassifierTest {
    private fun cat(sender: String, body: String) = MessageClassifier.classify(sender, body)

    @Test
    fun `verification codes are OTP even from a bank`() {
        assertEquals(SmsCategory.OTP, cat("VM-HDFCBK", "123456 is your OTP for transaction of Rs 500 at AMAZON. Do not share."))
        assertEquals(SmsCategory.OTP, cat("AX-SWIGGY", "Use code 4821 as your verification code"))
        assertEquals(SmsCategory.OTP, cat("+919800000000", "Your login code is 889900"))
    }

    @Test
    fun `money movement from banks and upi is a transaction`() {
        assertEquals(SmsCategory.TRANSACTION, cat("VM-HDFCBK", "Sent Rs.20000.00 From HDFC Bank A/C *1234 To RAJESH Ref 123456789012"))
        assertEquals(SmsCategory.TRANSACTION, cat("AX-SBIUPI", "Dear UPI user A/C X1234 debited by 1500.0 trf to ZOMATO Refno 555500001111"))
        assertEquals(SmsCategory.TRANSACTION, cat("VK-ICICIB", "Rs 5,000.00 credited to your A/C XX123 on 22-Dec"))
        assertEquals(SmsCategory.TRANSACTION, cat("AD-AXISBK", "INR 1,200 spent on Axis Bank Card XX9876 at AMAZON"))
    }

    @Test
    fun `balance statement and due notices count as transactions`() {
        assertEquals(SmsCategory.TRANSACTION, cat("VM-HDFCBK", "Avl bal in A/C XX1234 is Rs 45,300.20"))
        assertEquals(SmsCategory.TRANSACTION, cat("JD-ICICIB", "Your credit card statement is ready. Total due Rs 12,400 by 05-Jan"))
    }

    @Test
    fun `loan and offer ads are promotions even though they mention money`() {
        assertEquals(SmsCategory.PROMOTION, cat("VM-LOANSB", "Pre-approved loan of Rs 5,00,000! Apply now at bit.ly/x1 T&C apply"))
        assertEquals(SmsCategory.PROMOTION, cat("AX-MYNTRA", "Flat 50% off today only. Shop now https://myntr.in/abc"))
    }

    @Test
    fun `promotional dlt suffix beats transaction wording`() {
        assertEquals(SmsCategory.PROMOTION, cat("VM-HDFCBK-P", "Get cashback up to Rs 500 on your next payment. T&C apply"))
    }

    @Test
    fun `other business messages go to spam and promotions`() {
        assertEquals(SmsCategory.PROMOTION, cat("AX-DLVRYB", "Your order has been shipped and will arrive tomorrow"))
        assertEquals(SmsCategory.PROMOTION, cat("TM-AIRTEL", "Dear customer, enjoy unlimited data this weekend"))
    }

    @Test
    fun `messages from people are personal`() {
        assertEquals(SmsCategory.PERSONAL, cat("+919812345678", "Hey, are we still on for dinner tomorrow?"))
        assertEquals(SmsCategory.PERSONAL, cat("9812345678", "I will pay you Rs 500 tomorrow"))
    }

    @Test
    fun `a person's number pushing a link and an offer is spam`() {
        assertEquals(SmsCategory.PROMOTION, cat("+919800011122", "Congratulations! You win a free gift, click http://win.example.com now"))
    }

    @Test
    fun `sender type detection`() {
        assertEquals(true, MessageClassifier.isBusinessSender("VM-HDFCBK"))
        assertEquals(true, MessageClassifier.isBusinessSender("Zomato"))
        assertEquals(false, MessageClassifier.isBusinessSender("+919812345678"))
        assertEquals(false, MessageClassifier.isBusinessSender("98123 45678"))
        assertEquals(false, MessageClassifier.isBusinessSender(""))
    }

    private fun sms(id: Long, thread: Long, sender: String, body: String, at: Long, read: Boolean = false) =
        SmsEntry(id, thread, sender, body, at, SmsDirection.INCOMING, read)

    @Test
    fun `a bank thread appears in both transactions and otp with category specific previews`() {
        val inbox = InboxCategorizer.build(
            listOf(
                sms(1, 1, "VM-HDFCBK", "Rs 500 debited from A/C XX1234", at = 10),
                sms(2, 1, "VM-HDFCBK", "998877 is your OTP", at = 20),
                sms(3, 2, "+919812345678", "Dinner?", at = 15),
                sms(4, 3, "AX-MYNTRA", "Flat 50% off https://m.in/x", at = 5, read = true),
            ),
        )

        assertEquals("Rs 500 debited from A/C XX1234", inbox.of(SmsCategory.TRANSACTION).single().snippet)
        assertEquals("998877 is your OTP", inbox.of(SmsCategory.OTP).single().snippet)
        assertEquals(listOf("+919812345678"), inbox.of(SmsCategory.PERSONAL).map { it.address })
        assertEquals(listOf("AX-MYNTRA"), inbox.of(SmsCategory.PROMOTION).map { it.address })
        assertEquals(1, inbox.unreadIn(SmsCategory.TRANSACTION))
        assertEquals(0, inbox.unreadIn(SmsCategory.PROMOTION)) // that one was already read
    }

    @Test
    fun `only otp older than a day are expired`() {
        val now = 10 * 86_400_000L
        val expired = OtpCleanup.expiredIds(
            listOf(
                sms(1, 1, "VM-HDFCBK", "111111 is your OTP", at = now - 2 * 86_400_000L), // old OTP
                sms(2, 1, "VM-HDFCBK", "222222 is your OTP", at = now - 60_000L), // fresh OTP
                sms(3, 1, "VM-HDFCBK", "Rs 500 debited", at = now - 5 * 86_400_000L), // old but not an OTP
            ),
            now,
        )
        assertEquals(listOf(1L), expired)
    }
}
