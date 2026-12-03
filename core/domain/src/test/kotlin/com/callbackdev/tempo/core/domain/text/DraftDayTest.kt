package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.AgendaBuilder
import com.callbackdev.tempo.core.domain.agenda.AgendaFilter
import com.callbackdev.tempo.core.domain.agenda.NewYork
import com.callbackdev.tempo.core.domain.agenda.Rome
import com.callbackdev.tempo.core.domain.agenda.allDay
import com.callbackdev.tempo.core.domain.agenda.at
import com.callbackdev.tempo.core.domain.agenda.calendar
import com.callbackdev.tempo.core.domain.agenda.timed
import com.callbackdev.tempo.core.model.AgendaDay
import com.callbackdev.tempo.core.model.AttendeeStatus
import com.callbackdev.tempo.core.model.Availability
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.EventInstance
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * What a draft's day already holds (PLANNING.md §6, §11 step 11.3). Every day here is built by
 * [AgendaBuilder.days], as the sheet builds it: the reader's choices count as they count on Today.
 */
class DraftDayTest {
    /** A Thursday morning; the drafts are for Saturday 12 Dec unless a test says otherwise. */
    private val now = at("2026-12-03T10:20")
    private val saturday = "2026-12-12"

    private val standup = timed(1, "2026-12-12T09:00", "2026-12-12T09:30", title = "Standup")
    private val meeting = timed(2, "2026-12-12T10:00", "2026-12-12T11:30", title = "Meeting")
    private val lunch = timed(3, "2026-12-12T13:00", "2026-12-12T14:00", title = "Lunch")

    private fun day(
        vararg events: EventInstance,
        on: String = saturday,
        now: Instant = this.now,
        zone: ZoneId = Rome,
        filter: AgendaFilter = AgendaFilter(),
        calendars: List<CalendarInfo> = listOf(calendar(1)),
    ): AgendaDay {
        val date = LocalDate.parse(on)
        return AgendaBuilder.days(events.toList(), calendars, filter, now, zone, date, date).single()
    }

    /** A draft with a time on [day]'s date, from [from] to [to] by the clock of [zone]. */
    private fun draft(
        day: AgendaDay,
        from: String,
        to: String?,
        now: Instant = this.now,
        zone: ZoneId = Rome,
    ): DraftDay? = DraftDay.of(
        begin = at("${day.date}T$from", zone),
        end = to?.let { at("${day.date}T$it", zone) },
        allDay = false,
        day = day,
        now = now,
        zone = zone,
    )

    /** A draft of the whole of [day]'s date, its instants as the provider would store them. */
    private fun whole(day: AgendaDay, now: Instant = this.now, zone: ZoneId = Rome): DraftDay? = DraftDay.of(
        begin = day.date.atStartOfDay(ZoneOffset.UTC).toInstant(),
        end = day.date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
        allDay = true,
        day = day,
        now = now,
        zone = zone,
    )

    @Test
    fun `a date with nothing on it is free`() {
        assertThat(draft(day(), "10:30", "11:30")).isEqualTo(DraftDay.Free())
        assertThat(whole(day())).isEqualTo(DraftDay.Free())
    }

    @Test
    fun `a date with all-day events alone is free, and they are said beside`() {
        val holidays = allDay(7, "2026-12-10", dates = 5, title = "Holidays")
        val birthday = allDay(8, saturday, title = "Anna's birthday")
        val day = day(holidays, birthday)

        val answer = draft(day, "10:30", "11:30")

        assertThat(answer).isInstanceOf(DraftDay.Free::class.java)
        assertThat(answer?.allDay?.map { it.event.title }).containsExactly("Holidays", "Anna's birthday").inOrder()
        assertThat(answer?.allDay?.first()?.dayNumber).isEqualTo(3)
        assertThat(whole(day)?.allDay).isEqualTo(day.allDay)
    }

    @Test
    fun `between two events, the draft fits from the one before to the one after`() {
        val answer = draft(day(standup, meeting, lunch), "12:00", "12:45")

        assertThat(answer).isEqualTo(DraftDay.Fits(previous = meeting, next = lunch))
        answer as DraftDay.Fits
        assertThat(answer.from).isEqualTo(at("2026-12-12T11:30"))
        assertThat(answer.until).isEqualTo(at("2026-12-12T13:00"))
    }

    @Test
    fun `before the day's first event, the draft is free until it`() {
        assertThat(
            draft(day(meeting, lunch), "08:00", "09:00"),
        ).isEqualTo(DraftDay.Fits(previous = null, next = meeting))
    }

    @Test
    fun `after the day's last event, the draft is free from its end`() {
        assertThat(
            draft(day(standup, meeting), "15:00", "16:00"),
        ).isEqualTo(DraftDay.Fits(previous = meeting, next = null))
    }

