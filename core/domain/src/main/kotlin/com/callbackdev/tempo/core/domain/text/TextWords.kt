package com.callbackdev.tempo.core.domain.text

import java.time.DayOfWeek

/** A part of the day a word names: it says which half of the clock an hour is in, and alone it is never an hour. */
internal enum class Daypart {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT,
    ;

    /**
     * [hour] as written, moved to this part of the day: "9 di sera" is 21, "3 di notte" stays 3, and
     * "12 di notte" is midnight.
     */
    fun hour(hour: Int): Int = when (this) {
        MORNING -> hour

        AFTERNOON, EVENING -> if (hour in 1..11) hour + 12 else hour

        NIGHT -> when (hour) {
            12 -> 0
            in 7..11 -> hour + 12
            else -> hour
        }
    }
}

/**
 * The words the reading of a text knows, Italian and English together: a message in one language
 * is read on a phone set to the other (PLANNING.md §4.8). Every word is written as [TextTokens]
 * folds the text: lower case, no accents.
 */
internal object TextWords {
    val months: Map<String, Int> = numbered(
        "gennaio gen genn january jan",
        "febbraio feb febb february",
        "marzo mar march",
        "aprile apr april",
        "maggio mag may",
        "giugno giu june jun",
        "luglio lug july jul",
        "agosto ago august aug",
        "settembre set sett september sep sept",
        "ottobre ott october oct",
        "novembre nov november",
        "dicembre dic december dec",
    )

    /** A month's short name, which may carry its full stop: "12 dic.", "Dec. 12". */
    fun isShortMonth(word: String): Boolean = word.length <= 4 && word !in setOf("may", "june", "july")

    val weekdays: Map<String, DayOfWeek> = numbered(
        "lunedi monday",
        "martedi tuesday",
        "mercoledi wednesday",
        "giovedi thursday",
        "venerdi friday",
        "sabato saturday",
        "domenica sunday",
    ).mapValues { DayOfWeek.of(it.value) }

    /** Read only beside a date ("gio 12/12", "Thu 12 Dec"): alone they are other words ("sat", "sun", "mar"). */
    val shortWeekdays: Map<String, DayOfWeek> = numbered(
        "lun mon",
        "mar tue tues",
        "mer wed weds",
        "gio thu thur thurs",
        "ven fri",
        "sab sat",
        "dom sun",
    ).mapValues { DayOfWeek.of(it.value) }

    /** Before a weekday: every one of them, not the next. */
    val habit = setOf("ogni", "every", "each", "i")

    /** Beside a weekday: one that is gone. */
    val gone = setOf("scorso", "scorsa", "passato", "last")

    /** Before a weekday, and part of how it is said: "next Monday", "questo sabato". */
    val coming = setOf("next", "this", "prossimo", "questo")

    val numbers: Map<String, Int> = numbered(
        "un uno una a an one",
        "due two",
        "tre three",
        "quattro four",
        "cinque five",
        "sei six",
        "sette seven",
        "otto eight",
        "nove nine",
        "dieci ten",
        "undici eleven",
        "dodici twelve",
    ) + mapOf(
        "quindici" to 15,
        "fifteen" to 15,
        "venti" to 20,
        "twenty" to 20,
        "venticinque" to 25,
        "trenta" to 30,
        "thirty" to 30,
        "quarantacinque" to 45,
        "sessanta" to 60,
        "sixty" to 60,
        "novanta" to 90,
        "ninety" to 90,
    )

    /** An hour said in a word after "alle": Italian only, where "alle" can be nothing but an hour's. */
    val italianHours: Map<String, Int> = numbered(
        "una",
        "due",
        "tre",
        "quattro",
        "cinque",
        "sei",
        "sette",
        "otto",
        "nove",
        "dieci",
        "undici",
        "dodici",
    )

    /** A day from today, and the part of it the word names. */
    val relativeDays: Map<String, Pair<Long, Daypart?>> = mapOf(
        "oggi" to (0L to null),
        "today" to (0L to null),
        "domani" to (1L to null),
        "tomorrow" to (1L to null),
        "dopodomani" to (2L to null),
        "stasera" to (0L to Daypart.EVENING),
        "tonight" to (0L to Daypart.EVENING),
        "stamattina" to (0L to Daypart.MORNING),
        "stamani" to (0L to Daypart.MORNING),
        "domattina" to (1L to Daypart.MORNING),
    )

    /** The parts of a day as said alone: shown as found, never an hour (rule 7). */
    val vague: Map<String, Daypart> = mapOf(
        "mattina" to Daypart.MORNING,
        "mattinata" to Daypart.MORNING,
        "mattino" to Daypart.MORNING,
        "morning" to Daypart.MORNING,
        "pomeriggio" to Daypart.AFTERNOON,
        "afternoon" to Daypart.AFTERNOON,
        "sera" to Daypart.EVENING,
        "serata" to Daypart.EVENING,
        "evening" to Daypart.EVENING,
    )

    /** The parts of a day after an hour: "alle 9 di sera", "at 9 in the evening", "alle 2 di notte". */
    val afterHour: Map<String, Daypart> = vague + mapOf("notte" to Daypart.NIGHT, "night" to Daypart.NIGHT)

    /** Before a part of the day, a greeting or a habit: "buona serata", "every morning". */
    val notVague = setOf("buon", "buona", "good", "ogni", "every")

