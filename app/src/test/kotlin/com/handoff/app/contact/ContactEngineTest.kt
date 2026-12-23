package com.handoff.app.contact

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactEngineTest {

    @Test
    fun sanitizeInputKeepsLettersOnlyAndUppercasesLocaleSafely() {
        assertEquals("PARADOX", ContactEngine.sanitizeInput("  pa-ra 123 dox! "))
        assertEquals("IGLOO", ContactEngine.sanitizeInput("igloo"))
        assertEquals("", ContactEngine.sanitizeInput("12345---"))
    }

    @Test
    fun lockRequiresAtLeastTwoLetters() {
        assertFalse(ContactEngine.canLock(""))
        assertFalse(ContactEngine.canLock("A"))
        assertTrue(ContactEngine.canLock("AB"))
        assertTrue(ContactEngine.canLock("CONTACT"))
    }

    @Test
    fun prefixRevealNeverLeaksLengthAndProgressesToCompletion() {
        val word = "PARADOX"
        assertEquals("P", ContactEngine.revealedPrefix(word, 1))
        assertEquals("P", ContactEngine.formatSpacedLetters(ContactEngine.revealedPrefix(word, 1)))
        assertEquals("P A R", ContactEngine.formatSpacedLetters(ContactEngine.revealedPrefix(word, 3)))
        assertFalse(ContactEngine.isWordCompleted(word, 3))

        var count = 1
        while (!ContactEngine.isWordCompleted(word, count)) {
            count = ContactEngine.revealNextCount(word, count)
        }
        assertEquals(word.length, count)
        assertTrue(ContactEngine.isWordCompleted(word, count))
        assertEquals("P A R A D O X", ContactEngine.formatSpacedLetters(ContactEngine.revealedPrefix(word, count)))
    }

    @Test
    fun countdownFormattingUsesDotSeparator() {
        assertEquals("5.0", ContactEngine.formatCountdownSeconds(5_000L))
        assertEquals("2.4", ContactEngine.formatCountdownSeconds(2_350L))
        assertEquals("0.0", ContactEngine.formatCountdownSeconds(0L))
    }
}
