package com.callbackdev.tempo.core.calendar

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import com.callbackdev.tempo.core.domain.text.DraftDay
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The doors to the reader's calendar app (PLANNING.md §4.7). Tempo never writes the calendar:
 * seeing an event in full, creating one and editing one happen there, through Android's own
 * documented intents, and Tempo reads the result back when the provider changes.
 *
 * `ACTION_EDIT` is deliberately absent: calendar apps differ in what they do with it, and
 * `ACTION_VIEW` on the occurrence works everywhere, with editing one tap away. It joins only if
 * the owner's calendar apps are measured honouring it (§15).
 */
object CalendarIntents {
    /** One occurrence of an event: the event's page, at this occurrence's own times. */
    fun view(event: EventInstance): Intent = Intent(Intent.ACTION_VIEW)
        .setData(ContentUris.withAppendedId(Events.CONTENT_URI, event.eventId))
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end.toEpochMilli())

    /** The calendar app's new-event page, starting at [begin] (the next half hour, or a free gap's start). */
    fun insert(begin: Instant, end: Instant = begin.plus(NEW_EVENT_LENGTH)): Intent = Intent(Intent.ACTION_INSERT)
        .setData(Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.toEpochMilli())

    /**
     * The calendar app's new-event page filled in with [event]: its title, its place and its notes
     * where it has them, its times, and whether it is a whole day. The reader saves it there, or
     * does not.
     *
     * A whole day is given as the midnights of its dates in [zone], the phone's: the platform's
     * own editor reads the two times of a new all-day event by the phone's clock, takes the date
     * each falls on, and counts an end at midnight as the day before. Midnight UTC, which is how
     * the provider stores the event once saved, would be the day before west of Greenwich and an
     * event of two days east of it (PLANNING.md §4.7).
     */
    fun insert(event: FilledEvent, zone: ZoneId = ZoneId.systemDefault()): Intent {
        val intent = if (event.allDay) {
            val first = LocalDate.ofInstant(event.begin, ZoneOffset.UTC)
            // Exclusive, as stored; an end that is not after its start is the one date.
            val after = maxOf(LocalDate.ofInstant(event.end, ZoneOffset.UTC), first.plusDays(1))
            insert(first.atStartOfDay(zone).toInstant(), after.atStartOfDay(zone).toInstant())
                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        } else {
            insert(event.begin, if (event.end > event.begin) event.end else event.begin.plus(NEW_EVENT_LENGTH))
        }
        // A field with nothing to say is left out: an empty extra would fill the editor's field
        // with nothing, where its own hint belongs.
        event.title?.takeIf { it.isNotBlank() }?.let { intent.putExtra(Events.TITLE, it) }
        event.place?.takeIf { it.isNotBlank() }?.let { intent.putExtra(Events.EVENT_LOCATION, it) }
        event.description?.takeIf { it.isNotBlank() }?.let { intent.putExtra(Events.DESCRIPTION, notes(it)) }
        return intent
    }

    /**
     * An event's notes as they are handed over: whole up to [NOTES_LENGTH], and cut there with a
     * mark that says so, never in the middle of a character of two halves. An intent travels in
     * one transaction with everything else in it, and one too large opens nothing at all.
     */
    private fun notes(text: String): String {
        if (text.length <= NOTES_LENGTH) return text
        val end = if (Character.isHighSurrogate(text[NOTES_LENGTH - 1])) NOTES_LENGTH - 1 else NOTES_LENGTH
        return text.substring(0, end) + CUT_MARK
    }

    /** The calendar app on the day of [moment]. */
    fun openDay(moment: Instant): Intent {
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .also { ContentUris.appendId(it, moment.toEpochMilli()) }
            .build()
        return Intent(Intent.ACTION_VIEW).setData(uri)
    }

    /**
     * Whether an app on the phone takes [intent]: a button whose intent nothing takes is not drawn
     * (CLAUDE.md, Read-only). Seen through the manifest's `<queries>`.
     */
    fun canOpen(context: Context, intent: Intent): Boolean = context.packageManager.resolveActivity(
        intent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
    ) != null

    /**
     * A new event lasts an hour until the reader says otherwise, as calendar apps propose. One
     * hour with the one a draft with no end is weighed by against its day: what is said of the
     * day is said of the event handed over.
     */
    val NEW_EVENT_LENGTH: Duration = DraftDay.UNSAID_LENGTH

    /**
     * The longest notes handed to the calendar app: far more than a message, a page pasted whole
     * at most, and well under what an intent may carry.
     */
    const val NOTES_LENGTH = 20_000

    /** What ends notes that were cut. */
    const val CUT_MARK = "…"
}
