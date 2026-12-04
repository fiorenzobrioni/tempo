package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.EventDraft
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/**
 * More than one appointment in a text (PLANNING.md §4.8, rule 16): a draft for each date that has
 * its own time and its own title, in the text's order. Read on Thursday 3 December 2026.
 */
class TextSeveralTest {
    @Test
    fun `two appointments, each with its date, its time and its title`() {
        val text = "prima visita il 15/1 alle 9, controllo il 22/1 alle 9.30"
        val drafts = drafts(text)
        assertThat(drafts.map { it.summary(text) }).containsExactly(
            "Prima visita | 15/1=2027-01-15 | 9=09:00",
            "Controllo | 22/1=2027-01-22 | 9.30=09:30",
        ).inOrder()
        assertThat(drafts.map { it.title?.span?.of(text) }).containsExactly("prima visita", "controllo").inOrder()
        assertThat(drafts.flatMap { it.notes }).isEmpty()
        assertThat(drafts.flatMap { it.dateAlternatives }).isEmpty()
    }

    @Test
    fun `three appointments, a line each`() {
        val text = "Le sue prenotazioni:\n" +
            "Visita oculistica 10/12 ore 9:00\n" +
            "Prelievo 11/12 ore 7:30\n" +
            "Ecografia addominale 14/12 dalle 15:00 alle 15:30"
        assertThat(drafts(text).map { it.summary(text) }).containsExactly(
            "Visita oculistica | 10/12=2026-12-10 | 9:00=09:00",
            "Prelievo | 11/12=2026-12-11 | 7:30=07:30",
            "Ecografia addominale | 14/12=2026-12-14 | 15:00=15:00",
        ).inOrder()
        assertThat(drafts(text).last().end?.said(text)).isEqualTo("15:30=15:30")
    }

    @Test
    fun `the title said after the date is its own too`() {
        val text = "Il 15/1 alle 9 la prima visita, il 22/1 alle 9 il controllo"
        assertThat(drafts(text).map { it.title?.value }).containsExactly("Prima visita", "Controllo").inOrder()
    }

    @Test
    fun `in English`() {
        val text = "Your dental check-up is on 10 December at 9am and your eye test on 14 December at 3pm."
        assertThat(drafts(text).map { it.summary(text) }).containsExactly(
            "Dental check-up | 10 December=2026-12-10 | 9am=09:00",
            "Eye test | 14 December=2026-12-14 | 3pm=15:00",
        ).inOrder()
    }

    @Test
    fun `a date with no title of its own stays an alternative of the draft before it`() {
        val text = "visita il 15/1 alle 9 oppure il 17/1 alle 10, controllo il 22/1 alle 9"
        val drafts = drafts(text)
        assertThat(drafts.map { it.title?.value }).containsExactly("Visita", "Controllo").inOrder()
        assertThat(drafts[0].dateAlternatives.map { it.said(text) }).containsExactly("17/1=2027-01-17")
        assertThat(drafts[1].dateAlternatives).isEmpty()
    }

