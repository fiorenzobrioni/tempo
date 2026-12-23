package com.callbackdev.tempo.core.domain.text

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * The place a text names (PLANNING.md §4.8, rule 15): after its label, after "presso", a street
 * with its number, a name after "at", a room; and where each ends. Read on Thursday 3 December 2026.
 */
class TextPlacesTest {
    // After a label

    @Test
    fun `after a place label, the rest of its line whatever it says`() {
        val labels = listOf(
            "📍", "📌", "🏥", "🏢", "🏠", "Luogo:", "Dove:", "Sede:", "Indirizzo:", "Presso:", "Location:", "Where:",
            "Address:", "Venue:",
        )
        for (label in labels) {
            val text = "Saggio di danza\n📅 12/12/2026 ⏰ 10:30\n$label Corte dei Miracoli"
            val place = read(text).place
            assertWithMessage(text).that(place?.value).isEqualTo("Corte dei Miracoli")
            assertWithMessage(text).that(place?.span?.of(text)).isEqualTo("Corte dei Miracoli")
        }
    }

    @Test
    fun `a label alone on its line speaks for the next`() {
        assertThat(
            place("Saggio il 12/12 alle 10\nDove:\nTeatro Verdi, piazza Duomo 1"),
        ).isEqualTo("Teatro Verdi, piazza Duomo 1")
    }

    @Test
    fun `what follows a place on other lines is not read into it`() {
        val text = "Visita il 12/12 alle 10\n📍 Via Roma 3, Milano\nAccettazione: Palazzina B, piano 0"
        assertThat(place(text)).isEqualTo("Via Roma 3, Milano")
    }

    @Test
    fun `the place after its label beats any other`() {
        assertThat(place("Ci vediamo presso Bar Sole il 12/12 alle 10.\n📍 Via Roma 3")).isEqualTo("Via Roma 3")
        assertThat(place("Ci vediamo in via Verdi 5 il 12/12 alle 10.\nIndirizzo: Via Roma 3")).isEqualTo("Via Roma 3")
    }

    // After "presso"

    @Test
    fun `after presso and after care of`() {
        val places = mapOf(
            "Visita il 12/12 alle 10 presso Studio Rossi, via Roma 3. Portare la tessera." to
                "Studio Rossi, via Roma 3",
            "Colloqui lunedì alle 16 presso l'aula magna." to "aula magna",
            // past a comma: its floor, its street, its town
            "Visita lunedì alle 9:40 presso l'Ospedale Civile, padiglione B, piano 2. In caso di impedimento chiami." to
                "Ospedale Civile, padiglione B, piano 2",
            "Visita lunedì presso Riverside Clinic, 12 High Street, Leeds." to
                "Riverside Clinic, 12 High Street, Leeds",
            "Visita il 12/12 alle 10 presso lo Studio Rossi" to "Studio Rossi",
            "Consegna domani c/o Studio Bianchi, via Verdi 5" to "Studio Bianchi, via Verdi 5",
        )
        for ((text, place) in places) assertWithMessage(text).that(place(text)).isEqualTo(place)
    }

    @Test
    fun `a place after presso ends where the sentence goes on`() {
        val places = mapOf(
            "Visita presso Studio Rossi il 12/12 alle 10" to "Studio Rossi",
            "Visita presso Studio Rossi alle 10 di domani" to "Studio Rossi",
            "Visita presso Studio Rossi domani mattina" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi con il Dott. Verdi" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi per il controllo annuale" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi e porti la tessera" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi 😊 a presto" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi\nA presto" to "Studio Rossi",
            "Visita il 12/12 presso Studio Rossi! A presto" to "Studio Rossi",
            "Cena domani alle 21 presso il ristorante Da Mario, 30 euro a testa" to "ristorante Da Mario",
            "Cena domani alle 21 presso Da Mario, porta il vino" to "Da Mario",
            // a full stop that ends no sentence
            "Visita il 12/12 presso Studio Dott. Rossi, P.zza S. Luca 3. A presto" to
                "Studio Dott. Rossi, P.zza S. Luca 3",
        )
        for ((text, place) in places) assertWithMessage(text).that(place(text)).isEqualTo(place)
    }

