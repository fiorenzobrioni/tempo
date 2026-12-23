package com.callbackdev.tempo.core.domain.text

/** The language a word of the lexicon is in: it says how its title is put together. */
internal enum class Tongue {
    ITALIAN,
    ENGLISH,
}

/**
 * The words a title and a place are read by (PLANNING.md §4.8, «The title» and «The place»),
 * Italian and English together, each written as [TextTokens] folds the text: lower case, no
 * accents. Small and general, as [TextLabels]: no sender's wording in it.
 */
internal object TextLexicon {
    /** What an appointment is called: the word is the title, with what is said of it. */
    val appointments: Map<String, Tongue> = buildMap {
        (
            "visita visite controllo controlli esame esami ecografia ecografie prelievo prelievi analisi " +
                "vaccinazione vaccinazioni terapia terapie colloquio colloqui riunione riunioni incontro incontri " +
                "lezione lezioni udienza udienze cena pranzo aperitivo tagliando revisione consegna ritiro"
            ).split(' ').forEach { put(it, Tongue.ITALIAN) }
        (
            "visit checkup exam scan test meeting interview class hearing dinner lunch delivery pickup service"
            ).split(' ').forEach { put(it, Tongue.ENGLISH) }
    }

    /**
     * Of [appointments], the evening's: an hour from 7 to 11 said for one is the evening's ("cena alle
     * 8"), where the text does not say otherwise. A lunch needs none: noon and one are where they are.
     */
    val evenings: Set<String> = setOf("cena", "aperitivo", "dinner")

    /** Written with a dash between its two words: "check-up", "pick-up". */
    val twoWords: Map<String, String> = mapOf("check" to "up", "pick" to "up")

    /** Of those, the ones written in two words too: "check up". "pick up" in two words is what one does. */
    val spacedTwoWords: Set<String> = setOf("check")

    /**
     * After an appointment's word, what makes it a verb when a thing follows and no date: "visita il
     * sito", "consegna il pacco", "visit our showroom". Each language has its own: after an Italian
     * word "a" brings in a place ("cena a casa mia"), and is no article.
     */
    fun beforeObject(tongue: Tongue): Set<String> = when (tongue) {
        Tongue.ITALIAN -> italianObjects
        Tongue.ENGLISH -> englishObjects
    }

    private val italianObjects = setOf("il", "lo", "la", "i", "gli", "le", "l", "un", "uno", "una")
    private val englishObjects = setOf("the", "a", "an", "our")

    /**
     * In Italian, between an appointment's word and where it is: "cena a casa mia", "visita a
     * domicilio", "pranzo a Roma".
     */
    val towards: Set<String> = setOf("a", "ad")

    /**
     * Beside an appointment's word, what says it is one that was: "la cena di ieri", "la riunione
     * scorsa", "yesterday's dinner". It is not the one the text proposes.
     */
    val gone: Set<String> = setOf("ieri", "scorso", "scorsa", "passato", "passata", "yesterday")

    /**
     * Before an appointment's word, what makes of it a moment something else is said by: "dopo cena",
     * "after the meeting", "before lunch". "prima di" does too, and is read with its "di".
     */
    val beforeMoment: Set<String> = setOf("dopo", "after", "before")

    /**
     * What brings in where, with whom or how, after a sentence has said when: "…in palestra", "…da
     * me", "…con i genitori", "…at the gym". Words so brought in are no title a sentence makes while
     * another sentence has one.
     */
    val tails: Set<String> = (
        "in a ad al allo alla all ai agli alle da dal dallo dalla dall dai dagli dalle con presso nel nello nella " +
            "nell nei negli nelle su sul sullo sulla sull sui sulle tra fra per di del dello della dell dei delle " +
            "davanti dentro fuori vicino at in on to with for by from near inside outside"
        ).split(' ').toSet()

    /** After "last", what makes it a time that was: "last week's meeting", "dinner last night". */
    val lastSpans: Set<String> = setOf("night", "week", "month", "year", "time", "weekend")

