package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.NewYork
import com.callbackdev.tempo.core.domain.agenda.Rome
import com.callbackdev.tempo.core.domain.agenda.Utc
import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/**
 * The draft a text gives (PLANNING.md §4.8): which of its dates and times are the event's, and what
 * the reader is told or asked. Read on Thursday 3 December 2026, in Rome.
 */
class TextEventTest {
    // Rule 8: what there is and what is missing

    @Test
    fun `a text with nothing in it gives no draft`() {
        assertThat(TextEvent.read("", null, Today, Rome, NumericDateOrder.DAY_MONTH).drafts).isEmpty()
        assertThat(TextEvent.read(" \n\t ", null, Today, Rome, NumericDateOrder.DAY_MONTH).drafts).isEmpty()
    }

    @Test
    fun `a date and a time`() {
        val text = "Visita il 12/12 alle 10:30"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("12/12=2026-12-12")
        assertThat(draft.start?.said(text)).isEqualTo("10:30=10:30")
        assertThat(draft.end).isNull()
        assertThat(draft.length).isNull()
        assertThat(draft.allDay).isFalse()
        assertThat(draft.notes).isEmpty()
        assertThat(draft.title?.said(text)).isEqualTo("Visita=Visita")
        assertThat(draft.place).isNull()
    }

