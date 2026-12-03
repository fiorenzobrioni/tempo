package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.NumericDateOrder

/**
 * A message and what its reading must give. [date], [start], [end] and [length] are written as
 * [said] writes them, "12/12/2026=2026-12-12": the words read and their value. [alternatives] are
 * the other dates' values, in order; [notes] the notes' names. [title] is written the same way,
 * with nothing before the "=" when the title is no single run of the text; [place] is its words,
 * which are the text's own.
 */
class TextCase(
    val name: String,
    val text: String,
    val today: String = "2026-12-03",
    val order: NumericDateOrder = NumericDateOrder.DAY_MONTH,
    val date: String? = null,
    val start: String? = null,
    val end: String? = null,
    val length: String? = null,
    val alternatives: List<String> = emptyList(),
    val notes: Set<String> = emptySet(),
    val title: String? = null,
    val place: String? = null,
) {
    override fun toString(): String = name
}

/**
 * Messages in the shapes real ones have (PLANNING.md §4.8), every one invented: no real person's,
 * clinic's or company's name, no template copied. Read on Thursday 3 December 2026 unless a case
 * says another day.
 */
val TextCorpus: List<TextCase> = listOf(
    TextCase(
        name = "a public health booking",
        text = "Gentile assistito, si conferma la prenotazione della prestazione VISITA CARDIOLOGICA per il giorno " +
            "12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3. Per disdire entro 48 ore " +
            "dall'appuntamento chiamare il numero verde 800.123.123. Codice prenotazione 2026/004512.",
        date = "12/12/2026=2026-12-12",
        start = "10:30=10:30",
        title = "VISITA CARDIOLOGICA=Visita cardiologica",
        place = "Poliambulatorio San Luca, Via Roma 3",
    ),
    TextCase(
        name = "a dentist's reminder",
        text = "Studio Dentistico Bianchi: Le ricordiamo l'appuntamento di giovedì 10 dicembre alle ore 15.30 con il " +
            "Dott. Verdi. Per spostare l'appuntamento chiami lo 02 1234567.",
        date = "giovedì 10 dicembre=2026-12-10",
        start = "15.30=15:30",
        // who the appointment is with, said after its date and its time
        title = "Dott. Verdi=Dott. Verdi",
    ),
    TextCase(
        name = "a hairdresser's confirmation",
        text = "Ciao Anna! Ti confermo taglio e piega per sabato alle 11 😊 Se non riesci avvisami entro domani. " +
            "Salone Riflessi",
        date = "sabato=2026-12-05",
        start = "11=11:00",
        alternatives = listOf("2026-12-04"),
        // no word of the lexicon: the first sentence, without its greeting, its formula and its date
        title = "taglio e piega=Taglio e piega",
    ),
    TextCase(
        name = "a car service",
        text = "Autofficina Rossi: il tagliando della sua Panda è fissato per martedì 15/12 dalle 8:30 alle 12:00. " +
            "Riconsegna prevista in giornata. Info 0123 456789",
        date = "martedì 15/12=2026-12-15",
        start = "8:30=08:30",
        end = "12:00=12:00",
        title = "tagliando della sua Panda=Tagliando della sua Panda",
    ),
    TextCase(
        name = "a restaurant's booking",
        text = "Trattoria Da Pino: confermiamo il tavolo per 4 persone domani sera alle 20:30. A presto!",
        date = "domani=2026-12-04",
        start = "20:30=20:30",
        title = "Trattoria Da Pino: confermiamo il tavolo per 4 persone=" +
            "Trattoria Da Pino: confermiamo il tavolo per 4 persone",
    ),
    TextCase(
        name = "a school meeting",
        text =
        "Si comunica che i colloqui con i docenti della classe 2B si terranno lunedì 14 dicembre 2026 dalle ore " +
            "16.00 alle ore 18.30 presso l'aula magna. Prenotazione sul registro elettronico " +
            "entro venerdì 11 dicembre.",
        date = "lunedì 14 dicembre 2026=2026-12-14",
        start = "16.00=16:00",
        end = "18.30=18:30",
        alternatives = listOf("2026-12-11"),
        title = "colloqui con i docenti=Colloqui con i docenti",
        place = "aula magna",
    ),
    TextCase(
        name = "a courier's window",
        text =
        "Il tuo pacco n. 5543210987 è in consegna domani, 4 dicembre, tra le 9 e le 13. Segui la spedizione su " +
            "https://tracking.example.com/2026/12/04/5543210987",
        date = "4 dicembre=2026-12-04",
        start = "9=09:00",
        end = "13=13:00",
        title = "consegna=Consegna",
    ),
    TextCase(
        name = "a friend on WhatsApp",
        text = "ci vediamo giovedì alle 8 da Marco",
        today = "2026-11-30",
        date = "giovedì=2026-12-03",
        start = "8=08:00",
        // the sentence around its date and its time: no one run of the text
        title = "=Ci vediamo da Marco",
    ),
    TextCase(
        name = "a UK surgery",
        text = "Your appointment is on Thu 12 Dec at 10:30 at Elm Road Surgery. Please arrive 10 minutes early. " +
            "To cancel call 020 7946 0958.",
        today = "2024-12-02",
        date = "Thu 12 Dec=2024-12-12",
        start = "10:30=10:30",
        title = "Elm Road Surgery=Appointment · Elm Road Surgery",
        place = "Elm Road Surgery",
    ),
    TextCase(
        name = "a US dentist",
        text = "Reminder: your cleaning with Dr. Lee is on 12/5 at 3pm. Reply C to confirm. Bright Smile Dental " +
            "(555) 123-4567",
        order = NumericDateOrder.MONTH_DAY,
        date = "12/5=2026-12-05",
        start = "3pm=15:00",
        alternatives = listOf("2027-05-12"),
        title = "your cleaning with Dr. Lee=Your cleaning with Dr. Lee",
    ),
    TextCase(
        name = "a meeting email",
        text = "Hi team,\nour quarterly review is on Tuesday, December 15 from 2:30pm to 4pm in room 4B. Please read " +
            "the attached deck before Monday.\nThanks",
        order = NumericDateOrder.MONTH_DAY,
        date = "Tuesday, December 15=2026-12-15",
        start = "2:30pm=14:30",
        end = "4pm=16:00",
        alternatives = listOf("2026-12-07"),
        title = "our quarterly review=Our quarterly review",
        place = "room 4B",
    ),
    TextCase(
        name = "a one-time code",
        text = "Il tuo codice è 482913, valido 10 minuti. Non condividerlo con nessuno.",
        notes = setOf("NoDate"),
        // the code is never in a title
        title = "Il tuo codice=Il tuo codice",
    ),
    TextCase(
        name = "a bank's movement",
        text = "Banca Esempio: addebito carta di 45,90 EUR presso SUPERMERCATO ROSSI il 02/12 ore 18:42. " +
            "Disponibilità residua 1.234,56 EUR.",
        date = "02/12=2026-12-02",
        start = "18:42=18:42",
        // the figures' other reading, the 12th of February
        alternatives = listOf("2027-02-12"),
        notes = setOf("Past"),
        title = "Banca Esempio: addebito carta di 45,90 EUR=Banca Esempio: addebito carta di 45,90 EUR",
        place = "SUPERMERCATO ROSSI",
    ),
    TextCase(
        name = "an offer with no date",
        text = "Solo per te: 20% di sconto su tutta la collezione inverno! Passa in negozio o ordina al 333 1234567. " +
            "Offerta valida fino a esaurimento scorte.",
        notes = setOf("NoDate"),
        title = "Solo per te: 20% di sconto su tutta la collezione inverno=" +
            "Solo per te: 20% di sconto su tutta la collezione inverno",
    ),
    TextCase(
        name = "a booking with emoji labels",
        text = "Prenotazione n. 2026-118204 confermata ✅\n\n" +
            "🗓️ 14/01/2027 ⏰ 09:15\n" +
            "📍 via Garibaldi 12, Torino\n\n" +
            "Si presenti con *20 minuti* di anticipo.\n" +
            "Disdetta entro 48h prima: https://prenota.example.org/d/2027/01/14\n" +
            "📞 800.11.22.33 - 800.44.55.66\n\n" +
            "Centro Medico Aurora",
        date = "14/01/2027=2027-01-14",
        start = "09:15=09:15",
        // which visit the message does not say: the weak word, with who signed it
        title = "Centro Medico Aurora=Appuntamento · Centro Medico Aurora",
        place = "via Garibaldi 12, Torino",
    ),
    TextCase(
        name = "a workshop's with word labels",
        text = "Officina Bianchi\n" +
            "Data: 18/12/2026\n" +
            "Orario: dalle 8:00 alle 9:00\n" +
            "Indirizzo: corso Italia 45, Bergamo\n" +
            "Tel. 035 123456\n" +
            "Pratica: 77/2026",
        date = "18/12/2026=2026-12-18",
        start = "8:00=08:00",
        end = "9:00=09:00",
        title = "Officina Bianchi=Officina Bianchi",
        place = "corso Italia 45, Bergamo",
    ),
    TextCase(
        name = "a courier's with word labels",
        text = "Parcel update\n" +
            "Date: Monday, December 7\n" +
            "Time: 9am - 1pm\n" +
            "Address: 22 Mill Lane, Leeds\n" +
            "Phone: 0113 496 0123\n" +
            "Tracking code: ZX-204-118",
        date = "Monday, December 7=2026-12-07",
        start = "9am=09:00",
        end = "1pm=13:00",
        title = "Parcel update=Parcel update",
        place = "22 Mill Lane, Leeds",
    ),
    TextCase(
        name = "a chat with decorative emoji",
        text = "🎉🎂 Sabato festa a sorpresa per Giulia!! 🥳 alle 21 da noi, porta da bere 🍷",
        date = "Sabato=2026-12-05",
        start = "21=21:00",
        title = "festa a sorpresa per Giulia=Festa a sorpresa per Giulia",
    ),
    TextCase(
        name = "a message of one line with its phone number first",
        text = "ASL Esempio - Tel: 0123 456789. Promemoria: vaccinazione il 9 dicembre, ore 8.45, durata 15 minuti. " +
            "Portare la tessera sanitaria n. 80380001234567890123.",
        date = "9 dicembre=2026-12-09",
        start = "8.45=08:45",
        length = "15 minuti=PT15M",
        title = "vaccinazione=Vaccinazione",
    ),
    TextCase(
        name = "a visit said in words",
        text = "Buongiorno signora, la dottoressa la aspetta dopodomani nel pomeriggio, mi faccia sapere se va bene",
        date = "dopodomani=2026-12-05",
        notes = setOf("NoTime", "VagueTime"),
        title = "la dottoressa la aspetta=La dottoressa la aspetta",
    ),
)
