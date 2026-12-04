package com.callbackdev.tempo.shell

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.callbackdev.tempo.FromTextActivity
import com.callbackdev.tempo.core.domain.month.MonthPages
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException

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
     * The sheet's own field, where the reader writes the event (PLANNING.md §11 steps 12.2 and
     * 12.3): Tempo's own explicit intent ([writing]), from its launcher shortcut and from the long
     * touch on Today's and the month's new-event button.
     *
     * @property day the date the month had chosen; null from the launcher and from Today.
     */
    data class Written(val day: LocalDate?) : Door

    companion object {
        /** The action of the field's door: Tempo's own, given only by an explicit intent. */
        const val ACTION_WRITE_EVENT = "com.callbackdev.tempo.action.WRITE_EVENT"

        /** The month's chosen date, with [ACTION_WRITE_EVENT]: ISO-8601, as `LocalDate` writes it. */
        const val EXTRA_DAY = "com.callbackdev.tempo.extra.DAY"

        /** The field's door: the sheet opened on an empty field, the date [day] at hand if given. */
        fun writing(context: Context, day: LocalDate? = null): Intent = Intent(ACTION_WRITE_EVENT)
            .setComponent(ComponentName(context, FromTextActivity::class.java))
            .apply { if (day != null) putExtra(EXTRA_DAY, day.toString()) }

        /**
         * The door [intent] opens; null when it is none of them, or brings no text: a share of a
         * file, a selection of nothing, an extra that is not text at all.
         */
        fun of(intent: Intent?): Door? {
            if (intent == null) return null
            if (intent.action == ACTION_WRITE_EVENT) return Written(intent.day())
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

        /**
         * The month's date. Only Tempo writes this intent, but an explicit intent can be written by
         * anyone who names the activity: a date that is not one opens the field with none, and so
         * does a date outside the month's pages, which no page of Tempo's chooses: Material's date
         * picker would open on today instead, and at the far end of what a date can be, the day
         * after it (a whole day's end) is an exception.
         */
        private fun Intent.day(): LocalDate? = try {
            getStringExtra(EXTRA_DAY)?.let(LocalDate::parse)?.takeIf { YearMonth.from(it) in PAGES }
        } catch (_: DateTimeParseException) {
            // An extra of another kind is null already: the Bundle answers so and logs it.
            null
        }

        /** The months the month's pages hold. */
        private val PAGES = MonthPages.FIRST..MonthPages.LAST
    }
}