    /** Before a part of the day, how far into it: "nel tardo pomeriggio", "in prima serata", "early morning". */
    val dayparts: Set<String> = setOf("tardo", "tarda", "primo", "prima", "pieno", "piena", "late", "early", "mid")

    /**
     * How a note starts, after a picture that may also label a place: "📌 IMPORTANTE", "📌 Promemoria".
     * What follows is no place.
     */
    val notes: Set<String> = (
        "importante attenzione nota nb promemoria avviso avvisi urgente ricorda ricordati ricordatevi " +
            "important note notice reminder attention warning urgent remember"
        ).split(' ').toSet()

    /** After a comma, what a place goes on with besides a street or a name: "…, padiglione B, piano 2". */
    val placeDetails: Set<String> = (
        "padiglione piano scala interno ingresso edificio palazzina reparto sportello aula sala stanza floor room " +
            "building entrance level suite unit wing gate"
        ).split(' ').toSet()

    /** People by their trade: the one the reader goes to is the title. */
    val trades: Set<String> = (
        "dentista medico oculista pediatra parrucchiere parrucchiera barbiere estetista veterinario veterinaria " +
            "commercialista notaio avvocato dentist doctor gp hairdresser vet accountant lawyer"
        ).split(' ').toSet()

    /**
     * What a trade's word may follow and still be the person: "dal dentista", "the dentist". After
     * any other word it says what something is ("certificato medico").
     */
    val beforeTrade: Set<String> = (
        "il lo la l un uno una dal dallo dalla dall del dello della dell al allo alla all mio mia tuo tua suo sua " +
            "nostro nostra vostro vostra con da per di e o the a an my your our his her at to with for and or see"
        ).split(' ').toSet()

    /**
     * Words that say there is an appointment and not which: alone they are no title, with the
     * place that sent them they are «Appuntamento · X».
     */
    val weak: Map<String, Tongue> = mapOf(
        "prenotazione" to Tongue.ITALIAN,
        "appuntamento" to Tongue.ITALIAN,
        "booking" to Tongue.ENGLISH,
        "reservation" to Tongue.ENGLISH,
        "appointment" to Tongue.ENGLISH,
    )

    /** The weak words that say who the reader meets: "appuntamento con X", "appointment with X". */
    val meetings: Set<String> = setOf("appuntamento", "appointment")

    /** After a meeting's word, what brings in the person. */
    val withWhom: Set<String> = setOf("con", "da", "dal", "dallo", "dalla", "dall", "with")

    /** Of [withWhom], the ones that hold their article: "dal dentista", "dalla nonna". */
    val withArticle: Set<String> = setOf("dal", "dallo", "dalla", "dall")

    /** The title a weak word makes with the place that sent it, in the language of the word read. */
    fun appointment(tongue: Tongue): String = when (tongue) {
        Tongue.ITALIAN -> "Appuntamento"
        Tongue.ENGLISH -> "Appointment"
    }

    /**
     * Between an appointment's word and what is said of it: "esame del sangue", "cena con Marco",
     * "meeting with Sarah".
     */
    val linkers: Set<String> = (
        "di del dello della dei degli delle dell d con da dal dallo dalla dall of with"
        ).split(' ').toSet()

    /** After a linker, before the word it brings in: "della sua Panda", "with the team". */
    val articles: Set<String> = (
        "il lo la i gli le l un uno una mio mia tuo tua suo sua nostro nostra vostro vostra the a an my your our"
        ).split(' ').toSet()

    /** In Italian, said before the appointment's word: "prima visita", "seconda dose". */
    val ordinals: Set<String> = setOf("prima", "primo", "seconda", "secondo", "terza", "terzo")

