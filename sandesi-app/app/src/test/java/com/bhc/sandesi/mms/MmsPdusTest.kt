package com.bhc.sandesi.mms

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Feeds hand-built MMS PDUs (OMA MMS 1.x binary encoding) through the library parser.
 * The bytes are synthetic, so no real user data is involved.
 */
class MmsPdusTest {

    private fun pdu(block: ByteArrayOutputStream.() -> Unit) = ByteArrayOutputStream().apply(block).toByteArray()

    private fun ByteArrayOutputStream.bytes(vararg values: Int) = values.forEach { write(it) }

    /** A null-terminated string, the MMS "text-string" encoding. */
    private fun ByteArrayOutputStream.text(value: String) {
        write(value.toByteArray(Charsets.UTF_8))
        write(0)
    }

    private fun notificationInd() = pdu {
        bytes(0x8C, 0x82)            // message type: m-notification-ind
        bytes(0x98); text("T1")      // transaction id
        bytes(0x8D, 0x90)            // MMS version 1.0
        bytes(0x8A, 0x80)            // message class: personal
        bytes(0x8E, 0x02, 0x03, 0xE8) // message size: 1000 bytes
        bytes(0x88, 0x04, 0x81, 0x02, 0x0F, 0xA0) // expiry: relative, 4000 s
        bytes(0x83); text("http://mms.example.com/m1") // where to download the message
    }

    private fun retrieveConf(textBody: String) = pdu {
        bytes(0x8C, 0x84)            // message type: m-retrieve-conf
        bytes(0x98); text("T2")
        bytes(0x8D, 0x90)
        bytes(0x85, 0x04, 0x5F, 0xE0, 0x00, 0x00) // date
        val sender = "+919800000000/TYPE=PLMN"
        bytes(0x89, 1 + sender.length + 1, 0x80); text(sender) // from: address-present token + address
        bytes(0x96); text("Rent receipt")                       // subject
        bytes(0x84, 0xA3)            // content type: application/vnd.wap.multipart.mixed
        bytes(0x02)                  // two parts
        // part 1: text/plain (well-known type 0x83)
        val data = textBody.toByteArray(Charsets.UTF_8)
        bytes(0x01, data.size, 0x83); write(data)
        // part 2: an image, which must be ignored
        val imageType = "image/png"
        bytes(imageType.length + 1, 0x03); text(imageType); bytes(1, 2, 3)
    }

    @Test
    fun `notification gives the download url and transaction id`() {
        val notification = MmsPdus.parseNotification(notificationInd())
        assertNotNull(notification)
        assertEquals("http://mms.example.com/m1", notification!!.contentLocation)
        assertEquals("T1", notification.transactionId)
    }

    @Test
    fun `retrieve-conf gives sender subject and only the text part`() {
        val mms = MmsPdus.parseRetrieveConf(retrieveConf("Rs 20000 debited. UPI Ref 123456789012"))
        assertNotNull(mms)
        assertEquals("+919800000000", mms!!.sender) // "/TYPE=PLMN" suffix removed
        assertEquals("Rent receipt", mms.subject)
        assertEquals(listOf("Rs 20000 debited. UPI Ref 123456789012"), mms.textParts)
    }

    @Test
    fun `garbage and wrong message types return null instead of crashing`() {
        assertNull(MmsPdus.parseNotification(byteArrayOf(1, 2, 3)))
        assertNull(MmsPdus.parseNotification(retrieveConf("x"))) // a retrieve-conf is not a notification
        assertNull(MmsPdus.parseRetrieveConf(ByteArray(0)))
    }
}
