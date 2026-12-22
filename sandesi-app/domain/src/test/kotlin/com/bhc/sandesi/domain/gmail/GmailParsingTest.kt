package com.bhc.sandesi.domain.gmail

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GmailParsingTest {
    private fun b64(text: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(text.toByteArray())

    @Test
    fun `prefers the plain text part of multipart alternative`() {
        val tree = MimePart(
            "multipart/alternative",
            parts = listOf(MimePart("text/html", b64("<p>HTML version</p>")), MimePart("text/plain", b64("Plain version Rs 500 debited"))),
        )
        assertEquals("Plain version Rs 500 debited", GmailBodyExtractor.extract(tree))
    }

    @Test
    fun `falls back to html converted to text and finds nested parts`() {
        val tree = MimePart(
            "multipart/mixed",
            parts = listOf(MimePart("multipart/related", parts = listOf(MimePart("text/html", b64("<div>Paid&nbsp;<b>&#8377;500</b><br>UTR 123</div>"))))),
        )
        assertEquals("Paid ₹500\nUTR 123", GmailBodyExtractor.extract(tree))
    }

    @Test
    fun `no readable part gives empty text`() {
        assertEquals("", GmailBodyExtractor.extract(MimePart("image/png", b64("xx"))))
    }

    @Test
    fun `html conversion drops scripts and styles`() {
        val text = HtmlToText.convert("<style>p{color:red}</style><script>alert(1)</script><p>Hello &amp; welcome</p>")
        assertEquals("Hello & welcome", text)
    }

    @Test
    fun `relevance filter accepts money mail and rejects promos`() {
        fun meta(subject: String, snippet: String = "") = GmailMessageMeta("1", "a@b", subject, snippet, 0)
        assertTrue(GmailRelevanceFilter.isRelevant(meta("Your rent receipt")))
        assertTrue(GmailRelevanceFilter.isRelevant(meta("Hello", "Rs. 500 was debited")))
        assertFalse(GmailRelevanceFilter.isRelevant(meta("Weekend sale", "Shoes up to 50% off")))
    }
}
