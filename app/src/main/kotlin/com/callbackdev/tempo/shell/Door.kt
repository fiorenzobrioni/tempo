package com.callbackdev.tempo.shell

import android.content.Intent
import java.time.LocalDate

/**
 * The way a reader came to the sheet (ADR 0006, decision 1; ADR 0007, decision 1): a text handed
 * over through one of Phase 11's two doors, or the sheet's own field, opened empty.
 */
internal sealed interface Door {
    /**
     * The text a reader hands Tempo: what they selected in another app and sent with «Create
     * event» (`ACTION_PROCESS_TEXT`), or what they shared (`ACTION_SEND`), with the subject an
     * email app adds to it.
     *
     * Not a data class: its `toString` would carry the reader's words into whatever log line or
     * exception's message named it, and the text is in neither (PLANNING.md §11, Phase 11's rules).
     *
     * @property text as received, not trimmed: what the sheet underlines is underlined in it.
     * @property subject an email's; null from the selection menu, and where there is none.
     */
    class Handed internal constructor(val text: String, val subject: String?) : Door

    /**
     * The sheet's own field, where the reader writes the event (PLANNING.md §11 step 12.2): Tempo's
     * own explicit intent, from its launcher shortcut (and, from step 12.3, from the long touch on
     * the new-event button).
     *
     * @property day the date the month had chosen; null from the launcher and from Today.
     */
    data class Written(val day: LocalDate?) : Door

    companion object {
        /** The action of the field's door: Tempo's own, given only by an explicit intent. */
        const val ACTION_WRITE_EVENT = "com.callbackdev.tempo.action.WRITE_EVENT"

        /**
         * The door [intent] opens; null when it is none of them, or brings no text: a share of a
         * file, a selection of nothing, an extra that is not text at all.
         */
        fun of(intent: Intent?): Door? {
            if (intent == null) return null
            if (intent.action == ACTION_WRITE_EVENT) return Written(day = null)
            val shared = intent.action == Intent.ACTION_SEND
            val text = when {
                shared -> intent.words(Intent.EXTRA_TEXT)
                intent.action == Intent.ACTION_PROCESS_TEXT -> intent.words(Intent.EXTRA_PROCESS_TEXT)
                else -> null
            }
            if (text.isNullOrBlank()) return null
            val subject = if (shared) intent.words(Intent.EXTRA_SUBJECT)?.takeIf { it.isNotBlank() } else null
            return Handed(text, subject)
        }

        /**
         * An extra as plain words (a styled text loses its styles). Another app wrote the intent:
         * an extra of another kind, or one this app cannot unpack, is no text and no crash.
         */
        private fun Intent.words(name: String): String? =
            runCatching { getCharSequenceExtra(name)?.toString() }.getOrNull()
    }
}
