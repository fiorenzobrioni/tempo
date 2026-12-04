package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.takesTime
import com.callbackdev.tempo.core.model.AgendaDay
import com.callbackdev.tempo.core.model.AllDayEntry
import com.callbackdev.tempo.core.model.EventInstance
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * What the date of a draft already holds, for the one sentence said before the reader hands the
 * event to the calendar app (PLANNING.md §6; ADR 0006, decision 5): free, the free time the draft
 * falls in, or what it overlaps. A structure, never a string: the words are resources, in both
 * languages, with plurals.
 *
 * The date is an [AgendaDay] as `AgendaBuilder.days` builds it with the reader's choices, so a
 * hidden calendar and a declined invitation count here as they count on Today, and an all-day
 * event is on its UTC dates.
 */
sealed interface DraftDay {
    /**
     * The date's all-day row as Today lists it, an event with a time that covers the whole date
     * included: said beside any answer, by the first one's title ("Holidays" across the date is
     * worth saying whatever the hour).
     */
    val allDay: List<AllDayEntry>

    /** No event with a time on the date. */
    data class Free(override val allDay: List<AllDayEntry> = emptyList()) : DraftDay

    /**
     * The draft's time is free.
     *
     * @property previous the event the free time starts at the end of: the last to end before the
     *   draft. Null when nothing takes the time before it, or when that event is already over (on
     *   today the free time has no start worth saying).
     * @property next the event the free time ends at the start of. Null when nothing follows.
     */
    data class Fits(
        val previous: EventInstance?,
        val next: EventInstance?,
        override val allDay: List<AllDayEntry> = emptyList(),
    ) : DraftDay {
        val from: Instant? get() = previous?.end
        val until: Instant? get() = next?.begin
    }

    /** The draft's time is taken: by [first], the first to start, and by [others] more. */
    data class Overlaps(
        val first: EventInstance,
        val others: Int,
        override val allDay: List<AllDayEntry> = emptyList(),
    ) : DraftDay

    /**
     * For a draft of the whole day, which overlaps nothing: the date has [count] events with a
     * time, [first] the first of them.
     */
    data class Holds(val count: Int, val first: EventInstance, override val allDay: List<AllDayEntry> = emptyList()) :
        DraftDay

    companion object {
        /** How long a draft with no end is taken to last: the hour the calendar app's door adds. */
        val UNSAID_LENGTH: Duration = Duration.ofHours(1)

        /**
         * @param begin the draft's start. Not read for a draft of the whole day: its date is [day]'s.
         * @param end the draft's end; null, or not after [begin], is [UNSAID_LENGTH] after it.
         * @param day the draft's date, read with the reader's choices. A draft that runs past
         *   midnight is answered for this date alone.
         * @return null for a date before today in [zone]: the draft's own note says it is past,
         *   and what that day held is no help.
         */
        fun of(begin: Instant, end: Instant?, allDay: Boolean, day: AgendaDay, now: Instant, zone: ZoneId): DraftDay? {
            if (day.date < LocalDate.ofInstant(now, zone)) return null
            val timed = day.timed.map { it.event }
            if (timed.isEmpty()) return Free(day.allDay)
            if (allDay) return Holds(timed.size, timed.first(), day.allDay)

            val until = end?.takeIf { it > begin } ?: begin.plus(UNSAID_LENGTH)
            // A moment takes no time: free time runs through it, as it does on Today.
            val busy = timed.filter { it.takesTime && it.end > it.begin }
            val over = busy.filter { it.begin < until && it.end > begin }
            if (over.isNotEmpty()) return Overlaps(over.first(), over.size - 1, day.allDay)
            return Fits(
                previous = busy.filter { it.end <= begin && it.end > now }.maxByOrNull { it.end },
                next = busy.firstOrNull { it.begin >= until },
                allDay = day.allDay,
            )
        }
    }
}