    /**
     * A span of days after "tra", "fra" or "in": how many days one unit is, or -1 for months. "sett"
     * is weeks there ("tra 2 sett"), where no September can stand.
     */
    val italianSpans = mapOf(
        "giorno" to 1,
        "giorni" to 1,
        "gg" to 1,
        "settimana" to 7,
        "settimane" to 7,
        "sett" to 7,
        "mese" to -1,
        "mesi" to -1,
    )
    val englishSpans = mapOf("day" to 1, "days" to 1, "week" to 7, "weeks" to 7, "month" to -1, "months" to -1)

    /** A length's unit, in minutes. */
    val minutes = mapOf(
        "minuti" to 1,
        "minuto" to 1,
        "min" to 1,
        "mins" to 1,
        "minute" to 1,
        "minutes" to 1,
        "ora" to 60,
        "ore" to 60,
        "h" to 60,
        "hr" to 60,
        "hrs" to 60,
        "hour" to 60,
        "hours" to 60,
    )

    /** The words a length needs before it (rule 6): without one, "20 minuti" is how early to arrive. */
    val lengthWords = setOf("durata", "dura", "durera", "per", "for", "lasting", "lasts", "length", "duration")
    val lengthFillers = setOf(
        "circa", "di", "prevista", "stimata", "massima", "about", "around", "approximately", "of", "is",
    )

    /** After an amount of time, what makes it a notice and not a length: "15 minuti prima". */
    val early = setOf("prima", "early", "earlier", "before", "anticipo")

    /**
     * Words that make the date after them a deadline, which gives way to any other date (rule 4), and
     * how many words back from the date each is still heard: "by" and "before" only right before it.
     */
    val deadline: Map<String, Int> = mapOf(
        "entro" to 5,
        "disdetta" to 6,
        "disdire" to 6,
        "annullare" to 6,
        "scadenza" to 6,
        "scade" to 6,
        "cancel" to 6,
        "deadline" to 6,
        "by" to 2,
        "before" to 2,
    )

    /** Before a number, what makes it a number of something and never a date or a time (rule 10). */
    val numberNames = setOf(
        "n", "nr", "num", "numero", "prot", "protocollo", "pratica", "codice", "code", "ref", "rif", "id", "pin", "otp",
    )
    val numberFillers = setOf(
        "di",
        "prenotazione",
        "pratica",
        "ordine",
        "cliente",
        "fiscale",
        "conferma",
        "spedizione",
        "booking",
        "order",
        "reference",
        "confirmation",
        "tracking",
        "ticket",
    )

    val currencies = setOf("euro", "eur", "euros", "usd", "gbp", "chf", "dollari", "dollars", "pounds", "sterline")

    /** Before two figures with a dot, what makes them a price and no hour: "Ticket 20.00", "totale: 15.50". */
    val prices = setOf(
        "ticket", "costo", "prezzo", "totale", "tariffa", "quota", "saldo", "acconto", "caparra", "pagare",
        "cost", "price", "total", "fee", "fare", "deposit", "pay",
    )

    /** What a booking counts, when there are several: "4 persone", "2 adulti", "3 tickets". */
    private val counted = setOf(
        "persone", "people", "adulti", "adults", "bambini", "children", "kids", "ospiti", "guests",
        "partecipanti", "pax", "posti", "seats", "coperti", "biglietti", "tickets", "notti", "nights",
    )

    /** After a figure, what it counts: never the day of a month or an hour. */
    val units = minutes.keys + italianSpans.keys + englishSpans.keys + counted + setOf(
        "persona",
        "adulto",
        "bambino",
        "ospite",
        "posto",
        "biglietto",
        "anni",
        "anno",
        "years",
        "year",
        "volte",
        "times",
        "piano",
        "km",
        "kg",
        "st",
        "nd",
        "rd",
        "th",
    )

    /**
     * After two figures, what makes them a count of one or the other and no date: "10/15 minuti",
     * "3/4 persone", "2/3 giorni". Several of something, so in the plural: "il 25/12 giorno di
     * festa" keeps its date. "ore" is here, and after a date it may bring in the hour instead
     * ("12/12 ore 10"): the reading asks.
     */
    val several = setOf(
        "minuti", "min", "mins", "minutes", "ore", "hours", "hrs", "giorni", "gg", "days", "settimane", "weeks",
        "mesi", "months", "anni", "years", "volte", "times", "km", "kg",
    ) + counted

    /** Before "alle", what makes it "to the" and brings in no hour: "grazie alle 3 colleghe". */
    val notAnHour = setOf("grazie", "insieme", "rispetto", "merito", "base", "riferimento")

    /** A street's word: the figures of "via XX Settembre 20" and "piazza 4 Novembre" are no date. */
    val streets = setOf("via", "viale", "piazza", "piazzale", "corso", "largo", "vicolo", "strada", "lungomare")

    /**
     * After "il 12", what lets the 12 be a day by itself: the end of a sentence, an hour's words, a
     * part of the day, or a few plain words ("il 12 c'è la recita", "il 14 c.m.", "il 14 p.v.").
     * Anything else and the figure counts something.
     */
    val afterDay = setOf(
        "alle",
        "all",
        "ore",
        "dalle",
        "h",
        "a",
        "verso",
        "at",
        "e",
        "o",
        "va",
        "ok",
        "non",
        "ci",
        "si",
        "da",
        "con",
        "presso",
        "c",
        "p",
    ) + vague.keys

    /** The words of a date or a time: a capital on one of them is not a street's ("at 3 Tomorrow"). */
    fun isKnown(word: String): Boolean =
        word in weekdays || word in months || word in vague || word in relativeDays || word in shortWeekdays

    private fun numbered(vararg names: String): Map<String, Int> = buildMap {
        names.forEachIndexed { index, line -> line.split(' ').forEach { put(it, index + 1) } }
    }
}
