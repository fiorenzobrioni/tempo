package com.callbackdev.tempo.core.domain.text

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * The reader's corrections kept apart from the reading and weighed against each new one (PLANNING.md
 * §11 step 12.1; ADR 0007, decision 3): for a text that does not change, exactly what the sheet's
 * gestures gave one by one; for a text the reader goes on writing, the last word is theirs, part by
 * part. Each case is named for what the reader did. Read on Thursday 3 Dec 2026: "domani" is Friday
 * 4 December.
 */
class DraftCorrectionTest {
    private fun reading(text: String) = DraftEdit.of(read(text))

    private fun corrected(text: String) = CorrectedDraft(reading(text))

    /** The draft the reader sees once they have written [text]: their corrections weighed against it. */
    private fun CorrectedDraft.written(text: String) = again(reading(text))

    private fun date(iso: String) = LocalDate.parse(iso)

    private fun time(iso: String) = LocalTime.parse(iso)

    private fun DraftEdit.underlined(text: String) = marks().map { "${it.part}=${it.span.of(text)}" }

    private val friday = date("2026-12-04")

    // A text that does not change: the gestures, kept, give what they gave.

    @Test
    fun `the sheet's gestures kept apart give the draft the gestures gave, and again the same`() {
        val texts = listOf(
            "Visita cardiologica il 12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3.",
            "Riunione domani dalle 10 alle 11",
            "Riunione domani alle 10 per un'ora",
            "Riunione il 15/12, oppure il 18/12",
            // Also the 12th of October, the first of its alternatives (§4.8, rule 2).
            "Riunione il 10/12, oppure il 14/12",
            "cena domani",
        )
        val gestures: List<Pair<String, (CorrectedDraft) -> CorrectedDraft>> = listOf(
            "a start, then an end" to { it.withStart(time("10:30")).withEnd(time("12:00")) },
            "an end, then a start" to { it.withEnd(time("12:00")).withStart(time("09:00")) },
            "a start moved twice" to { it.withStart(time("11:00")).withStart(time("10:00")) },
            "a date picked, then an alternative" to { it.withDate(date("2026-12-20")).choose(0) },
            "an alternative, then another" to { it.choose(0).choose(0) },
            "the date refused" to { it.without(DraftPart.DATE) },
            "the start refused, then set" to { it.without(DraftPart.START).withStart(time("18:00")) },
            "the whole day, and back" to { it.withWholeDay(true).withWholeDay(false) },
            "the title typed back to what it was" to { it.withTitle("Visit").withTitle("Visita cardiologica") },
            "the place cleared" to { it.withPlace("") },
        )
        val direct: Map<String, (DraftEdit) -> DraftEdit> = mapOf(
            "a start, then an end" to { it.withStart(time("10:30")).withEnd(time("12:00")) },
            "an end, then a start" to { it.withEnd(time("12:00")).withStart(time("09:00")) },
            "a start moved twice" to { it.withStart(time("11:00")).withStart(time("10:00")) },
            "a date picked, then an alternative" to { it.withDate(date("2026-12-20")).choose(0) },
            "an alternative, then another" to { it.choose(0).choose(0) },
            "the date refused" to { it.without(DraftPart.DATE) },
            "the start refused, then set" to { it.without(DraftPart.START).withStart(time("18:00")) },
            "the whole day, and back" to { it.withWholeDay(true).withWholeDay(false) },
            "the title typed back to what it was" to { it.withTitle("Visit").withTitle("Visita cardiologica") },
            "the place cleared" to { it.withPlace("") },
        )
        for (text in texts) {
            for ((name, gesture) in gestures) {
                val kept = gesture(corrected(text))
                val expected = checkNotNull(direct[name])(reading(text))
                assertWithMessage("$name, on «$text»").that(kept.draft).isEqualTo(expected)
                assertWithMessage("$name, on «$text» read again").that(kept.written(text).draft).isEqualTo(expected)
            }
        }
    }

    // A text the reader goes on writing.

    @Test
    fun `a start corrected stays while other words are written`() {
        val draft = corrected("cena domani alle 20").withStart(time("20:30"))
            .written("cena domani alle 20 in via Roma 3").draft
        assertThat(draft.start?.value).isEqualTo(time("20:30"))
        assertThat(draft.place?.value).isEqualTo("via Roma 3")
        assertThat(draft.date?.value).isEqualTo(friday)
    }

    @Test
    fun `a start corrected gives way to a time written anew, which is underlined`() {
        val text = "cena domani alle 21"
        val again = corrected("cena domani alle 20").withStart(time("20:30")).written(text)
        assertThat(again.draft.start?.value).isEqualTo(time("21:00"))
        assertThat(again.draft.underlined(text)).contains("START=21")
        assertThat(again.corrections).isEmpty()
    }

    @Test
    fun `the same time written another way is no new word`() {
        val draft = corrected("cena domani alle 20").withStart(time("20:30")).written("cena domani alle ore 20").draft
        assertThat(draft.start?.value).isEqualTo(time("20:30"))
        assertThat(draft.start?.span).isNull()
    }

