package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.AgendaWindow
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.EventStatus
import java.time.LocalDate
import java.time.ZoneId

/**
 * The way back from the calendar app (ADR 0006, decision 7; PLANNING.md §11 step 11.5): whether
 * the event the sheet handed over was saved is read on the calendar, never taken on trust. The
 * dates around the event are read when the reader leaves for the calendar app and again when they
 * come back, and the event saved is the one that was not there. Compared in memory, and nothing
 * stored.
 *
 * Over every calendar and with no choice of the reader's applied: the calendar an event is saved
 * in is chosen in the calendar app, and one the reader hides on Today is still theirs.
 */
object WayBack {
    /**
     * How far past the later of today and the draft's date the event is looked for: the reader
     * may move it in the editor, and a month ahead is as far as a correction goes.
     */
    const val DAYS_AHEAD = 31L

    /**
     * The dates to read for a draft on [date], handed over on [today]: from the day before the
     * earlier of the two (an all-day event is stored on UTC's dates, a corrected one may fall the
     * day before) to [DAYS_AHEAD] days past the later.
     */
    fun dates(today: LocalDate, date: LocalDate): ClosedRange<LocalDate> =
        minOf(today, date).minusDays(1)..maxOf(today, date).plusDays(DAYS_AHEAD)

    /** The read for [dates], widened as every read of whole dates is. */
    fun window(today: LocalDate, date: LocalDate, zone: ZoneId): AgendaWindow =
        dates(today, date).let { AgendaWindow.of(it.start, it.endInclusive, zone) }

    /** The events the dates hold as the reader leaves, by their ids. */
    fun known(instances: List<EventInstance>): Set<Long> = instances.mapTo(HashSet()) { it.eventId }

    /**
     * The event saved meanwhile: the first to start of [instances] whose event [known] did not
     * hold, so a new series is found at its first occurrence. An event that was there and moved
     * is not it (the page of a day brings such a one into view; a sheet that said «Done» of it
     * would say it of the wrong event), nor is a cancelled one. Null when there is none, as when
     * the reader left the editor without saving, or saved past the dates read.
     */
    fun saved(instances: List<EventInstance>, known: Set<Long>): EventInstance? = instances.asSequence()
        .filter { it.eventId !in known && it.status != EventStatus.CANCELED }
        .minWithOrNull(compareBy<EventInstance> { it.begin }.thenBy { it.eventId })
}
