package com.callbackdev.tempo.core.domain.text

/**
 * A text written in Tempo's own field, measured (PLANNING.md §11 step 12.1; ADR 0007, decision 6):
 * a sentence typed is the event's title and times already, and goes nowhere else; a message is
 * more than that, and may go into the event's notes, as a message handed over does.
 */
object WrittenText {
    /** Longer than this, a text is more than a sentence typed. */
    const val SENTENCE_LENGTH = 100

    /**
     * Whether [text] is a message rather than a sentence typed: it came by «Paste» ([pasted]), it
     * runs over more than one line, or it is longer than [SENTENCE_LENGTH]. It is when «Attach the
     * message» is offered.
     */
    fun isMessage(text: String, pasted: Boolean): Boolean =
        pasted || text.length > SENTENCE_LENGTH || text.any { it == '\n' || it == '\r' }
}