    @Test
    fun `a draft that ends where an event starts, or starts where one ends, fits`() {
        assertThat(
            draft(day(meeting, lunch), "11:30", "13:00"),
        ).isEqualTo(DraftDay.Fits(previous = meeting, next = lunch))
    }

    @Test
    fun `the event before is the one that frees the reader last`() {
        val long = timed(4, "2026-12-12T08:00", "2026-12-12T11:45", title = "Workshop")
        // The meeting starts later and ends earlier: the free time starts when the workshop ends.
        assertThat(draft(day(long, meeting), "12:00", "13:00")).isEqualTo(DraftDay.Fits(previous = long, next = null))
    }

    @Test
    fun `an event at the draft's time is an overlap`() {
        assertThat(draft(day(standup, meeting, lunch), "10:30", "11:00"))
            .isEqualTo(DraftDay.Overlaps(first = meeting, others = 0))
    }

    @Test
    fun `an overlap of a minute is an overlap`() {
        assertThat(draft(day(meeting), "11:29", "12:30")).isEqualTo(DraftDay.Overlaps(first = meeting, others = 0))
        assertThat(draft(day(meeting), "09:00", "10:01")).isEqualTo(DraftDay.Overlaps(first = meeting, others = 0))
    }

    @Test
    fun `the overlap with two names the first and counts the other`() {
        assertThat(draft(day(standup, meeting, lunch), "11:00", "13:30"))
            .isEqualTo(DraftDay.Overlaps(first = meeting, others = 1))
    }

    @Test
    fun `the overlap with five names the first to start and counts four`() {
        val five = (1..5L).map { timed(10 + it, "2026-12-12T${9 + it}:00", "2026-12-12T${9 + it}:45") }
        // Given out of order: the day's own order is the answer's.
        val answer = draft(day(*five.reversed().toTypedArray(), standup), "10:00", "15:00")

        assertThat(answer).isEqualTo(DraftDay.Overlaps(first = five.first(), others = 4))
    }

    @Test
    fun `a tentative event takes its time`() {
        val maybe = meeting.copy(availability = Availability.TENTATIVE)
        assertThat(draft(day(maybe), "10:30", "11:00")).isEqualTo(DraftDay.Overlaps(first = maybe, others = 0))
    }

    @Test
    fun `an event crossing midnight into the date is one of its events`() {
        val party = timed(5, "2026-12-11T23:00", "2026-12-12T01:30", title = "Party")
        val day = day(party, meeting)

        assertThat(draft(day, "01:00", "02:00")).isEqualTo(DraftDay.Overlaps(first = party, others = 0))
        assertThat(draft(day, "08:00", "09:00")).isEqualTo(DraftDay.Fits(previous = party, next = meeting))
    }

    @Test
    fun `an event that leaves the date at midnight is the one after`() {
        val late = timed(6, "2026-12-12T23:00", "2026-12-13T01:00", title = "Night train")
        assertThat(draft(day(late), "21:00", "22:00")).isEqualTo(DraftDay.Fits(previous = null, next = late))
        assertThat(draft(day(late), "22:30", "23:30")).isEqualTo(DraftDay.Overlaps(first = late, others = 0))
    }

    @Test
    fun `a draft with no end is an hour`() {
        val soon = timed(4, "2026-12-12T10:45", "2026-12-12T11:15")
        val after = timed(5, "2026-12-12T11:00", "2026-12-12T12:00")

        assertThat(draft(day(soon), "10:00", to = null)).isEqualTo(DraftDay.Overlaps(first = soon, others = 0))
        assertThat(draft(day(after), "10:00", to = null)).isEqualTo(DraftDay.Fits(previous = null, next = after))
    }

    @Test
    fun `an end that is not after the start is an hour too`() {
        val soon = timed(4, "2026-12-12T10:45", "2026-12-12T11:15")
        assertThat(draft(day(soon), "10:00", "10:00")).isEqualTo(DraftDay.Overlaps(first = soon, others = 0))
        assertThat(draft(day(soon), "10:00", "09:00")).isEqualTo(DraftDay.Overlaps(first = soon, others = 0))
    }

    @Test
    fun `an event that leaves the reader free takes no time, and the date is not empty`() {
        val match = meeting.copy(title = "The match", availability = Availability.FREE)
        // Not Free: the date has an event, and Today lists it.
        assertThat(draft(day(match), "10:30", "11:00")).isEqualTo(DraftDay.Fits(previous = null, next = null))
    }

    @Test
    fun `a declined invitation is not there, and shown it takes no time`() {
        val declined = meeting.copy(selfStatus = AttendeeStatus.DECLINED)

        assertThat(draft(day(declined), "10:30", "11:00")).isEqualTo(DraftDay.Free())
        assertThat(draft(day(declined, filter = AgendaFilter(showDeclined = true)), "10:30", "11:00"))
            .isEqualTo(DraftDay.Fits(previous = null, next = null))
    }

