package com.bhc.sandesi.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarInitialTest {
    @Test
    fun `bank sender uses the letter after the routing prefix`() {
        assertEquals("H", avatarInitial("VM-HDFCBK"))
        assertEquals("S", avatarInitial("AX-SBIUPI"))
    }

    @Test
    fun `plain names use their first letter`() {
        assertEquals("R", avatarInitial("rajesh"))
        assertEquals("Z", avatarInitial("Zomato"))
    }

    @Test
    fun `phone numbers fall back to a hash sign`() {
        assertEquals("#", avatarInitial("+919800000000"))
        assertEquals("#", avatarInitial(""))
    }
}
