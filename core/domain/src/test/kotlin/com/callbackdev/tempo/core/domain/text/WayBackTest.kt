package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.AgendaWindow
import com.callbackdev.tempo.core.domain.agenda.NewYork
import com.callbackdev.tempo.core.domain.agenda.Rome
import com.callbackdev.tempo.core.domain.agenda.allDay
import com.callbackdev.tempo.core.domain.agenda.at
import com.callbackdev.tempo.core.domain.agenda.timed
import com.callbackdev.tempo.core.model.AttendeeStatus
import com.callbackdev.tempo.core.model.EventStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class WayBackTest {
    private val today = LocalDate.of(2026, 12, 3)
    private val review = timed(1, "2026-12-03T10:00", "2026-12-03T11:00")
    private val dentist = timed(2, "2026-12-12T15:00", "2026-12-12T16:00")
    private val holidays = allDay(3, "2026-12-24", dates = 3)
    private val before = listOf(review, dentist, holidays)
    private val known = WayBack.known(before)

    @Test
    fun `a date to come is looked for from yesterday to a month past it`() {
        val dates = WayBack.dates(today, LocalDate.of(2026, 12, 12)).single()
        assertThat(dates.start).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(dates.endInclusive).isEqualTo(LocalDate.of(2027, 1, 12))
    }

    @Test
    fun `a date that has passed is looked for from the day before it to a month from today`() {
        val dates = WayBack.dates(today, LocalDate.of(2026, 11, 20)).single()
        assertThat(dates.start).isEqualTo(LocalDate.of(2026, 11, 19))
        assertThat(dates.endInclusive).isEqualTo(LocalDate.of(2027, 1, 3))
    }

    @Test
    fun `today's own date is looked for from yesterday`() {
        val dates = WayBack.dates(today, today).single()
        assertThat(dates.start).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(dates.endInclusive).isEqualTo(LocalDate.of(2027, 1, 3))
    }

    @Test
    fun `a date two months away is still read with today, in one stretch`() {
        val ahead = WayBack.dates(today, today.plusDays(62)).single()
        assertThat(ahead.start).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(ahead.endInclusive).isEqualTo(LocalDate.of(2027, 3, 6))
        val behind = WayBack.dates(today, today.minusDays(62)).single()
        assertThat(behind.start).isEqualTo(LocalDate.of(2026, 10, 1))
        assertThat(behind.endInclusive).isEqualTo(LocalDate.of(2027, 1, 3))
    }

    @Test
    fun `a date years ahead is read with its own month, and today with its own, not the years between`() {
        val (now, then) = WayBack.dates(today, LocalDate.of(2030, 12, 31))
        assertThat(now.start).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(now.endInclusive).isEqualTo(LocalDate.of(2027, 1, 3))
        assertThat(then.start).isEqualTo(LocalDate.of(2030, 12, 30))
        assertThat(then.endInclusive).isEqualTo(LocalDate.of(2031, 1, 31))
        assertThat(WayBack.dates(today, today.plusDays(63))).hasSize(2)
    }

    @Test
    fun `a date long gone is read the same way, the earlier dates first`() {
        val (then, now) = WayBack.dates(today, LocalDate.of(1961, 3, 12))
        assertThat(then.start).isEqualTo(LocalDate.of(1961, 3, 11))
        assertThat(then.endInclusive).isEqualTo(LocalDate.of(1961, 4, 12))
        assertThat(now.start).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(now.endInclusive).isEqualTo(LocalDate.of(2027, 1, 3))
    }

    @Test
    fun `the reads are the agenda's own windows for those dates, in the phone's zone`() {
        val date = LocalDate.of(2026, 12, 12)
        assertThat(WayBack.windows(today, date, Rome))
            .containsExactly(AgendaWindow.of(LocalDate.of(2026, 12, 2), LocalDate.of(2027, 1, 12), Rome))
        assertThat(WayBack.windows(today, date, NewYork).single().start).isEqualTo(at("2026-12-01T00:00", NewYork))
        assertThat(WayBack.windows(today, LocalDate.of(2030, 12, 31), Rome)).containsExactly(
            AgendaWindow.of(LocalDate.of(2026, 12, 2), LocalDate.of(2027, 1, 3), Rome),
            AgendaWindow.of(LocalDate.of(2030, 12, 30), LocalDate.of(2031, 1, 31), Rome),
        ).inOrder()
    }

    @Test
    fun `an event that both reads hold is one event`() {
        val trip = allDay(4, "2026-12-12")
        assertThat(WayBack.known(before + before)).isEqualTo(known)
        assertThat(WayBack.saved(before + trip + before + trip, known)).isEqualTo(trip)
    }

    @Test
    fun `the dates as they were hold nothing saved`() {
        assertThat(WayBack.saved(before, known)).isNull()
    }

    @Test
    fun `the event saved is the one that was not there`() {
        val visit = timed(4, "2026-12-12T10:30", "2026-12-12T11:30")
        assertThat(WayBack.saved(listOf(review, visit, dentist, holidays), known)).isEqualTo(visit)
    }

    @Test
    fun `it is found on the date the reader moved it to in the editor`() {
        val visit = timed(4, "2027-01-11T09:00", "2027-01-11T09:30")
        assertThat(WayBack.saved(before + visit, known)).isEqualTo(visit)
    }

    @Test
    fun `a whole day saved is found as any other`() {
        val trip = allDay(4, "2026-12-12")
        assertThat(WayBack.saved(before + trip, known)).isEqualTo(trip)
    }

    @Test
    fun `an event that was there and moved is not the one saved`() {
        val moved = dentist.copy(begin = at("2026-12-12T17:00"), end = at("2026-12-12T18:00"))
        assertThat(WayBack.saved(listOf(review, moved, holidays), known)).isNull()
    }

    @Test
    fun `an event gone and nothing added is nothing saved`() {
        assertThat(WayBack.saved(listOf(review, holidays), known)).isNull()
    }

    @Test
    fun `a series saved is found at its first occurrence`() {
        val first = timed(5, "2026-12-07T18:00", "2026-12-07T19:00")
        val second = first.copy(begin = at("2026-12-14T18:00"), end = at("2026-12-14T19:00"))
        val third = first.copy(begin = at("2026-12-21T18:00"), end = at("2026-12-21T19:00"))
        assertThat(WayBack.saved(before + listOf(third, second, first), known)).isEqualTo(first)
    }

    @Test
    fun `of two that were not there, the first to start`() {
        val late = timed(6, "2026-12-20T08:00", "2026-12-20T08:30")
        val early = timed(7, "2026-12-05T08:00", "2026-12-05T08:30")
        assertThat(WayBack.saved(before + late + early, known)).isEqualTo(early)
    }

    @Test
    fun `an event cancelled is not one saved`() {
        val cancelled = timed(8, "2026-12-12T10:30", "2026-12-12T11:30", status = EventStatus.CANCELED)
        assertThat(WayBack.saved(before + cancelled, known)).isNull()
    }

    @Test
    fun `nothing the reader hides on Today is left out`() {
        // A calendar hidden in Tempo, an invitation declined: the reader saved it, and it is there.
        val hidden = timed(9, "2026-12-12T10:30", "2026-12-12T11:30", calendarId = 7)
        val declined = timed(10, "2026-12-13T10:30", "2026-12-13T11:30", selfStatus = AttendeeStatus.DECLINED)
        assertThat(WayBack.saved(before + hidden, known)).isEqualTo(hidden)
        assertThat(WayBack.saved(before + declined, known)).isEqualTo(declined)
    }

    @Test
    fun `with nothing known before, nothing is taken for saved by its absence alone`() {
        // The first read found an empty calendar: the one event there now is the reader's.
        val visit = timed(4, "2026-12-12T10:30", "2026-12-12T11:30")
        assertThat(WayBack.saved(listOf(visit), WayBack.known(emptyList()))).isEqualTo(visit)
        assertThat(WayBack.saved(emptyList(), WayBack.known(emptyList()))).isNull()
    }
}
