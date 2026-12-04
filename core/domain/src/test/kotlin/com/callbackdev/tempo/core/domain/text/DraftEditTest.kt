package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.NewYork
import com.callbackdev.tempo.core.domain.agenda.Rome
import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.TextSpan
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * A draft as the reader corrects it (PLANNING.md §11 step 11.4): every correction, the two moments
 * it comes to, what is still underlined and what is still said of it. Read on Thursday 3 Dec 2026.
 */
class DraftEditTest {
    private val booking =
        "Visita cardiologica il 12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3."

    private fun edit(text: String) = DraftEdit.of(read(text))

    private fun date(iso: String) = LocalDate.parse(iso)

    private fun time(iso: String) = LocalTime.parse(iso)

    private fun instant(local: String) = java.time.LocalDateTime.parse(local).atZone(Rome).toInstant()

    private fun DraftEdit.underlined(text: String) = marks().map { "${it.part}=${it.span.of(text)}" }

    /** A draft with a date and a start, both the reader's own. */
    private fun timed(on: String = "2026-12-12", from: String = "10:30") =
        DraftEdit(date = Chosen(date(on)), start = Chosen(time(from)))

    @Test
    fun `a draft starts as the text proposed it, every part where it was read`() {
        val draft = edit(booking)
        assertThat(draft.title?.value).isEqualTo("Visita cardiologica")
        assertThat(draft.date?.value).isEqualTo(date("2026-12-12"))
        assertThat(draft.start?.value).isEqualTo(time("10:30"))
        assertThat(draft.allDay).isFalse()
        assertThat(draft.underlined(booking)).containsExactly(
            "TITLE=Visita cardiologica",
            "DATE=12/12/2026",
            "START=10:30",
            "PLACE=Poliambulatorio San Luca, Via Roma 3",
        ).inOrder()
        assertThat(draft.notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `no end and no length leaves the end unsaid, and the door an hour`() {
        val draft = timed()
        assertThat(draft.times(Rome)).isEqualTo(DraftTimes(instant("2026-12-12T10:30"), null, allDay = false))
        assertThat(draft.endTime).isNull()
        val filled = draft.filled(null, Rome)
        assertThat(filled?.begin).isEqualTo(instant("2026-12-12T10:30"))
        assertThat(filled?.end).isEqualTo(instant("2026-12-12T11:30"))
        assertThat(filled?.allDay).isFalse()
    }

    @Test
    fun `an end is the same day's, and one before its start the next day's`() {
        val afternoon = timed(from = "15:00").withEnd(time("16:15"))
        assertThat(afternoon.times(Rome)?.end).isEqualTo(instant("2026-12-12T16:15"))
        val night = timed(from = "22:00").withEnd(time("02:00"))
        assertThat(night.times(Rome)?.end).isEqualTo(instant("2026-12-13T02:00"))
        assertThat(night.endTime).isEqualTo(time("02:00"))
    }

    @Test
    fun `an end at its start says nothing`() {
        assertThat(timed().withEnd(time("10:30")).times(Rome)?.end).isNull()
    }

    @Test
    fun `a length adds to the start`() {
        val draft = edit("Riunione il 12/12 alle 15 durata 45 minuti")
        assertThat(draft.length?.value).isEqualTo(Duration.ofMinutes(45))
        assertThat(draft.endTime).isEqualTo(time("15:45"))
        assertThat(draft.times(Rome)?.end).isEqualTo(instant("2026-12-12T15:45"))
        assertThat(draft.marks().map { it.part })
            .containsExactly(DraftPart.TITLE, DraftPart.DATE, DraftPart.START, DraftPart.LENGTH)
    }

    @Test
    fun `a whole day is given as the provider stores one, whatever the zone`() {
        val draft = DraftEdit(date = Chosen(date("2026-12-12")))
        val expected = DraftTimes(
            begin = Instant.parse("2026-12-12T00:00:00Z"),
            end = Instant.parse("2026-12-13T00:00:00Z"),
            allDay = true,
        )
        assertThat(draft.allDay).isTrue()
        assertThat(draft.times(Rome)).isEqualTo(expected)
        assertThat(draft.times(NewYork)).isEqualTo(expected)
        assertThat(draft.filled(null, NewYork)?.allDay).isTrue()
        assertThat(draft.filled(null, NewYork)?.end).isEqualTo(expected.end)
    }

    @Test
    fun `without a date there are no moments and nothing to hand over`() {
        val draft = DraftEdit(start = Chosen(time("10:30")))
        assertThat(draft.times(Rome)).isNull()
        assertThat(draft.filled("text", Rome)).isNull()
    }

    @Test
    fun `a start the clocks skip is the time they show in its place, and said`() {
        // Rome, the night of 28 March 2027: 02:00 to 03:00 is on no clock.
        val draft = timed(on = "2027-03-28", from = "02:30")
        assertThat(draft.times(Rome)?.begin).isEqualTo(Instant.parse("2027-03-28T01:30:00Z"))
        assertThat(draft.skipped(Rome)).isEqualTo(SkippedTime(written = time("02:30"), shown = time("03:30")))
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.SkippedByClocks)
        // In New York that night is like any other.
        assertThat(draft.skipped(NewYork)).isNull()
        assertThat(draft.notes(Today, NewYork)).isEmpty()
        // And the day before, in Rome too.
        assertThat(draft.withDate(date("2027-03-27")).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `an end the clocks skip is said too, on the day it falls`() {
        val evening = timed(on = "2027-03-27", from = "23:00").withEnd(time("02:30"))
        assertThat(evening.skipped(Rome)).isEqualTo(SkippedTime(written = time("02:30"), shown = time("03:30")))
        assertThat(evening.notes(Today, Rome)).containsExactly(DraftNote.SkippedByClocks)
        // A whole day has no time to skip.
        assertThat(evening.withWholeDay(true).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `a new start moves an end said as a time, and the event lasts what it lasted`() {
        val draft = edit("Riunione il 12/12 dalle 3 alle 4")
        assertThat(draft.start?.value).isEqualTo(time("15:00"))
        assertThat(draft.endTime).isEqualTo(time("16:00"))
        val morning = draft.withStart(time("09:30"))
        assertThat(morning.start).isEqualTo(Chosen(time("09:30")))
        assertThat(morning.end).isEqualTo(Chosen(time("10:30")))
        // Neither is what the text says any more: nothing of them is underlined.
        assertThat(morning.marks().map { it.part }).containsExactly(DraftPart.TITLE, DraftPart.DATE)
        // Past midnight the length holds.
        val night = timed(from = "22:00").withEnd(time("02:00")).withStart(time("23:00"))
        assertThat(night.endTime).isEqualTo(time("03:00"))
    }

    @Test
    fun `a new start keeps a length, and the same start changes nothing`() {
        val draft = edit("Riunione il 12/12 alle 15 durata 45 minuti")
        assertThat(draft.withStart(time("15:00"))).isEqualTo(draft)
        val later = draft.withStart(time("16:00"))
        assertThat(later.length).isEqualTo(draft.length)
        assertThat(later.endTime).isEqualTo(time("16:45"))
    }

    @Test
    fun `an end set by the reader speaks for the length`() {
        val draft = edit("Riunione il 12/12 alle 15 durata 45 minuti").withEnd(time("17:00"))
        assertThat(draft.length).isNull()
        assertThat(draft.endTime).isEqualTo(time("17:00"))
        assertThat(draft.marks().map { it.part }).containsExactly(DraftPart.TITLE, DraftPart.DATE, DraftPart.START)
        // Nothing ends without a start.
        val day = DraftEdit(date = Chosen(date("2026-12-12")))
        assertThat(day.withEnd(time("17:00"))).isEqualTo(day)
    }

    @Test
    fun `the whole day by the reader's word keeps the time for when the word is taken back`() {
        val draft = edit(booking)
        val whole = draft.withWholeDay(true)
        assertThat(whole.allDay).isTrue()
        assertThat(whole.times(Rome)?.allDay).isTrue()
        assertThat(whole.underlined(booking)).doesNotContain("START=10:30")
        // The reader chose it: there is no missing time to tell them of.
        assertThat(whole.notes(Today, Rome)).isEmpty()
        assertThat(whole.withWholeDay(false)).isEqualTo(draft)
        // A start set on a whole day is a time again.
        assertThat(whole.withStart(time("11:00")).allDay).isFalse()
    }

    @Test
    fun `a date and no time is a whole day, said until a time is added`() {
        val draft = edit("Visita il 12/12/2026")
        assertThat(draft.allDay).isTrue()
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.NoTime)
        assertThat(draft.withStart(time("09:00")).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `a part of the day in place of an hour is said as found`() {
        val text = "Visita domani pomeriggio"
        val draft = edit(text)
        val vague = draft.notes(Today, Rome).single() as DraftNote.VagueTime
        assertThat(vague.span.of(text)).isEqualTo("pomeriggio")
        assertThat(draft.withStart(time("15:00")).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `a past date is said until the reader moves it`() {
        val draft = edit("Visita il 1/12/2026 alle 10:30")
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.Past)
        assertThat(draft.withDate(date("2026-12-10")).notes(Today, Rome)).isEmpty()
        // Today is not past.
        assertThat(draft.withDate(Today).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `a weekday that is not the date's is said while the date is that one`() {
        val draft = edit("Visita giovedì 12 dicembre alle 10")
        assertThat(draft.date?.value).isEqualTo(date("2026-12-12"))
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.WeekdayMismatch(DayOfWeek.THURSDAY))
        // The text's other reading, the Thursday, is offered: taken, there is nothing to say.
        val thursday = draft.alternatives.indexOfFirst { it.value.dayOfWeek == DayOfWeek.THURSDAY }
        assertThat(thursday).isAtLeast(0)
        val chosen = draft.choose(thursday)
        assertThat(chosen.notes(Today, Rome)).isEmpty()
        // And the Saturday is offered in its place: taken back, it is said again.
        val back = chosen.alternatives.indexOfFirst { it.value == date("2026-12-12") }
        assertThat(
            chosen.choose(back).notes(Today, Rome),
        ).containsExactly(DraftNote.WeekdayMismatch(DayOfWeek.THURSDAY))
    }

    @Test
    fun `the text's cut is said whatever else is`() {
        val draft = DraftEdit(date = Chosen(date("2026-12-01")), cut = true)
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.Past, DraftNote.NoTime, DraftNote.Cut).inOrder()
        assertThat(DraftEdit(cut = true).notes(Today, Rome)).containsExactly(DraftNote.NoDate, DraftNote.Cut).inOrder()
    }

    @Test
    fun `no date is asked, with the time when there is one`() {
        assertThat(edit("Ci sentiamo presto").notes(Today, Rome)).containsExactly(DraftNote.NoDate)
        val time = edit("Riunione alle 10:30")
        assertThat(time.date).isNull()
        assertThat(time.notes(Today, Rome)).containsExactly(DraftNote.TimeWithoutDate)
        // The reader says the day: a proposal like any other.
        assertThat(time.withDate(Today.plusDays(1)).notes(Today, Rome)).isEmpty()
    }

    @Test
    fun `a date the reader picks is theirs, and the one read stays offered`() {
        val draft = edit(booking)
        assertThat(draft.withDate(date("2026-12-12"))).isEqualTo(draft)
        val moved = draft.withDate(date("2026-12-19"))
        assertThat(moved.date).isEqualTo(Chosen(date("2026-12-19")))
        assertThat(moved.underlined(booking)).doesNotContain("DATE=12/12/2026")
        assertThat(moved.alternatives.map { it.value }).containsExactly(date("2026-12-12"))
        // Moved again, the reader's own date is not offered back: it stands nowhere in the text.
        val again = moved.withDate(date("2026-12-20"))
        assertThat(again.alternatives.map { it.value }).containsExactly(date("2026-12-12"))
        // Picked in the calendar, the date read is the text's again.
        val back = again.withDate(date("2026-12-12"))
        assertThat(back.underlined(booking)).contains("DATE=12/12/2026")
        assertThat(back.alternatives).isEmpty()
    }

    @Test
    fun `an alternative chosen changes places with the date`() {
        val text = "Visita il 3/4 alle 10"
        val draft = edit(text)
        assertThat(draft.date?.value).isEqualTo(date("2027-04-03"))
        assertThat(draft.alternatives.map { it.value }).containsExactly(date("2027-03-04"))
        val other = draft.choose(0)
        assertThat(other.date?.value).isEqualTo(date("2027-03-04"))
        assertThat(other.underlined(text)).contains("DATE=3/4")
        assertThat(other.alternatives.map { it.value }).containsExactly(date("2027-04-03"))
        assertThat(other.choose(0)).isEqualTo(draft)
        // No such alternative: nothing changes.
        assertThat(draft.choose(3)).isEqualTo(draft)
    }

    @Test
    fun `the dates offered stay few`() {
        val spans = (0 until 6).map { Found(date("2026-12-10").plusDays(it.toLong()), TextSpan(it, it + 1)) }
        val draft = DraftEdit(date = Chosen(date("2026-12-09"), TextSpan(10, 11)), alternatives = spans.take(4))
        assertThat(draft.withDate(date("2027-01-01")).alternatives).hasSize(DraftEdit.OFFERED)
    }

    @Test
    fun `not this date gives way to the next one offered, or to none`() {
        val draft = edit("Visita il 3/4 alle 10")
        val next = draft.without(DraftPart.DATE)
        assertThat(next.date?.value).isEqualTo(date("2027-03-04"))
        assertThat(next.alternatives).isEmpty()
        val none = next.without(DraftPart.DATE)
        assertThat(none.date).isNull()
        assertThat(none.notes(Today, Rome)).containsExactly(DraftNote.TimeWithoutDate)
    }

    @Test
    fun `not this start leaves a whole day, with nothing to end`() {
        val draft = edit("Riunione il 12/12 dalle 15 alle 16").without(DraftPart.START)
        assertThat(draft.start).isNull()
        assertThat(draft.end).isNull()
        assertThat(draft.allDay).isTrue()
        assertThat(draft.notes(Today, Rome)).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `not this end, length, place or title drops that part alone`() {
        val range = edit("Riunione il 12/12 dalle 15 alle 16")
        assertThat(range.without(DraftPart.END)).isEqualTo(range.copy(end = null))
        val length = edit("Riunione il 12/12 alle 15 durata 45 minuti")
        assertThat(length.without(DraftPart.LENGTH).endTime).isNull()
        val draft = edit(booking)
        assertThat(draft.without(DraftPart.PLACE)).isEqualTo(draft.copy(place = null))
        assertThat(draft.without(DraftPart.TITLE)).isEqualTo(draft.copy(title = null))
    }

    @Test
    fun `a title and a place written by the reader are theirs`() {
        val draft = edit(booking)
        assertThat(draft.withTitle("Visita cardiologica")).isEqualTo(draft)
        val titled = draft.withTitle("Cardiologo")
        assertThat(titled.title).isEqualTo(Chosen("Cardiologo"))
        assertThat(titled.underlined(booking)).doesNotContain("TITLE=Visita cardiologica")
        assertThat(draft.withTitle("  ").title).isNull()
        assertThat(draft.withPlace("Via Verdi 9").place).isEqualTo(Chosen("Via Verdi 9"))
        assertThat(draft.withPlace("").place).isNull()
        assertThat(draft.withPlace("Poliambulatorio San Luca, Via Roma 3")).isEqualTo(draft)
    }

    @Test
    fun `words read as two parts are underlined once`() {
        val draft = DraftEdit(
            title = Chosen("Appuntamento · Studio Rossi", TextSpan(7, 19)),
            date = Chosen(date("2026-12-12"), TextSpan(23, 28)),
            place = Chosen("Studio Rossi", TextSpan(7, 19)),
        )
        assertThat(draft.marks()).containsExactly(
            DraftMark(DraftPart.PLACE, TextSpan(7, 19)),
            DraftMark(DraftPart.DATE, TextSpan(23, 28)),
        ).inOrder()
    }

    @Test
    fun `the event handed over has the reader's words, trimmed, and the text when it is attached`() {
        val draft = edit(booking).withTitle("  Cardiologo ").withPlace(" ")
        val filled = draft.filled(booking, Rome)
        assertThat(filled?.title).isEqualTo("Cardiologo")
        assertThat(filled?.place).isNull()
        assertThat(filled?.description).isEqualTo(booking)
        assertThat(draft.filled(null, Rome)?.description).isNull()
        assertThat(draft.without(DraftPart.TITLE).filled(null, Rome)?.title).isNull()
    }
}