    @Test
    fun `an event of a calendar the reader hides is not there`() {
        val other = meeting.copy(calendarId = 2)
        val calendars = listOf(calendar(1), calendar(2))

        assertThat(draft(day(other, calendars = calendars), "10:30", "11:00"))
            .isEqualTo(DraftDay.Overlaps(first = other, others = 0))
        assertThat(
            draft(
                day(other, calendars = calendars, filter = AgendaFilter(hiddenCalendars = setOf(2))),
                "10:30",
                "11:00",
            ),
        ).isEqualTo(DraftDay.Free())
    }

    @Test
    fun `a moment takes no time`() {
        val pill = timed(4, "2026-12-12T10:45", "2026-12-12T10:45", title = "Pill")
        assertThat(draft(day(pill), "10:30", "11:00")).isEqualTo(DraftDay.Fits(previous = null, next = null))
    }

    @Test
    fun `a draft of the whole day says how many events the date holds, and the first`() {
        val holidays = allDay(7, "2026-12-10", dates = 5, title = "Holidays")
        val day = day(lunch, holidays, standup, meeting)

        val answer = whole(day)

        assertThat(answer).isEqualTo(DraftDay.Holds(count = 3, first = standup, allDay = day.allDay))
        assertThat(answer?.allDay?.single()?.event).isEqualTo(holidays)
    }

    @Test
    fun `a draft of the whole day counts the events that take no time too`() {
        val match = lunch.copy(title = "The match", availability = Availability.FREE)
        assertThat(whole(day(match))).isEqualTo(DraftDay.Holds(count = 1, first = match))
    }

    @Test
    fun `an all-day event is on its own date west of Greenwich, never the day before`() {
        val holiday = allDay(7, saturday, title = "Holiday")
        val nowThere = at("2026-12-03T10:20", NewYork)

        val friday = day(holiday, on = "2026-12-11", now = nowThere, zone = NewYork)
        val itsDate = day(holiday, on = saturday, now = nowThere, zone = NewYork)

        // In New York the event's UTC midnight is Friday at 19:00: it is still Saturday's alone.
        assertThat(draft(friday, "20:00", "21:00", nowThere, NewYork)).isEqualTo(DraftDay.Free())
        assertThat(draft(itsDate, "20:00", "21:00", nowThere, NewYork)?.allDay?.single()?.event).isEqualTo(holiday)
        assertThat(whole(itsDate, nowThere, NewYork)).isEqualTo(DraftDay.Free(allDay = itsDate.allDay))
    }

    @Test
    fun `an event with a time that covers the whole date is said beside`() {
        val conference = timed(9, "2026-12-11T09:00", "2026-12-13T17:00", title = "Conference")
        val day = day(conference)

        val answer = draft(day, "10:30", "11:00")

        assertThat(answer).isEqualTo(DraftDay.Free(allDay = day.allDay))
        assertThat(answer?.allDay?.single()?.dayNumber).isEqualTo(2)
    }

    @Test
    fun `a date before today has no answer`() {
        val yesterday = day(timed(4, "2026-12-02T10:00", "2026-12-02T11:00"), on = "2026-12-02")

        assertThat(draft(yesterday, "10:30", "11:00")).isNull()
        assertThat(whole(yesterday)).isNull()
    }

    @Test
    fun `today has its answer, even for a time already gone`() {
        val early = timed(4, "2026-12-03T09:00", "2026-12-03T09:30", title = "Early")
        val today = day(early, on = "2026-12-03")

        assertThat(draft(today, "09:15", "09:45")).isEqualTo(DraftDay.Overlaps(first = early, others = 0))
        assertThat(whole(today)).isEqualTo(DraftDay.Holds(count = 1, first = early))
    }

    @Test
    fun `today, an event already over is not where the free time starts`() {
        val early = timed(4, "2026-12-03T09:00", "2026-12-03T09:30", title = "Early")
        val underWay = timed(5, "2026-12-03T10:00", "2026-12-03T10:45", title = "Under way")
        val later = timed(6, "2026-12-03T13:00", "2026-12-03T14:00", title = "Later")

        assertThat(draft(day(early, later, on = "2026-12-03"), "11:00", "12:00"))
            .isEqualTo(DraftDay.Fits(previous = null, next = later))
        assertThat(draft(day(early, underWay, later, on = "2026-12-03"), "11:00", "12:00"))
            .isEqualTo(DraftDay.Fits(previous = underWay, next = later))
    }

    @Test
    fun `which date is today is the zone's to say`() {
        // 23:30 on Thursday in New York is Friday morning in Rome.
        val lateThere = at("2026-12-03T23:30", NewYork)

        val thursdayThere = day(on = "2026-12-03", now = lateThere, zone = NewYork)
        val thursdayHere = day(on = "2026-12-03", now = lateThere, zone = Rome)

        assertThat(whole(thursdayThere, lateThere, NewYork)).isEqualTo(DraftDay.Free())
        assertThat(whole(thursdayHere, lateThere, Rome)).isNull()
    }
}
