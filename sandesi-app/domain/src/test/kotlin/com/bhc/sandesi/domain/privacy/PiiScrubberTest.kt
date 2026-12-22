package com.bhc.sandesi.domain.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PiiScrubberTest {
    @Test
    fun `redacts amounts phone numbers references upi ids and emails`() {
        val dirty = "Failed for Rs.20,000.00 to raj@okhdfc ref 434512345678, call +91 98000 00000 or a.b@mail.com"
        val clean = PiiScrubber.scrub(dirty)
        assertEquals("Failed for [amount] to [upi] ref [number], call [number] or [email]", clean)
    }

    @Test
    fun `leaves ordinary diagnostic text alone`() {
        val text = "NullPointerException at ProcessIncomingSmsWorker.doWork line 42"
        assertEquals(text, PiiScrubber.scrub(text))
        assertFalse(PiiScrubber.scrub("attempt 3 of 3").contains("["))
    }
}
