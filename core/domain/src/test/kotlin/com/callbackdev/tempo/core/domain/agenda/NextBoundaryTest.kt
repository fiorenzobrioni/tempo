package com.callbackdev.tempo.core.domain.agenda

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class NextBoundaryTest {
    @Test
    fun `the next start or end, whichever is first`() {
        val running = timed(1, "2026-10-07T09:30", "2026-10-07T10:30")
        val later = timed(2, "2026-10-07T10:15", "2026-10-07T11:00")
        val result = agenda(running, later, now = at("2026-10-07T10:00"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-10-07T10:15"))
    }

    @Test
    fun `with nothing left today, the next midnight`() {
        val tomorrow = timed(1, "2026-10-08T09:00", "2026-10-08T10:00")
        val result = agenda(tomorrow, now = at("2026-10-07T23:59"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-10-08T00:00"))
    }

    @Test
    fun `the end of a long event under way counts`() {
        val conference = timed(1, "2026-10-06T09:00", "2026-10-07T17:00")
        val result = agenda(conference, now = at("2026-10-07T16:00"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-10-07T17:00"))
    }

    @Test
    fun `a moment exactly now is not a boundary any more`() {
        val result = agenda(timed(1, "2026-10-07T10:00", "2026-10-07T11:00"), now = at("2026-10-07T10:00"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-10-07T11:00"))
    }

    @Test
    fun `with the dial on a home screen, an event of today coming onto its face is a boundary`() {
        // At 08:00 the face shows until 19:30: the 20:00 dinner comes onto it at 08:30, not at 20:00.
        val dinner = timed(1, "2026-10-07T20:00", "2026-10-07T21:00")
        val result = agenda(dinner, now = at("2026-10-07T08:00"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-10-07T20:00"))
        assertThat(NextBoundary.after(result, Rome, dial = true)).isEqualTo(at("2026-10-07T08:31"))
    }

    @Test
    fun `tomorrow's event never comes onto the face, so it wakes no evening card`() {
        val tomorrow = timed(1, "2026-10-08T08:00", "2026-10-08T09:00")
        val result = agenda(tomorrow, now = at("2026-10-07T20:00"))
        assertThat(NextBoundary.after(result, Rome, dial = true)).isEqualTo(at("2026-10-08T00:00"))
    }

    @Test
    fun `an event already on the face adds no boundary`() {
        val running = timed(1, "2026-10-07T09:30", "2026-10-07T10:30")
        val later = timed(2, "2026-10-07T13:00", "2026-10-07T14:00")
        val result = agenda(running, later, now = at("2026-10-07T10:00"))
        assertThat(NextBoundary.after(result, Rome, dial = true)).isEqualTo(at("2026-10-07T10:30"))
    }

    @Test
    fun `the face is the wall clock, the night the clocks go back too`() {
        // 13:00 on 25 October is 12 h 29 min of real time after 01:31, and 11 h 29 min on the
        // face: it comes onto the face at 01:31, the hour before the clocks repeat theirs.
        val lunch = timed(1, "2026-10-25T13:00", "2026-10-25T14:00")
        val result = agenda(lunch, now = at("2026-10-25T00:00"))
        assertThat(NextBoundary.after(result, Rome, dial = true)).isEqualTo(at("2026-10-25T01:31"))
    }

    @Test
    fun `the midnight after a 23-hour date`() {
        val result = agenda(now = at("2026-03-29T12:00"))
        assertThat(NextBoundary.after(result, Rome)).isEqualTo(at("2026-03-30T00:00"))
    }

    @Test
    fun `with no agenda, the phone's next midnight, never the one that is now`() {
        assertThat(NextBoundary.midnight(at("2026-10-07T23:59"), Rome)).isEqualTo(at("2026-10-08T00:00"))
        assertThat(NextBoundary.midnight(at("2026-10-08T00:00"), Rome)).isEqualTo(at("2026-10-09T00:00"))
        assertThat(NextBoundary.midnight(at("2026-10-25T00:30"), Rome)).isEqualTo(at("2026-10-26T00:00"))
    }

    @Test
    fun `where the clocks skip midnight, the day's first moment`() {
        // Beirut goes to summer time at 00:00: 29 March 2026 begins at 01:00.
        val beirut = ZoneId.of("Asia/Beirut")
        val first = LocalDate.of(2026, 3, 29).atStartOfDay(beirut)
        assertThat(first.hour).isEqualTo(1)
        assertThat(NextBoundary.midnight(first.minusHours(2).toInstant(), beirut)).isEqualTo(first.toInstant())
    }
}