    @Test
    fun `a phone number and a link end a place, and are never in one`() {
        assertThat(place("Visita il 12/12 presso Studio Rossi tel 02 1234567")).isEqualTo("Studio Rossi")
        assertThat(place("Visita il 12/12\n📍 Studio Rossi - 02 1234567")).isEqualTo("Studio Rossi")
        assertThat(place("Visita il 12/12\n📍 Studio Rossi https://example.com/mappa")).isEqualTo("Studio Rossi")
        assertThat(place("Visita il 12/12\n📍 https://example.com/mappa")).isNull()
    }

    @Test
    fun `a place ends at the next label, at a date, at a time`() {
        assertThat(place("Saggio\n📍 Teatro Verdi 📅 12/12/2026 ⏰ 10:30")).isEqualTo("Teatro Verdi")
        assertThat(place("Saggio\nLuogo: Teatro Verdi, sabato alle 17")).isEqualTo("Teatro Verdi")
        assertThat(place("Saggio\nLuogo: Sala 3, ore 17, sabato")).isEqualTo("Sala 3")
    }

    @Test
    fun `a place is shorter than eighty characters, cut at a comma`() {
        val text = "Saggio il 12/12\n📍 Teatro Comunale Giuseppe Verdi, piazza della Repubblica 12, " +
            "ingresso laterale dal cortile interno, secondo piano, Sala degli Specchi"
        val place = place(text)
        assertThat(place).isEqualTo("Teatro Comunale Giuseppe Verdi, piazza della Repubblica 12")
        assertThat(place?.length).isLessThan(80)

        val words = "Saggio il 12/12\n📍 " + "parola ".repeat(30)
        assertThat(place(words)?.length).isLessThan(80)
        assertThat(place(words)).endsWith("parola")
    }

    // A street

    @Test
    fun `a street after in or a, with its number`() {
        val streets =
            listOf("via", "viale", "piazza", "piazzale", "corso", "largo", "vicolo", "strada", "lungomare", "località")
        for (street in streets) {
            val text = "ci vediamo in $street Garibaldi 12 domani alle 10"
            assertWithMessage(text).that(place(text)).isEqualTo("$street Garibaldi 12")
        }
        assertThat(place("ci vediamo a piazza Duomo domani alle 10")).isEqualTo("piazza Duomo")
        assertThat(place("ci vediamo in Via dei Mille 12/B domani")).isEqualTo("Via dei Mille 12/B")
        assertThat(place("ci vediamo in via Roma n. 3 domani")).isEqualTo("via Roma n. 3")
        assertThat(place("ci vediamo in via dell'Orto 3a domani")).isEqualTo("via dell'Orto 3a")
        assertThat(place("ci vediamo in via G. Verdi 3 bis domani")).isEqualTo("via G. Verdi 3 bis")
        // written with no capital, the number says it is one
        assertThat(place("ci vediamo in via roma 3 domani alle 10")).isEqualTo("via roma 3")
    }

    @Test
    fun `a street at the start of a line, with its number and its town`() {
        assertThat(place("Saggio di danza il 12/12 alle 17\nvia Roma 3, Milano")).isEqualTo("via Roma 3, Milano")
        assertThat(place("Saggio il 12/12 alle 17\nVia Roma 3, 20121 Milano (MI)\nA presto"))
            .isEqualTo("Via Roma 3, 20121 Milano (MI)")
        assertThat(
            place("Saggio il 12/12, Teatro Verdi piazza Duomo 1, Reggio Emilia"),
        ).isEqualTo("piazza Duomo 1, Reggio Emilia")
    }

    @Test
    fun `a street named after a date is a street, and its figures no date`() {
        val september = "ci vediamo in via XX Settembre 20 domani alle 10"
        assertThat(place(september)).isEqualTo("via XX Settembre 20")
        assertThat(read(september).date?.value).isEqualTo(LocalDate.of(2026, 12, 4))
        assertThat(read(september).start?.value).isEqualTo(LocalTime.of(10, 0))

        val november = "ci vediamo in piazza 4 Novembre 3 domani"
        assertThat(place(november)).isEqualTo("piazza 4 Novembre 3")
        assertThat(read(november).date?.value).isEqualTo(LocalDate.of(2026, 12, 4))
    }

