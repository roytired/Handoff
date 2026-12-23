package com.handoff.app.contact

enum class ContactPhase {
    LOCK,
    REVEAL,
}

data class ContactUiState(
    val phase: ContactPhase = ContactPhase.LOCK,
    val draftInput: String = "",
    val isPeekingDraft: Boolean = false,
    val secretWord: String = "",
    val revealedCount: Int = 1,
    val isPeekingFullWord: Boolean = false,
    val isContactCountdownOpen: Boolean = false,
    val showResetConfirmDialog: Boolean = false,
) {
    val canLockWord: Boolean
        get() = ContactEngine.canLock(draftInput)

    val displayedPrefix: String
        get() = ContactEngine.formatSpacedLetters(
            ContactEngine.revealedPrefix(secretWord, revealedCount),
        )

    val spacedFullWord: String
        get() = ContactEngine.formatSpacedLetters(secretWord)

    val isWordCompleted: Boolean
        get() = ContactEngine.isWordCompleted(secretWord, revealedCount)
}
