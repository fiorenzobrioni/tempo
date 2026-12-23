package com.callbackdev.tempo.core.domain.text

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/**
 * The title a text gives its event (PLANNING.md §4.8, rule 14): an appointment by its word, a weak
 * word with who sent it, the email's subject, the sentence that says when or else the text's first.
 * Read on Thursday 3 December 2026.
 */
class TextTitlesTest {
    // The lexicon

    @Test
    fun `every Italian word for an appointment is a title`() {
        val words = listOf(
            "visita", "controllo", "esame", "ecografia", "prelievo", "analisi", "vaccinazione", "terapia", "colloquio",
            "riunione", "incontro", "lezione", "udienza", "cena", "pranzo", "aperitivo", "tagliando", "revisione",
            "consegna", "ritiro",
        )
        for (word in words) {
            val text = "$word domani alle 10"
            assertWithMessage(
                text,
            ).that(read(text).title?.said(text)).isEqualTo("$word=${word.replaceFirstChar(Char::uppercase)}")
        }
    }

    @Test
    fun `every English word for an appointment is a title`() {
        val words = listOf(
            "visit", "check-up", "checkup", "check up", "exam", "scan", "test", "meeting", "interview", "class",
            "hearing", "dinner", "lunch", "delivery", "pickup", "pick-up", "service",
        )
        for (word in words) {
            val text = "$word tomorrow at 10"
            assertWithMessage(
                text,
            ).that(read(text).title?.said(text)).isEqualTo("$word=${word.replaceFirstChar(Char::uppercase)}")
        }
    }

    @Test
    fun `the plural is the word too`() {
        assertThat(title("visite domani dalle 9 alle 12")).isEqualTo("Visite")
        assertThat(title("i colloqui sono lunedì alle 16")).isEqualTo("Colloqui")
        assertThat(title("lezioni sospese domani")).isEqualTo("Lezioni sospese")
    }

    @Test
    fun `people by their trade are the title themselves`() {
        val trades = listOf(
            "dentista", "medico", "oculista", "pediatra", "parrucchiere", "barbiere", "estetista", "veterinario",
            "commercialista", "notaio", "avvocato", "dentist", "doctor", "hairdresser", "vet", "accountant", "lawyer",
        )
        for (trade in trades) {
            val text = "$trade lunedì alle 15"
            assertWithMessage(text).that(title(text)).isEqualTo(trade.replaceFirstChar(Char::uppercase))
        }
        assertThat(title("GP on Monday at 9am")).isEqualTo("GP")
        assertThat(title("domani dal dentista alle 15")).isEqualTo("Dentista")
        assertThat(title("See the dentist on Friday at 3pm")).isEqualTo("Dentist")
    }

    @Test
    fun `a trade's word that says what something is, is no person`() {
        assertThat(title("porta il certificato medico lunedì alle 9")).isEqualTo("Porta il certificato medico")
    }

