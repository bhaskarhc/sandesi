package com.bhc.sandesi.domain.sms

import com.bhc.sandesi.domain.model.SmsDirection
import com.bhc.sandesi.domain.model.SmsEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationBuilderTest {
    private fun sms(id: Long, thread: Long, at: Long, dir: SmsDirection = SmsDirection.INCOMING, read: Boolean = true) =
        SmsEntry(id, thread, "addr$thread", "msg$id", at, dir, read)

    @Test
    fun `groups by thread newest first with latest snippet`() {
        val rows = ConversationBuilder.build(listOf(sms(1, 1, 10), sms(2, 2, 30), sms(3, 1, 20)))
        assertEquals(listOf(2L, 1L), rows.map { it.threadId })
        assertEquals("msg3", rows[1].snippet)
        assertEquals(2, rows[1].messageCount)
    }

    @Test
    fun `counts only unread incoming messages`() {
        val rows = ConversationBuilder.build(
            listOf(
                sms(1, 1, 1, read = false),
                sms(2, 1, 2, read = false),
                sms(3, 1, 3, SmsDirection.OUTGOING, read = false),
                sms(4, 1, 4, read = true),
            ),
        )
        assertEquals(2, rows.single().unreadCount)
    }

    @Test
    fun `empty list gives empty inbox`() {
        assertEquals(emptyList<Any>(), ConversationBuilder.build(emptyList()))
    }
}
