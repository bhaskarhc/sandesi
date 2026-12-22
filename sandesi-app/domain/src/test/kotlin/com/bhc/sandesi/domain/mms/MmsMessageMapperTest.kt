package com.bhc.sandesi.domain.mms

import com.bhc.sandesi.domain.model.IngestionSource
import com.bhc.sandesi.domain.parser.ParserRuleLoader
import com.bhc.sandesi.domain.parser.RuleBasedMessageParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MmsMessageMapperTest {
    @Test
    fun `joins text parts and keeps subject`() {
        val raw = MmsMessageMapper.toRaw("m1", " +919800000000 ", "Rent receipt", listOf("Rs 20000 debited", "  ", "UPI Ref 123456789012"), 5L)!!
        assertEquals(IngestionSource.MMS, raw.source)
        assertEquals("+919800000000", raw.sender)
        assertEquals("Rent receipt", raw.subject)
        assertEquals("Rs 20000 debited\nUPI Ref 123456789012", raw.body)
    }

    @Test
    fun `mms without any text is skipped`() {
        assertNull(MmsMessageMapper.toRaw("m2", "x", null, emptyList(), 0L))
        assertNull(MmsMessageMapper.toRaw("m3", "x", "  ", listOf(" "), 0L))
    }

    @Test
    fun `missing sender becomes unknown`() {
        assertEquals("unknown", MmsMessageMapper.toRaw("m4", null, "Hi", emptyList(), 0L)!!.sender)
    }

    @Test
    fun `mms text can be parsed as a transaction`() {
        val raw = MmsMessageMapper.toRaw("m5", "VM-HDFCBK", null, listOf("Rs 500 debited. UPI Ref 111122223333"), 0L)!!
        assertNotNull(RuleBasedMessageParser(ParserRuleLoader.loadDefault()).parse(raw))
    }
}