    /**
     * What ends what is said of an appointment: the words that bring in a date, a time or a place,
     * and the verbs a sentence goes on with ("la visita è fissata", "the meeting starts").
     */
    val afterTitle: Set<String> = (
        "il lo la i gli le l un uno una a ad al allo alla all ai agli alle in nel nello nella nell nei negli nelle " +
            "su sul sullo sulla sull sui sugli sulle per tra fra " +
            "presso e ed o che non ci vi ti mi si se ma ok va ha hanno sono era sara saranno avra avverra terra " +
            "terranno inizia iniziera comincia finisce termina parte dura durera viene verra resta rimane salta " +
            "slitta fissato fissata fissati fissate confermato confermata confermati confermate previsto prevista " +
            "previsti previste prenotato prenotata programmato programmata spostato spostata anticipato anticipata " +
            "posticipato posticipata rinviato rinviata annullato annullata cancellato cancellata partire " +
            "ore oggi qui li dopo prima " +
            "the an on at in for to from by is are was will has have had starts begins ends takes and or but if " +
            "that this next your our my scheduled booked confirmed moved cancelled canceled rescheduled please"
        ).split(' ').toSet()

    /**
     * In English what is said of an appointment comes before its word ("dental check-up", "team
     * meeting"). These never are it: the words of a sentence that is about something else.
     */
    val beforeTitle: Set<String> = (
        "i we you they he she it us me them have has had having will would can could should must may might do does " +
            "did don t s re ll ve m is are am be been was were let lets see seeing got get getting need needs want " +
            "wants please hi hello hey dear reminder confirm confirmed confirming booked scheduled rescheduled " +
            "about regarding re fwd for of to at on in with and or but not no if when after before during until " +
            "from by as so then than new next upcoming another each every any some all both attend attending join " +
            "joining grab having doing make making book booking schedule cancel cancelled missed miss forget " +
            "ho hai abbiamo avete c ce sei siamo fare faccio fai facciamo devo devi deve dobbiamo vado vai andiamo " +
            "poi anche ricordati ricorda ricordo con domani"
        ).split(' ').toSet()

    /** What an English title's words may stand after: "your eye test", "the team meeting". */
    val determiners: Set<String> = setOf("your", "the", "a", "an", "our", "my", "this", "that", "his", "her", "their")

    /** The first word of a greeting: it and the name after it are no title ("Gentile assistito,", "Hi team,"). */
    val greetings: Set<String> = (
        "ciao salve buongiorno buonasera buondi gentile gentilissimo gentilissima egregio spettabile caro cara " +
            "carissimo carissima hi hello hey dear"
        ).split(' ').toSet()

    /** Who a greeting is to, when it is no name: "Gentile assistito,", "Buongiorno signora,", "Hi team,". */
    val addressees: Set<String> = (
        "signora signore signori assistito assistita cliente clienti paziente utente socio socia collega colleghi " +
            "ragazzi ragazze tutti tutte a genitori famiglia team all everyone there guys folks"
        ).split(' ').toSet()

    /**
     * How a reminder opens, each a run of words: what follows is what it is about. The longest are
     * tried first.
     */
    val formulas: List<List<String>> = listOf(
        "this is a friendly reminder",
        "this is a reminder",
        "this is to confirm",
        "we are pleased to confirm",
        "just a reminder",
        "friendly reminder",
        "a reminder",
        "reminder",
        "we confirm",
        "please note",
        "con la presente",
        "le ricordiamo",
        "ti ricordiamo",
        "vi ricordiamo",
        "le ricordo",
        "ti ricordo",
        "vi ricordo",
        "si ricorda",
        "ricordiamo",
        "promemoria",
        "le confermiamo",
        "ti confermiamo",
        "vi confermiamo",
        "le confermo",
        "ti confermo",
        "vi confermo",
        "si conferma",
        "le comunichiamo",
        "si comunica",
        "la informiamo",
        "ti informiamo",
    ).map { it.split(' ') }.sortedByDescending { it.size }

    /** After a formula, before what it is about: "Si ricorda che", "This is a reminder that". */
    val afterFormula: Set<String> = setOf("che", "that", "of", "about")