    @Test
    fun `a start set as a value moves no end written after it`() {
        val draft = corrected("cena domani alle 20").withStart(time("20:30"))
            .written("cena domani dalle 20 alle 22").draft
        assertThat(draft.start?.value).isEqualTo(time("20:30"))
        assertThat(draft.endTime).isEqualTo(time("22:00"))
    }

    @Test
    fun `the end a moved start carried gives way to an end written anew`() {
        val moved = corrected("cena domani dalle 20 alle 22").withStart(time("20:30"))
        assertThat(moved.draft.endTime).isEqualTo(time("22:30"))
        val draft = moved.written("cena domani dalle 20 alle 23").draft
        assertThat(draft.start?.value).isEqualTo(time("20:30"))
        assertThat(draft.endTime).isEqualTo(time("23:00"))
    }

    @Test
    fun `an end set keeps its length when the words start the event at another time`() {
        val ended = corrected("cena domani alle 20").withEnd(time("22:00"))
        assertThat(ended.written("cena domani alle 20 da Luca").draft.endTime).isEqualTo(time("22:00"))
        val later = ended.written("cena domani alle 23").draft
        assertThat(later.start?.value).isEqualTo(time("23:00"))
        assertThat(later.endTime).isEqualTo(time("01:00"))
        val times = checkNotNull(later.times(ZoneId.of("Europe/Rome")))
        assertThat(Duration.between(times.begin, times.end)).isEqualTo(Duration.ofHours(2))
        assertThat(ended.written("cena domani alle 18").draft.endTime).isEqualTo(time("20:00"))
    }

    @Test
    fun `an end set over a corrected start keeps its length when the words start the event anew`() {
        val ended = corrected("cena domani").withStart(time("20:30")).withEnd(time("22:00"))
        val draft = ended.written("cena domani alle 21").draft
        assertThat(draft.start?.value).isEqualTo(time("21:00"))
        assertThat(draft.endTime).isEqualTo(time("22:30"))
    }

    @Test
    fun `the end a moved start carried goes with that start when the words start the event anew`() {
        val moved = corrected("cena domani dalle 20 alle 22").withStart(time("20:30"))
        assertThat(moved.written("cena domani dalle 20 alle 22 da Luca").draft.endTime).isEqualTo(time("22:30"))
        val draft = moved.written("cena domani dalle 19 alle 22").draft
        assertThat(draft.start?.value).isEqualTo(time("19:00"))
        assertThat(draft.endTime).isEqualTo(time("22:00"))
    }

    @Test
    fun `an end set, then a start moved, keeps the end's length over a start written anew`() {
        val both = corrected("cena domani alle 20").withEnd(time("22:00")).withStart(time("21:00"))
        assertThat(both.draft.endTime).isEqualTo(time("23:00"))
        val draft = both.written("cena domani alle 19").draft
        assertThat(draft.start?.value).isEqualTo(time("19:00"))
        assertThat(draft.endTime).isEqualTo(time("21:00"))
    }

    @Test
    fun `a time added where the text had none stays until the text says one`() {
        val added = corrected("cena domani").withStart(time("20:30"))
        val kept = added.written("cena domani con Luca")
        assertThat(kept.draft.start?.value).isEqualTo(time("20:30"))
        assertThat(kept.draft.allDay).isFalse()
        val written = kept.written("cena domani con Luca alle 21").draft
        assertThat(written.start?.value).isEqualTo(time("21:00"))
    }

    @Test
    fun `the whole day over a time gives way to a time written anew`() {
        val whole = corrected("cena domani alle 20").withWholeDay(true)
        assertThat(whole.written("cena domani alle 20 da Luca").draft.allDay).isTrue()
        val draft = whole.written("cena domani alle 21").draft
        assertThat(draft.allDay).isFalse()
        assertThat(draft.start?.value).isEqualTo(time("21:00"))
    }

    @Test
    fun `a date picked among the alternatives gives way to the text's date written anew`() {
        val picked = corrected("Riunione il 15/12, oppure il 18/12").choose(0)
        assertThat(picked.draft.date?.value).isEqualTo(date("2026-12-18"))
        assertThat(picked.written("Riunione il 15/12, oppure il 18/12 in sala").draft.date?.value)
            .isEqualTo(date("2026-12-18"))
        val draft = picked.written("Riunione il 16/12, oppure il 18/12").draft
        assertThat(draft.date?.value).isEqualTo(date("2026-12-16"))
        assertThat(draft.alternatives.map { it.value }).containsExactly(date("2026-12-18"))
    }

    @Test
    fun `a date chosen in the picker over none stays until the text says one`() {
        val chosen = corrected("cena alle 20").withDate(friday)
        assertThat(chosen.written("cena con Luca alle 20").draft.date?.value).isEqualTo(friday)
        assertThat(chosen.written("cena sabato alle 20").draft.date?.value).isEqualTo(date("2026-12-05"))
    }