    @Test
    fun `a date and no time is a whole day`() {
        val draft = read("Visita il 12/12")
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(draft.start).isNull()
        assertThat(draft.allDay).isTrue()
        assertThat(draft.notes).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `a time and no date is asked its day`() {
        val draft = read("ci vediamo alle 10")
        assertThat(draft.date).isNull()
        assertThat(draft.start?.value).isEqualTo(LocalTime.of(10, 0))
        assertThat(draft.allDay).isFalse()
        assertThat(draft.notes).containsExactly(DraftNote.TimeWithoutDate)
    }

    @Test
    fun `neither a date nor a time is said, never guessed`() {
        val draft = read("ciao, come stai? ci sentiamo presto")
        assertThat(draft.date).isNull()
        assertThat(draft.start).isNull()
        assertThat(draft.dateAlternatives).isEmpty()
        assertThat(draft.notes).containsExactly(DraftNote.NoDate)
    }

    @Test
    fun `a range gives the end and a length its length`() {
        val range = "domani dalle 15 alle 16"
        assertThat(read(range).start?.said(range)).isEqualTo("15=15:00")
        assertThat(read(range).end?.said(range)).isEqualTo("16=16:00")
        assertThat(read(range).length).isNull()

        val length = "Riunione domani alle 15, durata 45 minuti"
        assertThat(read(length).end).isNull()
        assertThat(read(length).length?.said(length)).isEqualTo("45 minuti=PT45M")
        assertThat(read(length).length?.value).isEqualTo(Duration.ofMinutes(45))
    }

    // Rule 4: which date

    @Test
    fun `of several dates the earliest from today on, the others alternatives`() {
        val text = "il 14/12 oppure il 13/12"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("13/12=2026-12-13")
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("14/12=2026-12-14")
    }

    @Test
    fun `a date with its time beats one alone`() {
        val text = "Il 13/12 chiudiamo. La visita è il 14/12 alle 9"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("14/12=2026-12-14")
        assertThat(draft.start?.value).isEqualTo(LocalTime.of(9, 0))
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("13/12=2026-12-13")
    }

    @Test
    fun `a date after its label beats every other`() {
        val text = "Prenotata il 13/12 alle 10.\n📅 15/12/2026"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("15/12/2026=2026-12-15")
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("13/12=2026-12-13")
        // The time written beside the other date is that date's
        assertThat(draft.start).isNull()
    }

    @Test
    fun `a deadline's date gives way to any other`() {
        val text = "Disdire entro il 13/12 alle 12. Appuntamento il 15/12."
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("15/12=2026-12-15")
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("13/12=2026-12-13")
        assertThat(draft.start).isNull()
        assertThat(draft.notes).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `a deadline's date alone is still the text's date`() {
        val text = "Per disdire l'appuntamento del 12/12 alle 10:30 chiami lo 02 1234567"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("12/12=2026-12-12")
        assertThat(draft.start?.said(text)).isEqualTo("10:30=10:30")
    }

    @Test
    fun `a deadline's hour is not the event's`() {
        val draft = read("Appuntamento il 12/12. Disdire entro le ore 12 del giorno prima.")
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(draft.start).isNull()
        assertThat(draft.notes).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `a past date comes after the ones to come`() {
        val text = "Nato il 12/03/1985, visita il 12/12"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("12/12=2026-12-12")
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("12/03/1985=1985-03-12")
        assertThat(draft.notes).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `up to three other dates are alternatives, each once`() {
        val text = "15/12, 16/12, 17/12, il 16/12, 18/12, 19/12"
        val draft = read(text)
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(draft.dateAlternatives.map { it.value.dayOfMonth }).containsExactly(16, 17, 18).inOrder()
    }

    @Test
    fun `the time written apart from the date is still the event's`() {
        val text = "Giovedì 10 dicembre c'è la recita. Si comincia alle 18"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("Giovedì 10 dicembre=2026-12-10")
        assertThat(draft.start?.said(text)).isEqualTo("18=18:00")
    }

    @Test
    fun `a time after its label beats the others`() {
        val text = "Accettazione dalle 9:00. Visita il 12/12\n⏰ 10:30"
        assertThat(read(text).start?.said(text)).isEqualTo("10:30=10:30")
    }

    @Test
    fun `the time beside a date said in a sentence is not beaten by a labelled one elsewhere`() {
        val text = "La aspettiamo il 12/12 alle 10:30.\nOrario: 9-13"
        assertThat(read(text).start?.said(text)).isEqualTo("10:30=10:30")
        assertThat(read(text).end).isNull()
        // a template's date has the time its label says
        val template = "Data: 12/12/2026\nOrario: dalle 9 alle 10"
        assertThat(read(template).start?.said(template)).isEqualTo("9=09:00")
        val labelled = "📅 12/12/2026 alle 8\n⏰ 10:30"
        assertThat(read(labelled).start?.said(labelled)).isEqualTo("10:30=10:30")
    }

    @Test
    fun `figures that only look like a date or a time are not the event's`() {
        assertThat(read("Assistenza clienti 24/7").notes).containsExactly(DraftNote.NoDate)
        assertThat(read("arrivo tra 10/15 minuti").notes).containsExactly(DraftNote.NoDate)
        val round = read("Visita confermata per il 12/12/2026. Assistenza H24 al numero 800 123 123.")
        assertThat(round.date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(round.start).isNull()
        val table = "Tavolo confermato sabato 12/12 ore 20:00 - 4 persone"
        assertThat(read(table).start?.said(table)).isEqualTo("20:00=20:00")
        assertThat(read(table).end).isNull()
    }

    @Test
    fun `a day and the part of it are a whole day, the part told`() {
        val text = "ci vediamo il 12 di mattina"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("12=2026-12-12")
        assertThat(draft.start).isNull()
        assertThat(vagueTimes(text)).containsExactly("mattina")
        assertThat(draft.notes).contains(DraftNote.NoTime)
    }

    // Rules 2 and 3: the other readings

    @Test
    fun `the other reading of two figures is the first alternative, at the same place`() {
        val text = "il 3/4 o il 13/4"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("3/4=2027-04-03")
        assertThat(draft.dateAlternatives.map { it.said(text) })
            .containsExactly("3/4=2027-03-04", "13/4=2027-04-13").inOrder()

        val american = read("on 3/4", order = NumericDateOrder.MONTH_DAY)
        assertThat(american.date?.value).isEqualTo(LocalDate.of(2027, 3, 4))
        assertThat(american.dateAlternatives.map { it.value }).containsExactly(LocalDate.of(2027, 4, 3))
    }

    @Test
    fun `today is an alternative to its own weekday`() {
        val draft = read("ci vediamo giovedì")
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2026, 12, 10))
        assertThat(draft.dateAlternatives.map { it.value }).containsExactly(Today)
    }

    @Test
    fun `a weekday that disagrees with its date is told`() {
        val text = "giovedì 12 dicembre alle 10"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("giovedì 12 dicembre=2026-12-12")
        assertThat(draft.dateAlternatives.map { it.said(text) }).containsExactly("giovedì 12 dicembre=2026-12-10")
        assertThat(draft.notes).containsExactly(DraftNote.WeekdayMismatch(DayOfWeek.THURSDAY))
        assertThat(read("sabato 12 dicembre alle 10").notes).isEmpty()
    }

    // Rule 1: the past

    @Test
    fun `a date before today is said past`() {
        assertThat(read("il 2/12 alle 10").date?.value).isEqualTo(LocalDate.of(2026, 12, 2))
        assertThat(read("il 2/12 alle 10").notes).containsExactly(DraftNote.Past)
        assertThat(read("il 12/12/2025").notes).containsExactly(DraftNote.Past, DraftNote.NoTime)
        assertThat(read("oggi alle 10").notes).isEmpty()
    }

    // Rule 7: vague words

    @Test
    fun `a part of the day is shown as found, never turned into an hour`() {
        val text = "ci vediamo domani pomeriggio"
        val draft = read(text)
        assertThat(draft.date?.said(text)).isEqualTo("domani=2026-12-04")
        assertThat(draft.start).isNull()
        assertThat(vagueTimes(text)).containsExactly("pomeriggio")
        assertThat(draft.notes).contains(DraftNote.NoTime)
    }

    @Test
    fun `stasera is today with no hour, unless one comes with it`() {
        val alone = read("ci vediamo stasera")
        assertThat(alone.date?.value).isEqualTo(Today)
        assertThat(alone.start).isNull()
        assertThat(vagueTimes("ci vediamo stasera")).containsExactly("stasera")

        val timed = read("ci vediamo stasera alle 8")
        assertThat(timed.date?.value).isEqualTo(Today)
        assertThat(timed.start?.value).isEqualTo(LocalTime.of(20, 0))
        assertThat(timed.notes).isEmpty()

        assertThat(vagueTimes("see you tonight")).containsExactly("tonight")
        assertThat(read("tonight at 9").start?.value).isEqualTo(LocalTime.of(21, 0))
    }

    @Test
    fun `the part of the day beside the date is the one told`() {
        assertThat(vagueTimes("Buona sera! In mattinata la chiamo, ci vediamo sabato pomeriggio"))
            .containsExactly("pomeriggio")
        assertThat(vagueTimes("ci sentiamo nel pomeriggio")).containsExactly("pomeriggio")
        assertThat(read("ci sentiamo nel pomeriggio").notes).contains(DraftNote.NoDate)
    }

    @Test
    fun `a part of the day beside a time says nothing more`() {
        assertThat(read("Buon pomeriggio, la aspettiamo il 12/12 alle 10:30").notes).isEmpty()
        assertThat(read("nel pomeriggio del 12/12, alle 15").notes).isEmpty()
    }

    // Rule 9: the clocks

    @Test
    fun `a time the clocks skip that night is told`() {
        // In Rome the clocks go from 02:00 to 03:00 on 28 March 2027, and back on 31 October
        assertThat(read("il 28/03/2027 alle 02:30").notes).containsExactly(DraftNote.SkippedByClocks)
        assertThat(read("il 28/03/2027 alle 03:00").notes).isEmpty()
        assertThat(read("il 28/03/2027 alle 01:59").notes).isEmpty()
        assertThat(read("il 31/10/2027 alle 02:30").notes).isEmpty()
        assertThat(read("il 28/03/2027 alle 02:30", zone = Utc).notes).isEmpty()
        // New York's night is another: 14 March 2027
        assertThat(read("3/14/2027 at 2:30am", zone = NewYork, order = NumericDateOrder.MONTH_DAY).notes)
            .containsExactly(DraftNote.SkippedByClocks)
        assertThat(read("il 28/03/2027 dalle 01:30 alle 02:15").notes).containsExactly(DraftNote.SkippedByClocks)
    }

    // Rule 11: the text as received

    @Test
    fun `every span points into the text as received`() {
        val cases = mapOf(
            "l’11 dicembre alle 10:30" to ("11 dicembre" to "10:30"),
            "il 12${NBSP}dicembre alle${NARROW_NBSP}10:30" to ("12${NBSP}dicembre" to "10:30"),
            "*12/12* alle *10:30*" to ("12/12" to "10:30"),
            "_sabato 12 dicembre_ ~alle 9~ alle 10:30" to ("sabato 12 dicembre" to "9"),
            "```12/12 10:30```" to ("12/12" to "10:30"),
            "GIOVEDÌ 10 DICEMBRE ORE 10.30" to ("GIOVEDÌ 10 DICEMBRE" to "10.30"),
            // "ì" written as an "i" and a combining accent
            "giovedi$GRAVE 10 dicembre alle 10:30" to ("giovedi$GRAVE 10 dicembre" to "10:30"),
            "🗓️ 12/12/2026 ⏰ 10:30" to ("12/12/2026" to "10:30"),
            "👩🏽‍⚕️ visita il 12/12 alle 10:30 1️⃣" to ("12/12" to "10:30"),
            "${BYTE_ORDER_MARK}Domani, ore 10:30" to ("Domani" to "10:30"),
        )
        for ((text, expected) in cases) {
            val draft = read(text)
            assertThat(draft.date?.span?.of(text)).isEqualTo(expected.first)
            assertThat(draft.start?.span?.of(text)).isEqualTo(expected.second)
        }
    }

    @Test
    fun `the text is read up to its cap, and said cut past it`() {
        val filler = "parole ".repeat(TextEvent.MAX_LENGTH / 7 + 1)
        val late = read("$filler il 12/12 alle 10:30")
        assertThat(late.date).isNull()
        assertThat(late.notes).containsExactly(DraftNote.NoDate, DraftNote.Cut)

        val early = read("il 12/12 alle 10:30 $filler")
        assertThat(early.date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(early.notes).containsExactly(DraftNote.Cut)

        val exact = "il 12/12 ".padEnd(TextEvent.MAX_LENGTH, 'x')
        assertThat(read(exact).notes).containsExactly(DraftNote.NoTime)
    }

    @Test
    fun `the cap never cuts a word or a run of figures`() {
        // 4,000 characters end inside "12/12/2026": it is not read as the "12/12/20" before them
        val text = "x ".repeat(1_996) + "12/12/2026"
        assertThat(TextEvent.readLength(text)).isEqualTo(3_992)
        assertThat(read(text).date).isNull()
        assertThat(read(text).notes).containsExactly(DraftNote.Cut, DraftNote.NoDate)
        // where a space stands there, they are all read
        val spaced = "x ".repeat(2_000) + "12/12/2026"
        assertThat(TextEvent.readLength(spaced)).isEqualTo(TextEvent.MAX_LENGTH)
        assertThat(TextEvent.readLength("il 12/12")).isEqualTo(8)
        // a text with no space is cut at the cap, never inside a character of two halves
        assertThat(TextEvent.readLength("x".repeat(5_000))).isEqualTo(TextEvent.MAX_LENGTH)
        assertThat(
            TextEvent.readLength("x".repeat(TextEvent.MAX_LENGTH - 1) + "📅📅"),
        ).isEqualTo(TextEvent.MAX_LENGTH - 1)
    }

    @Test
    fun `the cap never cuts a character in two`() {
        // The 4,000th character is the first half of an emoji
        val text = "il 12/12 ".padEnd(TextEvent.MAX_LENGTH - 1, 'x') + "📅 13/12"
        assertThat(read(text).date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(read(text).notes).contains(DraftNote.Cut)
    }

    @Test
    fun `no text makes the reading fail, and every span is inside its text`() {
        val pieces = listOf(
            "12", "3", "30", "00", "2026", "/", "-", ".", ",", ":", "'", "°", "(", ")", "€",
            "#", "*", "\n", "il", "l'", "dal", "al",
            "alle", "ore", "h", "dalle", "tra", "le", "e", "mezza", "per", "un'", "ora", "minuti", "dicembre",
            "gio", "lunedì",
            "stasera", "domani", "pm", "am", "th", "at", "from", "to", "next", "Monday", "Tel", "Data", "n.",
            "📅", "⏰", "📞", "🕐", "📍", "🎉", "visita", "appuntamento", "con", "presso", "via", "in",
            "Studio", "Rossi",
            "Dott.", "ciao", "check", "up", "meeting", "room", "c/o", "Luogo:", "!", "…", "\"", "di",
            "http://x.it/1/2", "a@b.it", GRAVE, VARIATION_SELECTOR, HALF_AN_EMOJI,
        )
        val random = Random(11)
        repeat(4_000) {
            val text = buildString {
                repeat(1 + random.nextInt(14)) {
                    append(pieces[random.nextInt(pieces.size)])
                    if (random.nextBoolean()) append(' ')
                }
            }
            for (order in NumericDateOrder.entries) {
                for (draft in TextEvent.read(text, null, Today, Rome, order).drafts) {
                    val found = listOfNotNull(draft.date, draft.start, draft.end, draft.length, draft.place) +
                        draft.dateAlternatives
                    val vague = draft.notes.filterIsInstance<DraftNote.VagueTime>()
                    val spans = found.map { it.span } + vague.map { it.span } + listOfNotNull(draft.title?.span)
                    for (span in spans) {
                        assertThat(span.end).isAtMost(text.length)
                        assertThat(span.of(text)).isNotEmpty()
                    }
                }
            }
        }
    }

    // Rule 12: the time it takes

    @Test
    fun `four thousand characters of words and figures are read at once`() {
        val pieces = listOf(
            "12/12/2026 ", "alle 10:30 ", "800.123.123 ", "dalle 9 alle ", "giovedì ", "12.12.12.12.12 ", "tra le ",
            "1-2-3-4-5-6 ",
            "https://example.com/1/2/3 ", "((((((( ", "il 12 dicembre ", "per per per ", "📅 ",
            "e e e e ", "3/4/5/6/7 ", "\n",
        )
        val text = buildString {
            var i = 0
            while (length < TextEvent.MAX_LENGTH) append(pieces[i++ % pieces.size])
        }
        val worst = listOf(
            text,
            "1/".repeat(2_000),
            "alle ".repeat(800),
            "12 ".repeat(1_333),
            "a.".repeat(2_000),
            "((".repeat(2_000),
            "visita ".repeat(570),
            "visita il 12/12 alle 10 ".repeat(166),
            "presso ".repeat(570),
            "Studio ".repeat(570),
            "ciao ".repeat(800),
            "via di ".repeat(570),
            "📍 " + "parola, ".repeat(499),
            "x ".repeat(2_000),
            // one run with no space, cut into words by the chat apps' markup, by pictures, by quotes
            "a_".repeat(2_000),
            "a@".repeat(2_000),
            "😀".repeat(2_000),
            "'".repeat(4_000),
            "(a/".repeat(1_333),
            // figures asked what they count, and sentences asked which of them says when
            "1,".repeat(2_000),
            "domani alle 10 " + "1,".repeat(1_990),
            "10 lezioni ".repeat(363),
            "dopo cena ".repeat(400),
            "ciao. ".repeat(666),
            "sabato in palestra. ".repeat(200),
        )
        // Once for the classes to load, then the best of a few: a guard against a reading that
        // grows faster than its text, not a measure.
        worst.forEach { read(it) }
        for (case in worst) {
            val best = (1..5).minOf {
                val start = System.nanoTime()
                read(case)
                System.nanoTime() - start
            }
            assertThat(Duration.ofNanos(best).toMillis()).isLessThan(100)
        }
    }

    @Test
    fun `an evening's word as the title moves an hour from 7 to 11 to the evening`() {
        val starts = mapOf(
            "cena domani alle 8" to "8=20:00",
            "cena alle 8" to "8=20:00",
            "cena con Marco venerdì alle 8.30" to "8.30=20:30",
            "cena domani alle 11" to "11=23:00",
            "stasera cena alle 9" to "9=21:00",
            "aperitivo sabato alle 7" to "7=19:00",
            "aperitivo sabato alle 7.30" to "7.30=19:30",
            "dinner on Friday at 7" to "7=19:00",
            "Christmas dinner on Friday at 8:15" to "8:15=20:15",
        )
        for ((text, start) in starts) assertWithMessage(text).that(read(text).start?.said(text)).isEqualTo(start)
    }

    @Test
    fun `an evening's range ends after it starts`() {
        val ranges = mapOf(
            "cena domani dalle 8 alle 10" to "20:00-22:00",
            "dinner on Friday from 7 to 9" to "19:00-21:00",
            "cena sabato dalle 9 alle 2" to "21:00-02:00",
            "cena domani dalle 8 alle 22" to "20:00-22:00",
        )
        for ((text, range) in ranges) {
            val draft = read(text)
            assertWithMessage(text).that("${draft.start?.value}-${draft.end?.value}").isEqualTo(range)
        }
    }

    @Test
    fun `what the text itself settles stays in the morning, dinner or not`() {
        val starts = mapOf(
            "cena domani alle 08:00" to "08:00",
            "cena domani alle 8 di mattina" to "08:00",
            "cena domani alle 8 del mattino" to "08:00",
            "dinner on Friday at 8am" to "08:00",
            "dinner on Friday at 8 a.m." to "08:00",
            "domani mattina alle 8 cena" to "08:00",
            // an end the text settles says which half the start is in
            "cena domani dalle 8 alle 09:30" to "08:00",
        )
        for ((text, start) in starts) assertWithMessage(text).that("${read(text).start?.value}").isEqualTo(start)
    }

    @Test
    fun `an evening's word moves no other hour, and no other word moves one`() {
        val starts = mapOf(
            // noon is noon, the evening's hours are where they are, and 1 to 6 are rule 5's
            "cena domani alle 12" to "12:00",
            "cena domani alle 20" to "20:00",
            "cena domani alle 6" to "18:00",
            // a lunch, a meeting
            "pranzo domani alle 11" to "11:00",
            "lunch on Friday at 11" to "11:00",
            "riunione domani alle 8" to "08:00",
            "visita domani alle 9.30" to "09:30",
            // the title is the meeting: the dinner after it has no hour here
            "riunione domani alle 9, poi cena insieme" to "09:00",
        )
        for ((text, start) in starts) assertWithMessage(text).that("${read(text).start?.value}").isEqualTo(start)
    }

    @Test
    fun `an evening's word moves the hour said in its own sentence, and in Italian with a place after it`() {
        val starts = mapOf(
            // 08:00, the word taken for a verb
            "cena a casa mia venerdì alle 8" to "20:00",
            "aperitivo a casa di Luca sabato alle 7" to "19:00",
            "Cena a Milano sabato alle 8" to "20:00",
            "Sabato cena a casa mia alle 8" to "20:00",
            // 20:00, by a dinner of another sentence
            "Grazie per la cena di ieri! Ci vediamo lunedì alle 8 in ufficio." to "08:00",
            "Cena di classe rimandata. Ci vediamo lunedì alle 8 in ufficio." to "08:00",
            "Dinner was great. See you on Monday at 8 at the office." to "08:00",
        )
        for ((text, start) in starts) assertWithMessage(text).that("${read(text).start?.value}").isEqualTo(start)
    }

    @Test
    fun `an evening's word that names a moment moves the hour of its sentence still`() {
        val starts = mapOf(
            // the title is no dinner, and the hour is the evening's
            "Dopo cena ci vediamo alle 9 da me" to "21:00",
            "Prima di cena passo da te alle 7" to "19:00",
            "After dinner let's meet at 9 at my place" to "21:00",
            // of another sentence, it moves none
            "Ci sentiamo dopo cena. Ci vediamo lunedì alle 8 in ufficio." to "08:00",
            // and no other moment does
            "Dopo pranzo ci vediamo alle 9 da me" to "09:00",
        )
        for ((text, start) in starts) assertWithMessage(text).that("${read(text).start?.value}").isEqualTo(start)
    }

    /** The words of [text] its draft says are a part of the day and no hour. */
    private fun vagueTimes(text: String): List<String> =
        read(text).notes.filterIsInstance<DraftNote.VagueTime>().map { it.span.of(text) }

    private companion object {
        // Written by their code, so the source shows what a reader of it could not see.
        val NBSP = Char(0x00A0).toString()
        val NARROW_NBSP = Char(0x202F).toString()
        val GRAVE = Char(0x0300).toString()
        val BYTE_ORDER_MARK = Char(0xFEFF).toString()
        val VARIATION_SELECTOR = Char(0xFE0F).toString()
        val HALF_AN_EMOJI = Char(0xD83D).toString()
    }
}