    /**
     * A place of care or business by its first word, or in English its last ("Elm Road Surgery"): with
     * a capital it starts, or ends, the name of who sent the message.
     */
    val care: Set<String> = (
        "ospedale clinica poliambulatorio ambulatorio centro studio laboratorio asl asst ats ausl farmacia officina " +
            "autofficina salone hospital clinic surgery practice centre center garage"
        ).split(' ').toSet()

    /** Of [care], the ones that are a name's letters: written in capitals wherever they stand. */
    val initials: Set<String> = setOf("asl", "asst", "ats", "ausl")

    /** Inside a name, the words written small even where the name has its capitals: "Ospedale di Circolo". */
    val small: Set<String> = "di del dello della dei degli delle dell d de e of and".split(' ').toSet()

    /** After a greeting's name, what makes it no name: the word starts what the event is ("Salve Saggio di danza"). */
    val ofWords: Set<String> = "di del dello della dei degli delle dell d of".split(' ').toSet()

    /** Inside a name, between two of its words: "Ospedale di Circolo", "Casa di Cura", "Hospital of St John". */
    val particles: Set<String> = (
        "di del dello della dei degli delle dell d de e san santa santo s st of the and for"
        ).split(' ').toSet()

    /** Written with a full stop that ends no sentence: "Dott. Verdi", "S. Luca", "P.zza", "n. 3". */
    val abbreviations: Set<String> = (
        "dott dr dottssa prof sig sigra sra avv ing arch geom rag mr mrs ms st s n nr p pza v c loc tel art ecc etc"
        ).split(' ').toSet()

    /** A title before a name, the name's first word: "appuntamento con il Dott. Verdi". */
    val honorifics: Set<String> = (
        "dott dottor dottore dottoressa dr prof professor professoressa sig signor signora avv ing mr mrs ms"
        ).split(' ').toSet()

    /** No one to meet: "appuntamento con noi", "appointment with us". */
    val pronouns: Set<String> = setOf("noi", "voi", "lei", "lui", "loro", "te", "me", "us", "you", "them", "him", "her")

    /**
     * The words that bring in a date, a time or a place, or hang where one was: taken out of a
     * title with it ("è fissato per", "is on", "alle ore").
     */
    val glue: Set<String> = (
        "il lo l i le del dell della delle di dal dall al all alle alla ore ora h per nel nella nell in su " +
            "entro verso tra fra dalle giorno data a ad da e ed o si terra terranno sara fissato fissata " +
            "previsto prevista confermato confermata prenotato prenotata programmato programmata " +
            "on at from by of the this next for until till to is are and or will be booked scheduled confirmed"
        ).split(' ').toSet()

    /** Where a place said after "presso" ends when no full stop does: the sentence goes on about something else. */
    val afterPlace: Set<String> = (
        "con per che dove e ed se ma o with for and where to please if but or"
        ).split(' ').toSet()

    /** Before a street's word, what makes it a place with no number after it: "in via Roma". */
    val beforeStreet: Set<String> = setOf("in", "a", "ad", "di")

    /** A room by its word, after "in": "in room 4B", "in aula 3", "nella sala riunioni". */
    val rooms: Set<String> = setOf("room", "aula", "sala", "stanza")

    /** After "at", a capital that is no place: "at Christmas". */
    val notPlaces: Set<String> = setOf("christmas", "easter", "home", "least", "most", "last", "first", "all", "once")

    /** Before an email's subject, what a reply or a forward adds. */
    val subjectPrefixes: Set<String> = setOf("re", "r", "fwd", "fw", "i", "rif", "aw", "tr")

    /** In a subject, what brings in the number of something: it and its number are no part of a title. */
    val subjectNumbers: Set<String> = setOf("n", "n.", "n°", "nr", "nr.", "no.", "num", "num.", "numero", "#")

    /** After "presso", who is no place by themselves: "presso di noi", "presso di voi". */
    val noPlace: Set<String> = pronouns + setOf("di", "da")
}
