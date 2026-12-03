package com.callbackdev.tempo.shell

import android.content.Intent

/**
 * The text a reader hands Tempo through one of its two doors (ADR 0006, decision 1): what they
 * selected in another app and sent with «Create event» (`ACTION_PROCESS_TEXT`), or what they shared
 * (`ACTION_SEND`), with the subject an email app adds to it.
 *
 * Not a data class: its `toString` would carry the reader's words into whatever log line or
 * exception's message named it, and the text is in neither (PLANNING.md §11, Phase 11's rules).
 *
 * @property text as received, not trimmed: what the sheet underlines is underlined in it.
 * @property subject an email's; null from the selection menu, and where there is none.
 */
internal class HandedText private constructor(val text: String, val subject: String?) {
    companion object {
        /**
         * What [intent] hands over; null when it is neither door's, or brings no text: a share of
         * a file, a selection of nothing, an extra that is not text at all.
         */
        fun of(intent: Intent?): HandedText? {
            if (intent == null) return null
            val shared = intent.action == Intent.ACTION_SEND
            val text = when {
                shared -> intent.words(Intent.EXTRA_TEXT)
                intent.action == Intent.ACTION_PROCESS_TEXT -> intent.words(Intent.EXTRA_PROCESS_TEXT)
                else -> null
            }
            if (text.isNullOrBlank()) return null
            val subject = if (shared) intent.words(Intent.EXTRA_SUBJECT)?.takeIf { it.isNotBlank() } else null
            return HandedText(text, subject)
        }

        /**
         * An extra as plain words (a styled text loses its styles). Another app wrote the intent:
         * an extra of another kind, or one this app cannot unpack, is no text and no crash.
         */
        private fun Intent.words(name: String): String? =
            runCatching { getCharSequenceExtra(name)?.toString() }.getOrNull()
    }
}