    @Test
    fun `one appointment and another date are one draft, as ever`() {
        val text = "visita il 15/1 alle 9 oppure il 17/1 alle 10"
        val draft = drafts(text).single()
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2027, 1, 15))
        assertThat(draft.dateAlternatives.map { it.value }).containsExactly(LocalDate.of(2027, 1, 17))
    }

    @Test
    fun `a date with no time of its own is no appointment`() {
        val text = "visita il 15/1 alle 9, controllo il 22/1"
        val draft = drafts(text).single()
        assertThat(draft.title?.value).isEqualTo("Visita")
        assertThat(draft.dateAlternatives.map { it.value }).containsExactly(LocalDate.of(2027, 1, 22))
    }

    @Test
    fun `a deadline is no appointment`() {
        val text = "Visita il 12/12 alle 10. Per disdire la visita chiamare entro il 10/12 alle 12."
        val draft = drafts(text).single()
        assertThat(draft.date?.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(draft.dateAlternatives.map { it.value }).containsExactly(LocalDate.of(2026, 12, 10))
    }

    @Test
    fun `an appointment said twice is one`() {
        val text = "Visita il 12/12 alle 10. Le ricordiamo di portare la tessera alla visita del 12/12 alle 10."
        assertThat(drafts(text)).hasSize(1)
    }

    @Test
    fun `up to five appointments`() {
        val text = (10..16).joinToString("\n") { "Lezione di yoga $it/12 ore 18:00" }
        val drafts = drafts(text)
        assertThat(drafts).hasSize(TextEvent.MAX_DRAFTS)
        assertThat(drafts.map { it.date?.value?.dayOfMonth }).containsExactly(10, 11, 12, 13, 14).inOrder()
    }

    @Test
    fun `the one place of a text is every appointment's`() {
        val text = "prima visita il 15/1 alle 9, controllo il 22/1 alle 9 presso Studio Bianchi, via Verdi 5"
        assertThat(drafts(text).map { it.place?.value })
            .containsExactly("Studio Bianchi, via Verdi 5", "Studio Bianchi, via Verdi 5")
    }

    @Test
    fun `each appointment has the place and the length said with it`() {
        val text = "riunione il 15/1 alle 9 in aula 3, durata 45 minuti; colloquio il 22/1 alle 10 in aula 5 per un'ora"
        val drafts = drafts(text)
        assertThat(drafts.map { it.place?.value }).containsExactly("aula 3", "aula 5").inOrder()
        assertThat(
            drafts.map {
                it.length?.value
            },
        ).containsExactly(Duration.ofMinutes(45), Duration.ofHours(1)).inOrder()
    }

    @Test
    fun `with two places and none of its own, an appointment has none`() {
        val text = "riunione il 15/1 alle 9 in aula 3, colloquio il 22/1 alle 10, pranzo il 23/1 alle 13 in sala Blu"
        assertThat(drafts(text).map { it.place?.value }).containsExactly("aula 3", null, "sala Blu").inOrder()
    }

    @Test
    fun `an evening's word moves its own appointment's hour, and no other's`() {
        val text = "aperitivo venerdì alle 7, cena sabato alle 8, visita lunedì alle 9"
        assertThat(drafts(text).map { "${it.title?.value} ${it.start?.value}" })
            .containsExactly("Aperitivo 19:00", "Cena 20:00", "Visita 09:00")
            .inOrder()
    }

    @Test
    fun `each appointment is told what is its own`() {
        val text = "visita lunedì 1/12 alle 9, controllo il 12/12 alle 9"
        val drafts = drafts(text)
        // Tuesday 1 December 2026 is past, and no Monday
        assertThat(drafts[0].notes.map { it::class.simpleName }).containsExactly("Past", "WeekdayMismatch")
        assertThat(drafts[1].notes).isEmpty()

        val long = text + " parole".repeat(TextEvent.MAX_LENGTH / 7)
        assertThat(drafts(long).map { DraftNote.Cut in it.notes }).containsExactly(true, true)
    }

    // The control review of Phase 11

    @Test
    fun `an appointment's alternatives never hold another appointment's date`() {
        // the visit said again was the check-up's other date
        val text = "Visita il 12/12 alle 10, controllo il 15/12 alle 9. " +
            "Per la visita del 12/12 alle 10 portare la tessera."
        val drafts = drafts(text)
        assertThat(drafts.map { it.title?.value }).containsExactly("Visita", "Controllo").inOrder()
        assertThat(drafts.flatMap { it.dateAlternatives }).isEmpty()

        // said again at another hour: the same day is the other draft's still
        val moved = "Visita il 12/12 alle 10, controllo il 15/12 alle 9. Il 12/12 porti la tessera."
        assertThat(drafts(moved).flatMap { it.dateAlternatives }).isEmpty()
    }

    @Test
    fun `the appointments past the fifth are no other dates of the fifth`() {
        // days over the twelfth: no other reading of their figures to offer
        val text = (13..19).joinToString("\n") { "Lezione di yoga $it/12 ore 18:00" }
        val drafts = drafts(text)
        assertThat(drafts.map { it.date?.value?.dayOfMonth }).containsExactly(13, 14, 15, 16, 17).inOrder()
        assertThat(drafts.flatMap { it.dateAlternatives }).isEmpty()
    }

    @Test
    fun `in Italian a place said with a is no verb, and each appointment keeps its word`() {
        // one draft, at 8 in the morning
        val text = "cena a casa mia il 5/1 alle 8, pranzo a Roma il 6/1 alle 13"
        assertThat(drafts(text).map { "${it.title?.value} ${it.start?.value}" })
            .containsExactly("Cena a casa mia 20:00", "Pranzo a Roma 13:00")
            .inOrder()
    }

    /** A draft in a line: its title, its date and its start, each as [said]. */
    private fun EventDraft.summary(text: String): String =
        "${title?.value} | ${date?.said(text)} | ${start?.said(text)}"
}
