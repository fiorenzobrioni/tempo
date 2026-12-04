package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.AgendaWindow
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.EventStatus
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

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
     * How far from today a draft's date may be for the dates between the two to be read as well.
     * A date further than this (a deadline years ahead, a date long gone) is read with today, each
     * with its own month and nothing of what lies between: years of every calendar are not held in
     * memory, nor asked of the provider, to find one event.
     */
    const val DAYS_APART = 62L

    /**
     * The dates to read for a draft on [date], handed over on [today]: from the day before the
     * earlier of the two (an all-day event is stored on UTC's dates, a corrected one may fall the
     * day before) to [DAYS_AHEAD] days past the later. Where the two are more than [DAYS_APART]
     * days apart, each has its own dates, the earlier first: the event is saved on the date
     * proposed or, corrected in the editor, near today, and not in the months between.
     */
    fun dates(today: LocalDate, date: LocalDate): List<ClosedRange<LocalDate>> {
        val first = minOf(today, date)
        val last = maxOf(today, date)
        return if (ChronoUnit.DAYS.between(first, last) <= DAYS_APART) {
            listOf(around(first, last))
        } else {
            listOf(around(first, first), around(last, last))
        }
    }

    /** The reads for [dates], each widened as every read of whole dates is. */
    fun windows(today: LocalDate, date: LocalDate, zone: ZoneId): List<AgendaWindow> =
        dates(today, date).map { AgendaWindow.of(it.start, it.endInclusive, zone) }

    private fun around(first: LocalDate, last: LocalDate): ClosedRange<LocalDate> =
        first.minusDays(1)..last.plusDays(DAYS_AHEAD)

    /** The events the dates hold as the reader leaves, by their ids. */
    fun known(instances: List<EventInstance>): Set<Long> = instances.mapTo(HashSet()) { it.eventId }

    /**
     * The event saved meanwhile: the first to start of [instances] whose event [known] did not
     * hold, so a new series is found at its first occurrence. An event that was there and moved
     * is not it (the page of a day brings such a one into view; a sheet that said «Done» of it
     * would say it of the wrong event), nor is a cancelled one. Null when there is none, as when
     * the reader left the editor without saving, or saved past the dates read. [instances] may be
     * of more than one read ([windows]), and hold an event of both twice.
     */
    fun saved(instances: List<EventInstance>, known: Set<Long>): EventInstance? = instances.asSequence()
        .filter { it.eventId !in known && it.status != EventStatus.CANCELED }
        .minWithOrNull(compareBy<EventInstance> { it.begin }.thenBy { it.eventId })
}