    @Test
    fun `the title and the place the reader wrote stay whatever the words say`() {
        val draft = corrected("Visita cardiologica domani alle 10 presso Ospedale San Luca")
            .withTitle("Cardiologo")
            .withPlace("San Luca")
            .written("Visita oculistica domani alle 10 presso Ospedale Niguarda")
            .draft
        assertThat(draft.title?.value).isEqualTo("Cardiologo")
        assertThat(draft.place?.value).isEqualTo("San Luca")
    }

    @Test
    fun `an end corrected over a length gives way to a length written anew`() {
        val ended = corrected("Riunione domani alle 10 per un'ora").withEnd(time("12:00"))
        assertThat(ended.written("Riunione domani alle 10 per un'ora in sala").draft.endTime).isEqualTo(time("12:00"))
        val draft = ended.written("Riunione domani alle 10 per due ore").draft
        assertThat(draft.length?.value).isEqualTo(Duration.ofHours(2))
        assertThat(draft.endTime).isEqualTo(time("12:00"))
        assertThat(draft.end).isNull()
    }

    @Test
    fun `a part refused gives way to the same part written anew`() {
        val refused = corrected("Riunione il 15/12, oppure il 18/12").without(DraftPart.DATE)
        assertThat(refused.draft.date?.value).isEqualTo(date("2026-12-18"))
        assertThat(refused.written("Riunione il 15/12, oppure il 18/12").draft.date?.value)
            .isEqualTo(date("2026-12-18"))
        assertThat(refused.written("Riunione il 16/12, oppure il 18/12").draft.date?.value)
            .isEqualTo(date("2026-12-16"))
    }

    @Test
    fun `a correction dropped does not come back with the words it answered`() {
        val corrected = corrected("cena domani alle 20").withStart(time("20:30"))
        val back = corrected.written("cena domani alle 21").written("cena domani alle 20").draft
        assertThat(back.start?.value).isEqualTo(time("20:00"))
    }

    @Test
    fun `an end with no start to end is no correction`() {
        val draft = corrected("cena domani")
        assertThat(draft.withEnd(time("22:00"))).isEqualTo(draft)
    }

    // A text of several appointments: a correction follows its appointment (§15, 4 Dec 2026).

    private val twoVisits = "First visit on 15/1 at 9, check-up on 22/1 at 9. Both at Elm Road Surgery."
    private val checkUp = "Check-up on 22/1 at 9. Both at Elm Road Surgery."

    private fun appointments(text: String): List<DraftEdit> = drafts(text).map(DraftEdit::of)

    private fun List<CorrectedDraft>.correcting(n: Int, gesture: (CorrectedDraft) -> CorrectedDraft) =
        mapIndexed { i, draft -> if (i == n) gesture(draft) else draft }

    @Test
    fun `the first of two appointments deleted, the second keeps its corrections and stays on screen`() {
        val two = appointments(twoVisits).map(::CorrectedDraft)
        assertThat(two).hasSize(2)
        val corrected = two
            .correcting(0) { it.withTitle("Dr Rossi") }
            .correcting(1) { it.withTitle("Check-up, fasting").withStart(time("09:30")) }
        val again = corrected.reread(appointments(checkUp), which = 1)
        assertThat(again.drafts).hasSize(1)
        assertThat(again.which).isEqualTo(0)
        val left = again.drafts.single().draft
        assertThat(left.date?.value).isEqualTo(date("2027-01-22"))
        assertThat(left.title?.value).isEqualTo("Check-up, fasting")
        assertThat(left.start?.value).isEqualTo(time("09:30"))
    }

    @Test
    fun `an appointment written before the one corrected leaves the correction with it`() {
        val one = listOf(CorrectedDraft(appointments(checkUp).single())).correcting(0) { it.withStart(time("09:30")) }
        val again = one.reread(appointments(twoVisits), which = 0)
        assertThat(again.drafts).hasSize(2)
        assertThat(again.which).isEqualTo(1)
        assertThat(again.drafts[0].corrections).isEmpty()
        assertThat(again.drafts[1].draft.start?.value).isEqualTo(time("09:30"))
    }

    @Test
    fun `an appointment that continues none of the last reading starts with no correction`() {
        val corrected = appointments(twoVisits).map(::CorrectedDraft).correcting(1) {
            it.withTitle("Check-up, fasting")
        }
        val again = corrected.reread(appointments("Check-up on 23/1 at 9."), which = 1)
        assertThat(again.which).isEqualTo(0)
        assertThat(again.drafts.single().corrections).isEmpty()
    }

    @Test
    fun `as many appointments as before, each continues the one in its place, its date written anew`() {
        val corrected = appointments(twoVisits).map(::CorrectedDraft).correcting(1) { it.withStart(time("09:30")) }
        val again = corrected.reread(appointments(twoVisits.replace("22/1", "23/1")), which = 1)
        assertThat(again.which).isEqualTo(1)
        assertThat(again.drafts[1].draft.date?.value).isEqualTo(date("2027-01-23"))
        assertThat(again.drafts[1].draft.start?.value).isEqualTo(time("09:30"))
        assertThat(again.drafts[0].corrections).isEmpty()
    }
}
