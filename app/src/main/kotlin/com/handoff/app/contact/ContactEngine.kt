package com.handoff.app.contact

/**
 * Pure Kotlin rules engine for Contact (zero Android imports).
 * Guarantees letters-only uppercase sanitization, >= 2 letter lock requirement,
 * and prefix-only reveals that never expose remaining word length.
 */
object ContactEngine {
    const val MIN_WORD_LENGTH: Int = 2
    const val MAX_WORD_LENGTH: Int = 24
    const val CONTACT_COUNTDOWN_MS: Long = 5_000L

    /**
     * Filters to ASCII A-Z letters only, trimmed and uppercased safely across all locales.
     */
    fun sanitizeInput(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val upper = when (ch) {
                in 'a'..'z' -> (ch - 'a' + 'A'.code).toChar()
                in 'A'..'Z' -> ch
                else -> null
            }
            if (upper != null && sb.length < MAX_WORD_LENGTH) {
                sb.append(upper)
            }
        }
        return sb.toString()
    }

    fun canLock(sanitizedWord: String): Boolean =
        sanitizedWord.length >= MIN_WORD_LENGTH

    fun revealedPrefix(secretWord: String, revealedCount: Int): String {
        if (secretWord.isEmpty()) return ""
        val count = revealedCount.coerceIn(1, secretWord.length)
        return secretWord.substring(0, count)
    }

    fun formatSpacedLetters(text: String): String =
        text.toCharArray().joinToString(separator = " ")

    fun revealNextCount(secretWord: String, currentCount: Int): Int {
        if (secretWord.isEmpty()) return 0
        return (currentCount + 1).coerceAtMost(secretWord.length)
    }

    fun isWordCompleted(secretWord: String, revealedCount: Int): Boolean =
        secretWord.isNotEmpty() && revealedCount >= secretWord.length

    fun formatCountdownSeconds(remainingMs: Long): String {
        val clamped = remainingMs.coerceAtLeast(0L)
        val totalTenths = (clamped + 99L) / 100L
        val seconds = totalTenths / 10L
        val tenths = totalTenths % 10L
        return "$seconds.$tenths"
    }
}