    @Test
    fun `what is said of an appointment in Italian comes after its word`() {
        val titles = mapOf(
            "visita cardiologica il 12/12 alle 10" to "Visita cardiologica",
            "esame del sangue lunedì alle 8" to "Esame del sangue",
            "cena con Marco venerdì alle 20" to "Cena con Marco",
            "pranzo dalla nonna domenica" to "Pranzo dalla nonna",
            "riunione di condominio giovedì alle 21" to "Riunione di condominio",
            "tagliando dell'auto martedì alle 8" to "Tagliando dell'auto",
            "controllo caldaia lunedì alle 9" to "Controllo caldaia",
            "visita cardiologica di controllo il 12/12" to "Visita cardiologica di controllo",
            "lezione di prova gratuita sabato alle 10" to "Lezione di prova gratuita",
            "cena con il mio capo venerdì alle 20" to "Cena con il mio capo",
            "cena con Marco Rossi venerdì alle 20" to "Cena con Marco Rossi",
            "visita dermatologica con il Dott. Marco Neri il 15/12" to "Visita dermatologica con il Dott. Marco Neri",
            "visita con la Dott.ssa Neri il 15/12" to "Visita con la Dott.ssa Neri",
            "prima visita il 5/1 alle 9" to "Prima visita",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `up to three words are said of an appointment`() {
        // "della classe" would be the fourth and the fifth
        assertThat(title("colloqui con i docenti della classe 2B lunedì alle 16")).isEqualTo("Colloqui con i docenti")
        assertThat(title("visita medica sportiva agonistica il 12/12")).isEqualTo("Visita medica sportiva")
    }

    @Test
    fun `what is said of an appointment ends where the sentence goes on`() {
        val titles = mapOf(
            "la visita è fissata per il 12/12 alle 10" to "Visita",
            "la riunione inizia alle 9 domani" to "Riunione",
            "visita per il rinnovo della patente il 12/12" to "Visita",
            "consegna pacco n. 12345 domani" to "Consegna pacco",
            "riunione, portare i documenti, domani alle 9" to "Riunione",
            "visita del 12/12 alle 10" to "Visita",
            "la cena di domani alle 20" to "Cena",
            "cena alle 20 da noi" to "Cena",
            "pranzo 😋 domani all'una" to "Pranzo",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `an appointment's word that is a verb is the sentence's to say`() {
        val titles = mapOf(
            "visita il sito www.example.com entro il 31/12" to "Visita il sito",
            "consegna il pacco domani alle 10" to "Consegna il pacco",
            "visit our showroom on 12 December" to "Visit our showroom",
            "pick up kids from school at 3:30pm tomorrow" to "Pick up kids from school",
            // an article and then the date: the appointment
            "visita il 12/12 alle 10" to "Visita",
            "visita il giorno 12/12 alle 10" to "Visita",
            "visita l'11 dicembre" to "Visita",
            "visita il prossimo lunedì alle 9" to "Visita",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `what is said of an appointment in English comes before its word`() {
        val titles = mapOf(
            "dental check-up on Friday at 3pm" to "Dental check-up",
            "your eye test is on 12 December" to "Eye test",
            "team meeting tomorrow at 10" to "Team meeting",
            "the quarterly team meeting is on Monday" to "Quarterly team meeting",
            "Reminder: blood test on Monday at 8am" to "Blood test",
            "meeting with Sarah on Friday at 2pm" to "Meeting with Sarah",
            "Interview with Acme Ltd on Thursday at 11:00" to "Interview with Acme Ltd",
            "Parent-teacher meeting on Wed 16 Dec at 4pm" to "Parent-teacher meeting",
            "lunch with the team tomorrow at 1pm" to "Lunch with the team",
            "dental appointment on Friday at 3pm" to "Dental appointment",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `the words of a sentence that goes on are not said of the appointment`() {
        val titles = mapOf(
            "we have lunch tomorrow at 1pm" to "Lunch",
            "let's grab dinner on Friday at 7pm" to "Dinner",
            "please attend the meeting on Monday at 9am" to "Meeting",
            "the meeting starts at 3pm tomorrow" to "Meeting",
            "domani ho meeting alle 15" to "Meeting",
            "ho un meeting domani alle 15" to "Meeting",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `who an appointment is with is its title`() {
        val titles = mapOf(
            "appuntamento con il Dott. Verdi giovedì alle 15" to "Dott. Verdi",
            "appuntamento con la Dott.ssa Maria Rossi il 12/12" to "Dott.ssa Maria Rossi",
            "appuntamento dal dentista domani alle 9" to "Dentista",
            "appuntamento dall'avvocato lunedì alle 11" to "Avvocato",
            "appuntamento con Marco domani alle 18" to "Marco",
            "appuntamento con la maestra lunedì alle 16" to "Maestra",
            "appointment with Dr. Lee on Monday at 9am" to "Dr. Lee",
            "your appointment with the nurse is on Monday at 9am" to "Nurse",
            // the date and the time said between
            "Le ricordiamo l'appuntamento di giovedì 10 dicembre alle ore 15.30 con il Dott. Verdi." to "Dott. Verdi",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `an appointment with us is with no one`() {
        assertThat(title("appuntamento con noi il 12/12 alle 10")).isEqualTo("Appuntamento con noi")
    }

    @Test
    fun `words in capitals come out as a sentence`() {
        val shouted = "Prestazione: VISITA CARDIOLOGICA il 12/12 alle 10"
        assertThat(read(shouted).title?.said(shouted)).isEqualTo("VISITA CARDIOLOGICA=Visita cardiologica")
        // a short word in capitals may be a name's letters
        assertThat(title("ESAME TAC il 12/12 alle 9")).isEqualTo("Esame TAC")
        assertThat(title("RIUNIONE DI CONDOMINIO giovedì alle 21")).isEqualTo("Riunione di condominio")
        assertThat(title("CI VEDIAMO DOMANI ALLE 8 DA MARCO")).isEqualTo("Ci vediamo da marco")
    }

    @Test
    fun `the title of the appointment in the date's sentence, the one before it first`() {
        assertThat(title("Riunione annullata. La visita è il 12/12 alle 10.")).isEqualTo("Visita")
        assertThat(title("Il 12/12 alle 10 c'è la visita. Poi cena.")).isEqualTo("Visita")
        assertThat(title("Dopo la riunione, cena il 12/12 alle 20")).isEqualTo("Cena")
        // none in the date's sentence: the text's first
        assertThat(title("Visita oculistica confermata.\nCi vediamo il 12/12 alle 10.")).isEqualTo("Visita oculistica")
    }

    // A weak word and who sent it

    @Test
    fun `a weak word with the place after presso`() {
        val text = "Le confermiamo la prenotazione per il 12/12 alle 10 presso Poliambulatorio San Luca, Via Roma 3."
        val draft = read(text)
        assertThat(
            draft.title?.said(text),
        ).isEqualTo("Poliambulatorio San Luca=Appuntamento · Poliambulatorio San Luca")
        assertThat(draft.place?.value).isEqualTo("Poliambulatorio San Luca, Via Roma 3")
    }

    @Test
    fun `a weak word with the place of care that signed the message`() {
        val italian = listOf(
            "Ospedale", "Clinica", "Poliambulatorio", "Ambulatorio", "Centro", "Studio", "Laboratorio", "ASL", "ASST",
            "ATS", "AUSL", "Farmacia", "Officina", "Autofficina", "Salone",
        )
        for (word in italian) {
            val text = "La sua prenotazione è confermata per il 14/01 alle 9:15.\n$word Esempio"
            assertWithMessage(text).that(read(text).title?.said(text))
                .isEqualTo("$word Esempio=Appuntamento · $word Esempio")
        }
        val english = listOf("Hospital", "Clinic", "Surgery", "Practice", "Centre", "Center", "Garage")
        for (word in english) {
            val text = "Your booking is confirmed for 12 December at 7pm.\nRiverside $word"
            assertWithMessage(text).that(read(text).title?.said(text))
                .isEqualTo("Riverside $word=Appointment · Riverside $word")
        }
    }

    @Test
    fun `the name of a place of care as it is written`() {
        val names = mapOf(
            "Studio Dentistico Bianchi: appuntamento confermato il 12/12 alle 10" to "Studio Dentistico Bianchi",
            "Appuntamento il 12/12 alle 10.\nCentro medico Aurora" to "Centro medico Aurora",
            "Appuntamento il 12/12 alle 10.\nCasa di Cura Villa Serena" to "Casa di Cura Villa Serena",
            "Appuntamento il 12/12 alle 10.\nOspedale S. Luca" to "Ospedale S. Luca",
            "Appuntamento il 12/12 alle 10 - Ospedale di Circolo" to "Ospedale di Circolo",
            "Your reservation is on 12 December at 7pm. St Mary's Hospital" to "St Mary's Hospital",
        )
        for ((text, name) in names) {
            assertWithMessage(text).that(title(text)).endsWith("· $name")
        }
    }

    @Test
    fun `a weak word with the place after its label`() {
        val text = "Prenotazione confermata\n📅 12/12/2026 ⏰ 10:30\n📍 Ospedale San Luca, via Roma 3"
        assertThat(read(text).title?.said(text)).isEqualTo("Ospedale San Luca=Appuntamento · Ospedale San Luca")
    }

    @Test
    fun `a street is no one's name`() {
        assertThat(title("Prenotazione confermata per il 12/12 alle 10 presso via Roma 3")).isEqualTo("Prenotazione")
    }

    @Test
    fun `a weak word with no one to name is the sentence it is in`() {
        assertThat(title("Le confermiamo la prenotazione per il 12/12 alle 10.")).isEqualTo("La prenotazione")
        assertThat(title("Your appointment is on Friday at 3pm.")).isEqualTo("Your appointment")
        // "studio" with no name after it names no one
        assertThat(title("Appuntamento in Studio il 12/12 alle 10")).isEqualTo("Appuntamento in Studio")
    }

    @Test
    fun `an appointment named beats the place that sent it`() {
        val text = "Promemoria: ecografia addominale il 12/12 alle 10.\nCentro Medico Aurora"
        assertThat(title(text)).isEqualTo("Ecografia addominale")
        // a trade's word in the sender's name is the name's
        assertThat(title("Il 12/12 alle 10 la aspettiamo.\nCentro Medico Aurora")).isEqualTo("La aspettiamo")
    }

    // The subject

    @Test
    fun `the email's subject is the title when the text names no appointment`() {
        val text = "Ci vediamo il 12/12 alle 10 in sede."
        assertThat(title(text, subject = "Bilancio di fine anno")).isEqualTo("Bilancio di fine anno")
        assertThat(read(text, subject = "Bilancio di fine anno").title?.span).isNull()
        assertThat(title(text, subject = "Re: Fwd: I: bilancio di   fine anno ")).isEqualTo("Bilancio di fine anno")
        // no subject worth the name: the first sentence
        assertThat(title(text, subject = "  ")).isEqualTo("Ci vediamo in sede")
        assertThat(title(text, subject = "Re:")).isEqualTo("Ci vediamo in sede")
    }

    @Test
    fun `the subject gives way to an appointment named and to who sent it`() {
        assertThat(title("Visita cardiologica il 12/12 alle 10", subject = "Conferma")).isEqualTo("Visita cardiologica")
        val signed = "La sua prenotazione è confermata per il 14/01 alle 9:15.\nOspedale Esempio"
        assertThat(title(signed, subject = "Conferma")).isEqualTo("Appuntamento · Ospedale Esempio")
    }

    @Test
    fun `a long subject is cut at a word`() {
        val subject = "Convocazione dell'assemblea ordinaria dei soci per l'approvazione del bilancio"
        assertThat(title("Ci vediamo il 12/12", subject = subject))
            .isEqualTo("Convocazione dell'assemblea ordinaria dei soci per")
    }

    // The first sentence

    @Test
    fun `the first sentence without its date, its time and its place`() {
        val around = "ci vediamo giovedì alle 8 da Marco"
        assertThat(read(around).title?.value).isEqualTo("Ci vediamo da Marco")
        // put together from two parts of the text: no one place in it
        assertThat(read(around).title?.span).isNull()

        val run = "Sabato festa a sorpresa per Giulia!! alle 21 da noi"
        assertThat(read(run).title?.said(run)).isEqualTo("festa a sorpresa per Giulia=Festa a sorpresa per Giulia")

        assertThat(title("Saggio di danza presso Teatro Verdi sabato alle 17")).isEqualTo("Saggio di danza")
        assertThat(title("Il saggio è fissato per sabato alle 17 in via Roma 3")).isEqualTo("Il saggio")
        assertThat(title("Your cleaning is on Friday from 3pm to 4pm in room 4B")).isEqualTo("Your cleaning")
    }

    @Test
    fun `the greeting and the reminder's formula are no title`() {
        val titles = mapOf(
            "Le ricordiamo il saggio di danza sabato alle 17" to "Il saggio di danza",
            "Si ricorda che il saggio di danza è sabato alle 17" to "Il saggio di danza",
            "Promemoria: saggio di danza sabato alle 17" to "Saggio di danza",
            "Gentile cliente, ti confermo la manicure per sabato alle 11" to "La manicure",
            "Ciao Anna! Ti confermo taglio e piega per sabato alle 11" to "Taglio e piega",
            "Buongiorno signora Maria, la aspettiamo domani alle 9" to "La aspettiamo",
            "Buonasera, la aspettiamo domani alle 9" to "La aspettiamo",
            "Reminder: your cleaning is on Friday at 3pm" to "Your cleaning",
            "This is a reminder that your cleaning is on Friday at 3pm" to "Your cleaning",
            "Dear Mr. Smith, your cleaning is on Friday at 3pm" to "Your cleaning",
            "Hi team,\nour offsite is on Friday at 9am" to "Our offsite",
            "Good morning, your cleaning is on Friday at 3pm" to "Your cleaning",
            // no name and no sign after the greeting: the message starts right there
            "Ciao ci vediamo domani alle 8" to "Ci vediamo",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `the sentence ends at its full stop, at a new line, at a picture`() {
        assertThat(title("Saggio di danza sabato alle 17. Portare le scarpette.")).isEqualTo("Saggio di danza")
        assertThat(title("Saggio di danza\nsabato alle 17")).isEqualTo("Saggio di danza")
        assertThat(title("Ti aspetto sabato alle 11 😊 Se non riesci avvisami")).isEqualTo("Ti aspetto")
        // a full stop that ends no sentence
        assertThat(title("Il sig. Rossi la aspetta sabato alle 11")).isEqualTo("Il sig. Rossi la aspetta")
    }

    @Test
    fun `past its date, the sentence ends at the next comma`() {
        assertThat(title("La dottoressa la aspetta dopodomani nel pomeriggio, mi faccia sapere se va bene"))
            .isEqualTo("La dottoressa la aspetta")
        assertThat(title("Ci vediamo giovedì alle 8 da Marco, porta il vino")).isEqualTo("Ci vediamo da Marco")
        assertThat(
            title("Let's meet on Friday at 10 at our office (2nd floor) to talk"),
        ).isEqualTo("Let's meet at our office")
        // before its date a comma ends nothing
        assertThat(title("Ragazzi, saggio di danza sabato alle 17")).isEqualTo("Ragazzi, saggio di danza")
    }

    @Test
    fun `past its date, the sentence ends where it starts to say something else`() {
        // a word in capitals right after the date and the time
        assertThat(
            title("TAC torace con mdc 12/01/2027 h 7:45 Ospedale Esempio ingresso 12"),
        ).isEqualTo("TAC torace con mdc")
        // the words between two dates are about the second
        val twice = "Assemblea in prima convocazione il 14/12 alle ore 18:00 " +
            "e in seconda convocazione il 15/12 alle ore 20:45"
        assertThat(title(twice)).isEqualTo("Assemblea in prima convocazione")
        // with no other date after them, they are still what the event is called
        assertThat(title("Tennis domani alle 19 al solito campo?")).isEqualTo("Tennis al solito campo")
    }

    @Test
    fun `the words that say a thing is booked are no part of what it is`() {
        assertThat(
            title("Your table is booked for Sat 12 Dec at 7:30pm for 2 people."),
        ).isEqualTo("Your table for 2 people")
        assertThat(title("Your flu jab is booked: Tue 15 Dec 10:20")).isEqualTo("Your flu jab")
        assertThat(title("Il tuo ordine #88213 arriva domani tra le 14 e le 18")).isEqualTo("Il tuo ordine")
    }

    @Test
    fun `a sentence with nothing left gives way to the next`() {
        assertThat(title("12/12 alle 10.\nSaggio di danza")).isEqualTo("Saggio di danza")
        assertThat(title("📅 12/12/2026 ⏰ 10:30\nSaggio di danza")).isEqualTo("Saggio di danza")
    }

    @Test
    fun `a text with no words of its own has no title`() {
        assertThat(read("12/12 alle 10").title).isNull()
        assertThat(read("📅 12/12/2026 ⏰ 10:30").title).isNull()
        assertThat(read("il 12/12").title).isNull()
    }

    @Test
    fun `a long sentence is cut at a word, sixty characters at most`() {
        val text = "Ricordati di portare i documenti della macchina e il libretto di circolazione " +
            "quando passi domani alle 10"
        val title = title(text)
        // cut at "…e il libretto", and nothing left hanging at its end
        assertThat(title).isEqualTo("Ricordati di portare i documenti della macchina")
        assertThat(title?.length).isAtMost(60)

        val exact = "x".repeat(60)
        assertThat(title("$exact domani")).isEqualTo("X" + "x".repeat(59))
        assertThat(title("x".repeat(61) + " domani")).isNull()
    }

    @Test
    fun `a title has a word in it, never figures alone`() {
        assertThat(read("4 x 2, domani alle 10").title).isNull()
    }

    // What is never in a title

    @Test
    fun `a code, a phone number and a link are never in a title`() {
        val titles = mapOf(
            "Il tuo codice è 482913, valido 10 minuti." to "Il tuo codice",
            "Prenotazione n. 2026-118204 confermata per il 12/12 alle 10" to "Prenotazione",
            "Chiama lo 02 1234567 per il saggio di sabato alle 17" to "Chiama",
            "Dettagli su https://example.com/eventi/12 per sabato alle 17" to "Dettagli",
            "Scrivi a info@example.com per sabato alle 17" to "Scrivi",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `a title is the text's own words, where it says so`() {
        val texts = listOf(
            "*VISITA* _cardiologica_ il 12/12 alle 10",
            "cena con Marco venerdì alle 20",
            "dental check-up on Friday at 3pm",
            "Sabato festa a sorpresa per Giulia!!",
            "Prenotazione confermata il 12/12 alle 10.\nCentro Medico Aurora",
        )
        for (text in texts) {
            val title = read(text).title
            val span = title?.span
            assertWithMessage(text).that(span).isNotNull()
            assertWithMessage(text).that(span?.of(text)).isNotEmpty()
        }
        val marked = "*VISITA* _cardiologica_ il 12/12 alle 10"
        assertThat(read(marked).title?.said(marked)).isEqualTo("VISITA* _cardiologica=Visita cardiologica")
    }

    // The control review of Phase 11: what each of these gave before is said beside it

    @Test
    fun `the words between a date and its own time are what the event is called`() {
        val titles = mapOf(
            // each was null, or the words after the time ("Da noi", "At our place")
            "Giovedì calcetto alle 20" to "Calcetto",
            "Venerdì pizza da Gino alle 20:30" to "Pizza da Gino",
            "Sabato festa a sorpresa per Giulia alle 21 da noi" to "Festa a sorpresa per Giulia",
            "Giovedì 10 recita di Natale alle 16.30" to "Recita di Natale",
            "Tomorrow yoga at 7am" to "Yoga",
            "Saturday birthday party at 4pm at our place" to "Birthday party",
            "Alle 21 pizza da Gino sabato" to "Pizza da Gino",
            // with words before the date too, the ones between it and its time are kept with them
            "Ci vediamo domani da Marco alle 8" to "Ci vediamo da Marco",
            // a second date, in a text that says the date first: its words are the first date's
            "Sabato calcetto domenica piscina" to "Calcetto",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `after what says when, a dash ends what the event is called`() {
        // "Tavolo - 4 persone"
        val text = "Tavolo confermato sabato 12/12 ore 20:00 - 4 persone"
        assertThat(read(text).title?.said(text)).isEqualTo("Tavolo=Tavolo")
        assertThat(title("Ritrovo sabato alle 17 - portare le scarpe")).isEqualTo("Ritrovo")
        // with nothing said before it, what follows the dash is the first thing said
        assertThat(title("Sabato 12/12 ore 20:00 - Tutti in palestra")).isEqualTo("Tutti in palestra")
    }

    @Test
    fun `how far into a part of the day goes out of the title with it`() {
        val titles = mapOf(
            // "Ci vediamo nel tardo"
            "Ci vediamo domani nel tardo pomeriggio da me" to "Ci vediamo da me",
            "Ritrovo sabato in prima serata" to "Ritrovo",
            "See you tomorrow in the late afternoon" to "See you",
            "Ritrovo in tarda mattinata sabato" to "Ritrovo",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `what presso brings in is never in a title, a place or not`() {
        // "Prenotazione presso di noi"
        assertThat(title("Prenotazione il 12/12 alle 10 presso di noi")).isEqualTo("Prenotazione")
        assertThat(title("Ritiro presso di noi domani alle 10")).isEqualTo("Ritiro")
    }

    @Test
    fun `in Italian a place said with a is said of the appointment, and makes no verb of its word`() {
        val titles = mapOf(
            "cena a casa mia venerdì alle 8" to "Cena a casa mia",
            "Cena a Milano sabato alle 8" to "Cena a Milano",
            "Sabato cena a casa mia alle 8" to "Cena a casa mia",
            "visita a domicilio lunedì alle 9" to "Visita a domicilio",
            // whose, or of what, after it
            "aperitivo a casa di Luca sabato alle 7" to "Aperitivo a casa di Luca",
            "cena a base di pesce sabato alle 8" to "Cena a base di pesce",
            // the sentence going on
            "lezioni a partire da lunedì alle 18" to "Lezioni",
            "pranzo a mezzogiorno domani" to "Pranzo",
            // an article of the other language makes no verb either
            "meeting la prossima settimana, lunedì alle 10" to "Meeting",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `an appointment that is gone is not the one the text proposes`() {
        val titles = mapOf(
            // a title is made of the sentence that says when
            "Grazie per la cena di ieri! Ci vediamo lunedì alle 8 in ufficio." to "Ci vediamo in ufficio",
            "Dopo la riunione scorsa, ci vediamo lunedì alle 10" to "Dopo la riunione scorsa, ci vediamo",
            "Thanks for yesterday's dinner. See you on Monday at 8" to "See you",
            "After last week's meeting, see you on Monday at 10" to "After last week's meeting, see you",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `a greeting's title is skipped with its tail, and its name however many words it is`() {
        val titles = mapOf(
            // "Ra Rossi, la aspettiamo"
            "Gentile Sig.ra Rossi, la aspettiamo domani alle 9" to "La aspettiamo",
            "Gentile Sig.ra Maria Rossi, la aspettiamo domani alle 9" to "La aspettiamo",
            // "Ssa Bianchi, le confermiamo la prenotazione"
            "Gentile Dott.ssa Bianchi, le confermiamo la prenotazione per il 12/12 alle 10." to "La prenotazione",
            "Egregio Prof. Mario Rossi, la aspettiamo domani alle 9" to "La aspettiamo",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `a greeting with no sign after it takes a name, not the word that starts what the event is`() {
        // "Di danza"
        assertThat(title("Salve Saggio di danza sabato alle 17")).isEqualTo("Saggio di danza")
        assertThat(title("Ciao Marco ci vediamo domani alle 8")).isEqualTo("Ci vediamo")
        assertThat(title("Ciao Marco, saggio di danza sabato alle 17")).isEqualTo("Saggio di danza")
    }

    @Test
    fun `who an appointment is with is a name, a trade, or follows an article`() {
        val titles = mapOf(
            // "Confermare", "Remoto", "Urgenza"
            "Appuntamento da confermare il 12/12 alle 10" to "Appuntamento da confermare",
            "appuntamento da remoto giovedì alle 15" to "Appuntamento da remoto",
            "appuntamento con urgenza domani alle 9" to "Appuntamento con urgenza",
            "appuntamento dalla nonna domenica alle 12" to "Nonna",
            "appuntamento con il pediatra lunedì alle 9" to "Pediatra",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `who an appointment is with comes out of capitals as a name, and is cut as every title`() {
        // "DOTT. VERDI IL"
        val shouted = "APPUNTAMENTO CON DOTT. VERDI IL 12/12 ALLE 10"
        assertThat(read(shouted).title?.said(shouted)).isEqualTo("DOTT. VERDI=Dott. Verdi")
        assertThat(title("APPUNTAMENTO CON LA DOTT.SSA MARIA ROSSI DOMANI ALLE 10")).isEqualTo("Dott.ssa Maria Rossi")
        assertThat(title("APPUNTAMENTO DAL DENTISTA DOMANI ALLE 10")).isEqualTo("Dentista")
        // in capitals a word after "con" is no one's name by itself
        assertThat(title("APPUNTAMENTO CON URGENZA DOMANI ALLE 10")).isEqualTo("Appuntamento con urgenza")

        val long = "Appuntamento con Massimilianogiovanni Francescantonioluigi Montefeltrodellarovere " +
            "Santacrocedigerusalemme domani alle 10"
        assertThat(title(long)).isEqualTo("Massimilianogiovanni Francescantonioluigi")
    }

    @Test
    fun `in English what is said of an appointment may stand right after its date`() {
        // "Meeting", "Check-up"
        assertThat(title("Tomorrow team meeting at 10")).isEqualTo("Team meeting")
        assertThat(title("12 Dec dental check-up at 3pm")).isEqualTo("Dental check-up")
        assertThat(title("On Friday at 3pm eye test with Dr. Lee")).isEqualTo("Eye test with Dr. Lee")
    }

    @Test
    fun `an address, a link and a bracket left open are never in a title`() {
        val titles = mapOf(
            // "Scrivi a <info@example.com>"
            "Scrivi a <info@example.com> per sabato alle 17" to "Scrivi",
            "Scrivi (info@example.com) per il saggio" to "Scrivi",
            "Dettagli [https://example.com/eventi/12] per sabato alle 17" to "Dettagli",
            "Vedi \"www.example.com\" per sabato alle 17" to "Vedi",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `a subject is cleaned as a title is`() {
        val text = "Ci vediamo il 12/12 alle 10 in sede."
        val subjects = mapOf(
            "Conferma prenotazione n. 482913 https://example.com/x" to "Conferma prenotazione",
            "Prenotazione #482913 confermata" to "Prenotazione confermata",
            "Ordine nr 77 spedito" to "Ordine spedito",
            "Your booking no. 5512 is confirmed" to "Your booking is confirmed",
            "Riunione di classe (info@example.com)" to "Riunione di classe",
            "Pratica 2026118204 aperta" to "Pratica aperta",
            // nothing left: as if there were no subject
            "https://example.com/x" to "Ci vediamo in sede",
            "n. 482913" to "Ci vediamo in sede",
        )
        for ((subject, title) in subjects) {
            assertWithMessage(subject).that(title(text, subject = subject)).isEqualTo(title)
        }
    }

    @Test
    fun `the name of who sent a message is cut inside, and comes out of capitals`() {
        // "Appuntamento ·", with nothing after its dot
        val long = "Prenotazione il 12/12 alle 10 presso Supercalifragilistichespiralidosoeoltreognilimiteconosciuto"
        val title = title(long)
        assertThat(title).startsWith("Appuntamento · Supercalifragilistichespiralidoso")
        assertThat(title?.length).isEqualTo(60)

        // "Appuntamento · POLIAMBULATORIO SAN LUCA"
        val shouted = "PRENOTAZIONE CONFERMATA IL 12/12 ALLE 10 PRESSO POLIAMBULATORIO SAN LUCA"
        assertThat(read(shouted).title?.said(shouted))
            .isEqualTo("POLIAMBULATORIO SAN LUCA=Appuntamento · Poliambulatorio San Luca")
        val circle = "PRENOTAZIONE CONFERMATA IL 12/12 ALLE 10.\nOSPEDALE DI CIRCOLO"
        assertThat(title(circle)).isEqualTo("Appuntamento · Ospedale di Circolo")
        // a name's letters stay
        assertThat(
            title("PRENOTAZIONE CONFERMATA IL 12/12 ALLE 10.\nASL ESEMPIO"),
        ).isEqualTo("Appuntamento · ASL Esempio")
    }

    @Test
    fun `a picture that may label a place does not take the appointment's name for one`() {
        // each had no title, and its name as the place
        val template = "🏥 Visita cardiologica\n📅 12/12/2026 ⏰ 10:30\n📍 Via Roma 3, Milano"
        assertThat(read(template).title?.said(template)).isEqualTo("Visita cardiologica=Visita cardiologica")
        assertThat(place(template)).isEqualTo("Via Roma 3, Milano")

        val pinned = "📌 Riunione genitori giovedì alle 18"
        assertThat(title(pinned)).isEqualTo("Riunione genitori")
        assertThat(read(pinned).place).isNull()
    }

    @Test
    fun `a course is no street, and its price no title`() {
        // the place was "Corso yoga 80", the title "Euro"
        val text = "Corso yoga 80 euro, inizio lunedì alle 18"
        assertThat(read(text).place).isNull()
        assertThat(title(text)).isEqualTo("Corso yoga")
    }

    // The second round of the review: the sentence that says when

    @Test
    fun `a title made of a sentence is made of the one that holds the date`() {
        val titles = mapOf(
            // each was its text's first sentence: "Come stai", "Tutto bene, grazie", "Ho parlato con Anna"…
            "Ciao Marco, come stai? Ci vediamo giovedì alle 18 al bar." to "Ci vediamo al bar",
            "Tutto bene, grazie. Ti aspetto domani alle 15 in ufficio." to "Ti aspetto in ufficio",
            "Ho parlato con Anna. Facciamo sabato alle 11 da me?" to "Facciamo da me",
            "Buongiorno, ho ricevuto il preventivo. Possiamo sentirci lunedì alle 10?" to "Possiamo sentirci",
            "Thanks for yesterday! Let's meet on Monday at 9 at the office." to "Let's meet at the office",
            // with no date, the sentence that holds the time
            "Sono in ritardo. Arrivo alle 18 in stazione." to "Arrivo in stazione",
            // its greeting and its formula left out, as the first sentence's are
            "Tutto confermato. Gentile cliente, la aspettiamo domani alle 9." to "La aspettiamo",
            // after the date, two words at least that no preposition brings in
            "Tutto confermato. Sabato alle 17 tutti in palestra." to "Tutti in palestra",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)

        val text = "Ciao Marco, come stai? Ci vediamo giovedì alle 18."
        assertThat(read(text).title?.said(text)).isEqualTo("Ci vediamo=Ci vediamo")
    }

    @Test
    fun `a sentence that only says when and where leaves the title to the text's first`() {
        val titles = mapOf(
            "Saggio di danza. Sabato alle 17 in palestra." to "Saggio di danza",
            "Saggio di danza. Sabato alle 17." to "Saggio di danza",
            "Saggio di danza. Sabato alle 17 con i genitori." to "Saggio di danza",
            "Recital of the year. On Saturday at 5pm at the gym." to "Recital of the year",
            "Saggio di danza!\nSabato 12 dicembre alle 17, puntuali" to "Saggio di danza",
            "Riunione di condominio straordinaria\n📅 12/12/2026\n⏰ 18:00" to "Riunione di condominio straordinaria",
            // alone, it is all there is to say
            "Sabato alle 17 in palestra" to "In palestra",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `what names the appointment, who sent it and the subject still come before any sentence`() {
        assertThat(title("Come stai? La visita di controllo è andata bene. Ci vediamo giovedì alle 18"))
            .isEqualTo("Visita di controllo")
        val sent = "Centro Medico Aurora. La sua prenotazione è confermata. La aspettiamo giovedì alle 18."
        assertThat(title(sent)).isEqualTo("Appuntamento · Centro Medico Aurora")
        assertThat(title("Come stai? Ci vediamo giovedì alle 18", subject = "Saggio di fine anno"))
            .isEqualTo("Saggio di fine anno")
    }

    @Test
    fun `a count and a price are no title, and end one`() {
        // "4 persone"
        assertThat(read("sabato 12/12 ore 20:00 - 4 persone").title).isNull()
        val titles = mapOf(
            // "Lezioni": a word of the lexicon right after the figure that counts it is a count
            "Corso yoga 10 lezioni da lunedì alle 18" to "Corso yoga",
            "Corso nuoto € 120 da lunedì alle 18" to "Corso nuoto",
            "Abbonamento 3 mesi da lunedì alle 18" to "Abbonamento",
            // brought in by a preposition or an article, they are said of the thing
            "Tavolo per 4 persone sabato alle 20" to "Tavolo per 4 persone",
            "Pacchetto da 10 lezioni da lunedì alle 18" to "Pacchetto da 10 lezioni",
            "Festa per i 18 anni di Luca sabato alle 21" to "Festa per i 18 anni di Luca",
            // counted after its article, or where the sentence starts, it is the appointment still
            "le 3 lezioni di prova da lunedì alle 18" to "Lezioni di prova",
            "3 lezioni di prova da lunedì alle 18" to "Lezioni di prova",
            "2 visite questa settimana: lunedì alle 9 e giovedì alle 10" to "Visite questa settimana",
            // and a figure a date or an hour took counts nothing
            "sabato 12 riunione alle 18" to "Riunione",
            "alle 10 lezione di yoga domani" to "Lezione di yoga",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `after dopo, prima di, after and before an appointment's word names a moment`() {
        val titles = mapOf(
            // "Cena"
            "Dopo cena ci vediamo alle 9 da me" to "Ci vediamo da me",
            "Prima di cena passo da te alle 7" to "Passo da te",
            "Dopo la visita ci vediamo al bar alle 10" to "Ci vediamo al bar",
            "Dopo l'aperitivo andiamo al cinema sabato alle 9" to "Andiamo al cinema",
            "After dinner let's meet at 9 at my place" to "Let's meet at my place",
            "Before the meeting, call me tomorrow at 9" to "Call me",
            // the appointment the text does name
            "Dopo la visita, controllo il 15/12 alle 9" to "Controllo",
            "Cena dopo il cinema sabato alle 9" to "Cena",
            // an ordinal, and no moment
            "prima visita lunedì alle 9" to "Prima visita",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }

    @Test
    fun `a title keeps its two quotes, ends on no preposition, and an evening that is somebody's`() {
        val titles = mapOf(
            "Webinar \"Kotlin 2.4\" il 14/01/2027 alle 17:00" to "Webinar \"Kotlin 2.4\"",
            "Webinar “Kotlin 2.4” il 14/01/2027 alle 17 su Zoom" to "Webinar “Kotlin 2.4” su Zoom",
            "Visita guidata agli Uffizi, 2 gennaio, 10:00" to "Visita guidata",
            "Parents' evening Thursday 14 January 6pm" to "Parents' evening",
            "treno delle 8.10 di domani" to "Treno",
        )
        for ((text, title) in titles) assertWithMessage(text).that(title(text)).isEqualTo(title)
    }
}
