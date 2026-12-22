package com.bhc.sandesi.domain.gmail

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.model.Recurrence
import com.bhc.sandesi.domain.model.ScheduledPayment
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import com.bhc.sandesi.domain.repository.SyncStateStore
import com.bhc.sandesi.domain.usecase.CompletePaymentUseCase
import com.bhc.sandesi.domain.usecase.FakeReminderScheduler
import com.bhc.sandesi.domain.usecase.FakeScheduledPaymentRepository
import com.bhc.sandesi.domain.usecase.FakeTransactionRepository
import com.bhc.sandesi.domain.usecase.ProcessIncomingMessageUseCase
import com.bhc.sandesi.domain.usecase.ProcessResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSyncState(initial: String? = null) : SyncStateStore {
    private val history = MutableStateFlow(initial)
    override val gmailHistoryId: Flow<String?> = history
    override val gmailConnected: Flow<Boolean> = MutableStateFlow(true)
    override suspend fun setGmailHistoryId(historyId: String?) { history.value = historyId }
    override suspend fun setGmailConnected(connected: Boolean) {}
    override val calendarConnected: Flow<Boolean> = MutableStateFlow(false)
    override suspend fun setCalendarConnected(connected: Boolean) {}
    val current get() = history.value
}

private class FakeGmail : GmailRemote {
    val messages = mutableMapOf<String, Pair<GmailMessageMeta, String>>()
    var historyId = "100"
    var history: GmailHistoryResult = GmailHistoryResult.Page(emptyList(), null, "100")
    val queries = mutableListOf<String>()
    val bodiesFetched = mutableListOf<String>()
    var searchResult = emptyList<String>()

    fun add(id: String, subject: String, body: String, snippet: String = subject) {
        messages[id] = GmailMessageMeta(id, "alerts@hdfcbank.net", subject, snippet, 1_000L) to body
    }

    override suspend fun currentHistoryId() = historyId
    override suspend fun searchMessageIds(query: String): List<String> { queries += query; return searchResult }
    override suspend fun historySince(startHistoryId: String, pageToken: String?) = history
    override suspend fun getMetadata(id: String) = messages.getValue(id).first
    override suspend fun getBodyText(id: String): String { bodiesFetched += id; return messages.getValue(id).second }
}

class GmailSyncUseCaseTest {
    private val rent = ScheduledPayment(1, "House rent", 20_000_00, Recurrence.Once, 0L)
    private val payments = FakeScheduledPaymentRepository(listOf(rent))
    private val parser = RuleBasedMessageParser(ParserRuleLoader.loadDefault())
    private val process = ProcessIncomingMessageUseCase(
        parser, FakeTransactionRepository(), payments, CompletePaymentUseCase(payments, FakeReminderScheduler()),
    )

    private fun sync(remote: FakeGmail, state: FakeSyncState) = GmailSyncUseCase(remote, state, process)

    @Test
    fun `first run searches last 7 days and stores the bookmark`() = runBlocking {
        val gmail = FakeGmail().apply {
            historyId = "500"
            searchResult = listOf("m1")
            add("m1", "Rs 20,000 debited", "Rs 20000.00 debited from A/C. UPI Ref 123456789012")
        }
        val state = FakeSyncState()

        val result = sync(gmail, state)()

        assertEquals(listOf(GmailSyncUseCase.INITIAL_QUERY), gmail.queries)
        assertEquals("500", state.current)
        assertTrue(result.results.single() is ProcessResult.AutoCompleted) // email completed the rent reminder
    }

    @Test
    fun `incremental run processes new ids and advances the bookmark`() = runBlocking {
        val gmail = FakeGmail().apply {
            add("m2", "Payment received", "Rs 500 credited. UTR 111122223333")
            history = GmailHistoryResult.Page(listOf("m2"), null, "250")
        }
        val state = FakeSyncState("200")

        sync(gmail, state)()

        assertEquals(emptyList<String>(), gmail.queries) // no search needed
        assertEquals("250", state.current)
        assertEquals(listOf("m2"), gmail.bodiesFetched)
    }

    @Test
    fun `expired history falls back to a 2 day search`() = runBlocking {
        val gmail = FakeGmail().apply {
            history = GmailHistoryResult.Expired
            historyId = "900"
        }
        val state = FakeSyncState("1")

        sync(gmail, state)()

        assertEquals(listOf(GmailSyncUseCase.FALLBACK_QUERY), gmail.queries)
        assertEquals("900", state.current)
    }

    @Test
    fun `unrelated mail is never downloaded`() = runBlocking {
        val gmail = FakeGmail().apply {
            add("promo", "Weekend sale on shoes", "big discounts", snippet = "Up to 50% off")
            history = GmailHistoryResult.Page(listOf("promo"), null, "300")
        }

        val result = sync(gmail, FakeSyncState("200"))()

        assertEquals(emptyList<String>(), gmail.bodiesFetched)
        assertEquals(1, result.examined)
        assertEquals(0, result.downloaded)
    }

    @Test
    fun `failure leaves the bookmark unchanged so the range is retried`() {
        val gmail = OfflineGmail(FakeGmail().apply { history = GmailHistoryResult.Page(listOf("x"), null, "999") })
        val state = FakeSyncState("200")

        val failed = runCatching { runBlocking { GmailSyncUseCase(gmail, state, process)() } }.exceptionOrNull()

        assertTrue(failed is java.io.IOException)
        assertEquals("200", state.current)
    }
}

/** A Gmail whose message lookups fail like a dropped connection; everything else is delegated. */
private class OfflineGmail(delegate: GmailRemote) : GmailRemote by delegate {
    override suspend fun getMetadata(id: String): GmailMessageMeta = throw java.io.IOException("offline")
}
