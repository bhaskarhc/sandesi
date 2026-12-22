package com.bhc.sandesi.domain.banking

import com.bhc.sandesi.domain.model.AccountType
import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.SpendCategory
import com.bhc.sandesi.domain.model.TransactionDirection
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class BankingTest {
    private val zone = ZoneOffset.UTC
    private fun millis(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()
    private val parser = RuleBasedMessageParser(ParserRuleLoader.loadDefault())

    private fun parse(sender: String, body: String) =
        parser.parse(RawIncomingMessage("1", IngestionSource.SMS, sender, null, body, millis(2026, 12, 5)))

    private fun tx(
        direction: TransactionDirection = TransactionDirection.DEBIT,
        paise: Long = 10_000,
        bank: String? = "HDFC Bank",
        last4: String? = "1234",
        type: AccountType = AccountType.ACCOUNT,
        balance: Long? = null,
        category: SpendCategory? = SpendCategory.FOOD,
        counterparty: String? = "Zomato",
        at: Long = millis(2026, 12, 5),
    ) = ParsedTransaction("s$at$paise$counterparty", IngestionSource.SMS, direction, paise, null, counterparty, at, bank, type, last4, balance, category)

    @Test
    fun parserEnrichesBankAccountBalanceAndCategory() {
        val t = parse("VM-ICICIB", "Rs 450.00 debited from your ICICI Bank A/c XX5678 towards ZOMATO. Avl Bal Rs 12,345.67")!!
        assertEquals("ICICI Bank", t.bankName)
        assertEquals("5678", t.accountLast4)
        assertEquals(1_234_567L, t.balancePaise)
        assertEquals(SpendCategory.FOOD, t.category)
        assertEquals("ZOMATO", t.counterparty) // merchant found after "towards"
    }

    @Test
    fun merchantIsNotMistakenForYourAccount() {
        val t = parse("VM-HDFCBK", "Rs 100.00 debited from your HDFC Bank A/c XX1234 to your wallet.")!!
        assertNull(t.counterparty)
    }

    @Test
    fun creditCardAndCreditDirectionHandled() {
        val card = parse("AX-AXISBK", "Rs 2,000 spent on Axis Bank Credit Card XX4321 at AMAZON")!!
        assertEquals(AccountType.CREDIT_CARD, card.accountType)
        assertEquals("4321", card.accountLast4)
        assertEquals(SpendCategory.SHOPPING, card.category)

        val credit = parse("VM-SBIINB", "Rs 5,000 credited to your SBI A/c XX9999")!!
        assertNull(credit.category) // categories are for spending only
    }

    @Test
    fun unknownBankStaysUnattributed() {
        val t = parse("+919812345678", "Rs 100 paid to Ravi")!!
        assertNull(t.bankName)
    }

    @Test
    fun accountsAreGroupedPerBankTypeAndDigits() {
        val txs = listOf(
            tx(balance = 500_000, at = millis(2026, 12, 1)),
            tx(balance = 400_000, at = millis(2026, 12, 3)),
            tx(direction = TransactionDirection.CREDIT, paise = 70_000, category = null, at = millis(2026, 12, 4)),
            tx(bank = "SBI", last4 = "9999"),
            tx(bank = "HDFC Bank", last4 = "7777", type = AccountType.CREDIT_CARD),
            tx(bank = null, last4 = null),
        )
        val accounts = AccountsBuilder.build(txs, millis(2026, 12, 10), zone)
        assertEquals(3, accounts.size) // the unattributed one is not an account
        val hdfc = accounts.single { it.last4 == "1234" }
        assertEquals(400_000L, hdfc.balancePaise) // newest balance wins
        assertEquals(20_000, hdfc.monthSpentPaise)
        assertEquals(70_000, hdfc.monthReceivedPaise)
        assertEquals("HDFC Bank ••1234", hdfc.displayName)
    }

    @Test
    fun accountTransactionsAreNewestFirst() {
        val a = tx(at = millis(2026, 12, 1))
        val b = tx(at = millis(2026, 12, 2))
        val key = AccountsBuilder.accountKey(a)!!
        assertEquals(listOf(b, a), AccountsBuilder.transactionsOf(key, listOf(a, b, tx(bank = "SBI"))))
    }

    @Test
    fun insightsSummariseOneMonth() {
        val txs = listOf(
            tx(paise = 30_000, category = SpendCategory.FOOD, counterparty = "Zomato"),
            tx(paise = 10_000, category = SpendCategory.FOOD, counterparty = "ZOMATO"),
            tx(paise = 60_000, category = SpendCategory.SHOPPING, counterparty = "Amazon"),
            tx(paise = 99_000, category = SpendCategory.FOOD, at = millis(2026, 11, 20)), // another month
            tx(direction = TransactionDirection.CREDIT, paise = 500_000, category = null, counterparty = "Salary"),
        )
        val r = SpendInsights.forMonth(txs, YearMonth.of(2026, 12), zone)
        assertEquals(100_000, r.spentPaise)
        assertEquals(500_000, r.receivedPaise)
        assertEquals(listOf(SpendCategory.SHOPPING, SpendCategory.FOOD), r.byCategory.map { it.category })
        assertEquals(0.6f, r.byCategory.first().share, 0.001f)
        assertEquals(40_000, r.topMerchants.single { it.name.equals("zomato", true) }.amountPaise) // merchant names merge case-insensitively
        assertEquals(2, r.topMerchants.single { it.name.equals("zomato", true) }.count)
    }

    @Test
    fun categorizerFallsBackToTransferForPeopleAndOtherForUnknown() {
        assertEquals(SpendCategory.TRANSFER, SpendCategorizer.categorize("Ravi Kumar", "sent Rs 500"))
        assertEquals(SpendCategory.OTHER, SpendCategorizer.categorize("XJ12 Traders 9", "paid Rs 80"))
    }
}