    @Test
    fun `a street's word that names no place`() {
        val none = listOf(
            "la pratica è in via di definizione, ci sentiamo il 12/12",
            "sei sulla via giusta, ci vediamo il 12/12",
            "lavori in corso fino al 12/12",
            "arrivo a 10 minuti da via, ci vediamo il 12/12",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()
    }

    // After "at"

    @Test
    fun `a name after at`() {
        val places = mapOf(
            "Your appointment is on Thu 10 Dec at 10:30 at Elm Road Surgery. Please arrive early." to
                "Elm Road Surgery",
            "Dinner at the Royal Oak on Friday at 7pm" to "Royal Oak",
            "Dinner at The Ivy on Friday at 7pm" to "The Ivy",
            "Your appointment is on Tuesday at 2:15pm at Riverside Medical Centre, 12 High Street, Leeds. Call." to
                "Riverside Medical Centre, 12 High Street, Leeds",
            "Dinner at Luigi's on Friday at 7pm" to "Luigi's",
            "Delivery on Monday at 22 Mill Lane, Leeds between 9 and 11" to "22 Mill Lane, Leeds",
            "Meeting on Monday at 9am at St. Mary's Hospital of Leeds" to "St. Mary's Hospital of Leeds",
            "Boarding on Monday at 9am at Gate 12B" to "Gate 12B",
        )
        for ((text, place) in places) assertWithMessage(text).that(place(text)).isEqualTo(place)
    }

    @Test
    fun `after at, an hour and the words of a date are no place`() {
        val none = listOf(
            "dinner on Friday at 7pm",
            "dinner on Friday at 7",
            "see you at Noon on Friday",
            "see you at Christmas, or on 12 December",
            "look at this on 12 December",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()
    }

    // A room

    @Test
    fun `a room`() {
        val places = mapOf(
            "review on Tuesday from 2:30pm to 4pm in room 4B. Please read the deck." to "room 4B",
            "review on Tuesday at 3pm in the Room 12" to "Room 12",
            "colloqui lunedì alle 16 in aula 3" to "aula 3",
            "colloqui lunedì alle 16 nell'aula magna" to "aula magna",
            "riunione lunedì alle 16 nella sala riunioni" to "sala riunioni",
            "riunione in sala Blu lunedì alle 16" to "sala Blu",
        )
        for ((text, place) in places) assertWithMessage(text).that(place(text)).isEqualTo(place)
        assertThat(read("ci vediamo in sala domani alle 16").place).isNull()
    }

    // None

    @Test
    fun `no place said is none, never a sender's name or a town alone`() {
        val none = listOf(
            "Studio Dentistico Bianchi: appuntamento il 12/12 alle 10",
            "Milano, 12/12/2026 alle 10: visita",
            "Visita il 12/12 alle 10.\nCentro Medico Aurora",
            "ci vediamo giovedì alle 8 da Marco",
            "Trattoria Da Pino: tavolo per 4 domani alle 20:30",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()
    }

    @Test
    fun `a place is the text's own words, where it says so`() {
        val text = "Saggio il 12/12 alle 17 presso *Teatro Verdi*, piazza${NBSP}Duomo 1."
        val place = read(text).place
        assertThat(place?.value).isEqualTo("Teatro Verdi, piazza Duomo 1")
        assertThat(place?.span?.of(text)).isEqualTo("Teatro Verdi*, piazza${NBSP}Duomo 1")
    }

    // The control review of Phase 11

    @Test
    fun `a picture that is not only a place's labels a place where its line reads as one`() {
        // 🏥 🏢 🏠 📌 stand before many things: the name of a visit, a note, a line that is a sentence
        val none = listOf(
            "🏥 Visita cardiologica\n📅 12/12/2026 ⏰ 10:30",
            "📌 Riunione genitori giovedì alle 18",
            "🏠 Sono a casa, ci vediamo domani alle 8",
            "🏢 Colloquio lunedì alle 9",
            "📌 Appuntamento dal dentista il 12/12",
            // a note, a greeting
            "📌 IMPORTANTE\nRiunione genitori giovedì alle 18",
            "📌 Promemoria: riunione genitori giovedì alle 18",
            "🏠 Ciao a tutti\nRiunione di condominio giovedì alle 18",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()

        assertThat(place("Visita il 12/12 alle 10\n🏥 Ospedale San Luca")).isEqualTo("Ospedale San Luca")
        assertThat(place("Saggio il 12/12 alle 10\n🏠 via Roma 3, Milano")).isEqualTo("via Roma 3, Milano")
        // 📍 and a word with its colon say a place whatever follows them
        assertThat(place("📍 Visita cardiologica\n📅 12/12/2026")).isEqualTo("Visita cardiologica")
        assertThat(place("Luogo: Sala riunioni\n📅 12/12/2026")).isEqualTo("Sala riunioni")
    }

    @Test
    fun `a street's number counts nothing and costs nothing`() {
        val none = listOf(
            // "Corso yoga 80", "Corso yoga 10", "via Satispay 15"
            "Corso yoga 80 euro, inizio lunedì alle 18",
            "Corso yoga 10 lezioni da lunedì alle 18",
            "paga via Satispay 15 euro entro venerdì",
            "Corso nuoto 12 € a lezione, da lunedì alle 18",
            "ti mando via mail 3 documenti entro venerdì",
            "corso yoga 3 il lunedì alle 18",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()

        // a street still, with no "in" before it: after a sign, after its hour, after a name, on its own line
        assertThat(place("Ci vediamo sabato alle 17, via Roma 3")).isEqualTo("via Roma 3")
        assertThat(place("Ci vediamo sabato alle 17 via Roma 3")).isEqualTo("via Roma 3")
        assertThat(place("Saggio sabato alle 17\nCorso Italia 45, Bergamo")).isEqualTo("Corso Italia 45, Bergamo")
        assertThat(place("ci vediamo in corso Italia 45 domani")).isEqualTo("corso Italia 45")
    }

    @Test
    fun `a street with its name's capital and its number needs nothing to bring it in`() {
        // the title was "Ci vediamo via Roma 3", and no place
        val text = "ci vediamo via Roma 3 domani alle 10"
        assertThat(place(text)).isEqualTo("via Roma 3")
        assertThat(title(text)).isEqualTo("Ci vediamo")
        assertThat(place("ci vediamo corso 4 Novembre 3 domani")).isEqualTo("corso 4 Novembre 3")
        assertThat(place("ti aspetto via Garibaldi 12, Bergamo alle 9")).isEqualTo("via Garibaldi 12, Bergamo")
        assertThat(place("ci troviamo corso Italia 45")).isEqualTo("corso Italia 45")

        val none = listOf(
            // no number, no capital, an amount, a count, a thing
            "ci vediamo via Roma domani alle 10",
            "ci vediamo via roma 3 domani alle 10",
            "paga via Satispay 15 euro entro venerdì",
            "inviare via PEC 3 documenti entro venerdì",
            "invia via WhatsApp 2 foto entro venerdì",
        )
        for (other in none) assertWithMessage(other).that(read(other).place).isNull()
    }

    @Test
    fun `a word written with an apostrophe goes on a room's name`() {
        // "sala d"
        assertThat(place("ci vediamo in sala d'attesa domani alle 16")).isEqualTo("sala d'attesa")
        assertThat(place("lezione lunedì alle 9 in aula d'informatica")).isEqualTo("aula d'informatica")
    }

    @Test
    fun `at ours and at yours is no place`() {
        val none = listOf(
            "Visita il 12/12 presso di noi",
            "Visita il 12/12 presso di voi alle 10",
            "Visita il 12/12 presso noi",
        )
        for (text in none) assertWithMessage(text).that(read(text).place).isNull()
    }

    @Test
    fun `an address and a bracket left open are never in a place`() {
        assertThat(place("Visita il 12/12\n📍 Studio Rossi (info@studio.example)")).isEqualTo("Studio Rossi")
        assertThat(place("Visita il 12/12\n📍 Studio Rossi <info@studio.example>")).isEqualTo("Studio Rossi")
        assertThat(place("Visita il 12/12 presso Studio Rossi [www.studio.example]")).isEqualTo("Studio Rossi")
    }

    @Test
    fun `a street's name of any length is read without going deeper at each word`() {
        // one word after another, each joined to the next by its full stop: once a call for each
        val text = "ci vediamo in via " + "A.".repeat(1_990) + " 3 domani"
        var failure: Throwable? = null
        val thread = Thread(null, { runCatching { read(text) }.onFailure { failure = it } }, "small stack", 256 * 1024L)
        thread.start()
        thread.join()
        assertThat(failure).isNull()
    }

    @Test
    fun `a place in quotes keeps both`() {
        assertThat(place("Festa domani alle 20 presso \"Il Cigno\"")).isEqualTo("\"Il Cigno\"")
        assertThat(place("Festa presso \"Il Cigno\", via Dante 7, domani")).isEqualTo("\"Il Cigno\", via Dante 7")
    }

    private companion object {
        val NBSP = Char(0x00A0).toString()
    }
}
