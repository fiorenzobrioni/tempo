package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.Found

/** How a place was said: it decides what the place may also be (the name of who sent the message). */
internal enum class PlaceForm {
    /** After its label, the rest of the line whatever it says: "📍 Ospedale San Luca", "Indirizzo: …". */
    LABELLED,

    /** After "presso" or "c/o". */
    AT,

    /** After "at": a name written with capitals, "at Elm Road Surgery". */
    NAMED,

    /** A street and its number: "via Roma 3, Milano". */
    STREET,

    /** A room: "in room 4B", "in aula 3". */
    ROOM,
}

/**
 * A place read: its own words from one token until another. [intro] is where the words that bring
 * it in start ("presso", "in", its label), which go with it when it is taken out of a sentence.
 */
internal class PlaceFound(val from: Int, val to: Int, val intro: Int, val place: Found<String>, val form: PlaceForm)

/**
 * Finds the places a text names (PLANNING.md §4.8, «The place»): after a place label, after
 * "presso" or "c/o", a street with its number, a name after "at", a room. A place is the text's own
 * words, never made: no sender's name, no city alone. It ends at a full stop, a new line, a date,
 * a time, a phone number or the next label, and a comma does not end it.
 */
internal class Places(private val rest: TextRest) {
    private val tokens = rest.tokens

    /** Every place of the text, in its order. */
    fun find(): List<PlaceFound> {
        val places = ArrayList<PlaceFound>()
        var i = 0
        while (i < tokens.size) {
            val place = if (rest.isTaken(i)) null else at(i)
            if (place == null) {
                i++
            } else {
                places += place
                i = place.to
            }
        }
        return places
    }

    private fun at(i: Int): PlaceFound? {
        val token = tokens[i]
        if (token.kind == TokenKind.LABEL) return if (token.role == LabelRole.PLACE) labelled(i) else null
        if (token.kind != TokenKind.WORD) return null
        return when (token.text) {
            "presso" -> free(i, i + 1, PlaceForm.AT)
            "c" -> if (isCareOf(i)) free(i, i + CARE_OF, PlaceForm.AT) else null
            "at" -> named(i)
            "in", "nella", "nell" -> room(i)
            else -> if (token.text in STREETS) street(i) else null
        }
    }

    /** "c/o", written with nothing between its three signs. */
    private fun isCareOf(i: Int): Boolean {
        val slash = tokens.at(i + 1) ?: return false
        val o = tokens.at(i + 2) ?: return false
        return slash.isSymbol("/") && !slash.spaced && o.isWord("o") && !o.spaced
    }

    /** A label alone on its line speaks for the next one, as a date's does (rule 13). */
    private fun labelled(i: Int): PlaceFound? {
        val start = if (tokens.at(i + 1)?.kind == TokenKind.BREAK) i + 2 else i + 1
        if (isWeak(i) && !readsAsPlace(start)) return null
        return free(i, start, PlaceForm.LABELLED)
    }

    /**
     * Whether the label at [i] is a picture that stands before other things too: a hospital before
     * the name of a visit, a pin before a note. It labels a place only where what follows
     * [readsAsPlace]; 📍 and a word with its colon say one whatever follows them.
     */
    private fun isWeak(i: Int): Boolean = rest.raw(i).codePointAt(0) in WEAK_LABELS

    /**
     * Whether what stands from [start] to the end of its line, or to the next label, may be a place:
     * it starts with no word that names an appointment ("🏥 Visita cardiologica", "📌 Appuntamento dal
     * dentista"), a note ("📌 IMPORTANTE") or a greeting, and holds no date and no time ("📌 Riunione
     * genitori giovedì alle 18", "🏠 Sono a casa, ci vediamo domani"): a line that says when is a
     * sentence, and no address.
     */
    private fun readsAsPlace(start: Int): Boolean {
        var first = true
        var k = start
        while (k < tokens.size && tokens[k].kind != TokenKind.BREAK && tokens[k].kind != TokenKind.LABEL) {
            if (rest.isRead(k)) return false
            if (first && tokens[k].kind == TokenKind.WORD) {
                first = false
                val word = tokens[k].text
                if (word in TextLexicon.appointments || word in TextLexicon.trades || word in TextLexicon.weak ||
                    word in TextLexicon.notes || word in TextLexicon.greetings
                ) {
                    return false
                }
            }
            k++
        }
        return true
    }

    /**
     * The words from [start] to where a place ends. After a label they are the place whatever they
     * say; after "presso" they also end where the sentence goes on about something else.
     */
    private fun free(intro: Int, start: Int, form: PlaceForm): PlaceFound? {
        var from = start
        if (tokens.isSymbol(from, ":")) from++
        if (form == PlaceForm.AT) from = afterArticle(from)
        var to = from
        while (to < tokens.size) {
            val token = tokens[to]
            if (token.kind == TokenKind.BREAK || token.kind == TokenKind.LABEL || rest.isTaken(to)) break
            // far past what a place can be: what is cut below is cut from here
            if (token.end - tokens[from].start > 2 * MAX_LENGTH) break
            if (rest.endsSentence(to) || (to > from && rest.gap(to))) break
            if (form == PlaceForm.AT && to > from && !token.capital && token.text in TextLexicon.afterPlace) break
            if (form == PlaceForm.AT && token.isSymbol(",") && !goesOn(to + 1)) break
            to++
        }
        return place(from, shortened(from, trimmed(from, to)), intro, form)
    }

    /**
     * Whether a place said after "presso" goes on past a comma with the token at [k]: its street, its
     * town, its floor ("…, via Roma 3", "…, Milano", "…, piano 2", "…, 12 High Street"). Anything
     * else is the sentence going on ("…, 30 euro a testa").
     */
    private fun goesOn(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        if (rest.isTaken(k)) return false
        return when (token.kind) {
            TokenKind.WORD -> token.capital || token.text in STREETS || token.text in TextLexicon.placeDetails

            TokenKind.NUMBER -> token.text.length <= POSTAL_DIGITS && tokens.isAlone(k) &&
                !tokens.isAmount(tokens.runAt(k)) &&
                tokens.at(k + 1)?.let { it.kind == TokenKind.WORD && it.capital } == true

            else -> false
        }
    }

    private fun afterArticle(j: Int): Int {
        if (tokens.word(j) !in ARTICLES) return j
        return if (tokens.isSymbol(j + 1, "'")) j + 2 else j + 1
    }

    /** Without what hangs at its end: a comma, a dash, the words that brought in the date that ended it. */
    private fun trimmed(from: Int, end: Int): Int {
        var to = end
        while (to > from) {
            val last = tokens[to - 1]
            val hangs = when (last.kind) {
                // a quote that closes one stays: `presso "Il Cigno"`
                TokenKind.SYMBOL -> last.isSymbol(",;:-(/'<[") ||
                    (last.isSymbol("\"") && (from until to).count { tokens.isSymbol(it, "\"") } % 2 == 1)

                TokenKind.WORD -> !last.capital && (last.text in TextLexicon.glue || last.text in HANGING)

                else -> false
            }
            if (!hangs) break
            to--
        }
        return to
    }

    /** Under [MAX_LENGTH] characters: cut at its last comma that leaves it so, or at a word. */
    private fun shortened(from: Int, end: Int): Int {
        var to = end
        while (to > from && rest.said(from, to).length >= MAX_LENGTH) {
            val comma = (to - 1 downTo from + 1).firstOrNull { tokens.isSymbol(it, ",") }
            to = trimmed(from, comma ?: (to - 1))
        }
        return to
    }

    private fun place(from: Int, to: Int, intro: Int, form: PlaceForm): PlaceFound? {
        if (to <= from) return null
        // a place has a word or a figure in it: a sign alone names none, nor do "di noi", "da voi"
        if ((from until to).none {
                tokens[it].kind == TokenKind.NUMBER ||
                    (tokens[it].kind == TokenKind.WORD && tokens[it].text !in TextLexicon.noPlace)
            }
        ) {
            return null
        }
        return PlaceFound(from, to, intro, Found(rest.said(from, to), rest.span(from, to)), form)
    }

    /**
     * A street at [i]: its word, its name, its number, and the town after a comma ("via Roma 3,
     * Milano"; "via XX Settembre 20"; "piazza 4 Novembre"). It is a place with its number, or after
     * "in" or "a" with a name in capitals: "in via di guarigione" is neither.
     */
    private fun street(i: Int): PlaceFound? {
        val introduced = tokens.word(i - 1) in TextLexicon.beforeStreet
        val doubtful = !introduced && isOtherWord(i)
        var j = i + 1
        var words = 0
        var capital = false
        while (words < NAME_WORDS) {
            val next = nameWord(j, first = words == 0) ?: break
            if (words == 0) capital = tokens[next - 1].capital || tokens.isNumber(j)
            words++
            j = next
        }
        if (words == 0) return null
        val numbered = houseNumber(j)
        if (numbered == null && !(capital && introduced)) return null
        // the other word written the same, unless all of an address is there: "ci vediamo via Roma 3 domani"
        if (doubtful && !(capital && numbered != null && endsWell(numbered))) return null
        val to = town(numbered ?: j)
        return place(i, to, if (introduced) i - 1 else i, PlaceForm.STREET)
    }

    /**
     * Whether the street's word at [i], with nothing before it that brings in a place, is the other
     * word written the same: "via" as the way something is sent ("paga via Satispay", "ti mando via
     * mail 3 documenti") after a plain word of the sentence, and "corso" as a course, written small
     * with what it teaches written small too ("corso yoga 3"), as the dates read it ("corso 12
     * dicembre"). With a capital, on its own line or after a sign, an hour or a name, a street's
     * word is a street's; and so it is anywhere with its name's capital and its number, where it
     * [endsWell].
     */
    private fun isOtherWord(i: Int): Boolean {
        val street = tokens[i]
        if (street.capital || (street.text != "via" && street.text != "corso")) return false
        // "corso Italia", "corso 4 Novembre": a name in capitals is a street's
        val named = tokens.at(if (tokens.isNumber(i + 1)) i + 2 else i + 1)?.capital == true
        if (street.text == "corso" && !named) return true
        val before = tokens.at(i - 1) ?: return false
        return before.kind == TokenKind.WORD && !before.capital && !rest.isRead(i - 1) && before.text !in BEFORE_PLACE
    }

    /**
     * Whether a street that nothing brought in ends at [k] as an address does: with the text, a
     * sign, a date or an hour, a capital, or a word the sentence goes on with ("ci vediamo via Roma 3
     * domani", "…via Roma 3 alle 10"). A thing after its number is what was sent: "via PEC 3
     * documenti", "via WhatsApp 2 foto".
     */
    private fun endsWell(k: Int): Boolean {
        val next = tokens.at(k) ?: return true
        if (next.kind != TokenKind.WORD || rest.isTaken(k) || next.capital) return true
        return next.text in TextLexicon.glue || next.text in TextLexicon.afterTitle ||
            next.text in TextLexicon.afterPlace
    }

    /**
     * One word of a street's name at [j], and the token after it: a word in capitals, with the small
     * words before it ("dei Mille", "della Libertà") and its day when it is a date's ("4 Novembre");
     * in a chat written without capitals, the first word whatever it is ("via roma 3").
     */
    private fun nameWord(j: Int, first: Boolean): Int? {
        var from = j
        var end: Int? = null
        // one turn for each word joined to the one before by its sign: "S. Giovanni", "G. Verdi", "dell'Orto"
        while (true) {
            // "4 Novembre", "25 Aprile": the day of a street's name, where no date was read in it
            if (tokens.isNumber(from) && tokens.month(from + 1) != null && !rest.isRead(from)) return from + 2
            var k = from
            while (tokens.word(k) in TextLexicon.particles && !tokens[k].capital) {
                k++
                if (tokens.isSymbol(k, "'")) k++
            }
            val token = tokens.at(k) ?: return end
            if (token.kind != TokenKind.WORD || rest.isTaken(k)) return end
            if (!token.capital) {
                val plain = first && end == null && k == from && token.text !in TextLexicon.glue &&
                    token.text !in TextLexicon.afterTitle
                if (!plain) return end
            }
            k++
            end = k
            val joined = tokens.isSymbol(k, ".'") && !tokens[k].spaced && tokens.at(k + 1)?.kind == TokenKind.WORD &&
                (!tokens[k + 1].spaced || token.text.length == 1 || token.text in TextLexicon.abbreviations)
            if (!joined) return end
            from = k + 1
        }
    }

    /** The token after the house number at [j] ("3", ", 3", "n. 3", "3/A", "3 bis"), or null when there is none. */
    private fun houseNumber(j: Int): Int? {
        var k = j
        if (tokens.isSymbol(k, ",")) k++
        val numbered = tokens.isWord(k, "n", "nr", "num", "numero")
        if (numbered) {
            k++
            if (tokens.isSymbol(k, ".°")) k++
        }
        val number = tokens.at(k) ?: return null
        if (number.kind != TokenKind.NUMBER || number.text.length > HOUSE_DIGITS || rest.isRead(k)) return null
        // after a street, "n. 3" is the number of its house, and no other number of something
        if (rest.isCode(k) && !numbered) return null
        if (!tokens.isAlone(k)) return null
        // "80 euro", "12 €": what something costs
        if (tokens.isAmount(tokens.runAt(k))) return null
        k++
        // "10 minuti da via Roma" is said the other way round, but "via Roma 10 minuti" is no number of a house,
        // nor is what counts something: "10 lezioni", "4 persone"
        if (rest.isCounted(k)) return null
        when {
            // "3a", "12B"
            isLetter(k) && !tokens[k].spaced -> k++

            // "3/A"
            tokens.isSymbol(k, "/") && !tokens[k].spaced && isLetter(k + 1) && !tokens[k + 1].spaced -> k += 2

            tokens.isWord(k, "bis") -> k++
        }
        return k
    }

    private fun isLetter(k: Int): Boolean =
        tokens.at(k)?.let { it.kind == TokenKind.WORD && it.text.length == 1 } == true

    /**
     * The token after what follows a place at [j] after a comma, when it is still the place: the
     * town in capitals, its postal code or not, its province in brackets ("…, 20121 Milano (MI)");
     * the street after a name, its number first ("…Medical Centre, 12 High Street, Leeds").
     */
    private fun town(j: Int): Int {
        var to = j
        repeat(TOWN_PARTS) {
            if (!tokens.isSymbol(to, ",")) return to
            var k = to + 1
            if (tokens.isNumber(k) && tokens[k].text.length <= POSTAL_DIGITS && tokens.isAlone(k) &&
                !rest.isTaken(k)
            ) {
                k++
            }
            var words = 0
            while (words < TOWN_WORDS && rest.isName(k) && (words == 0 || tokens[k].spaced)) {
                k++
                words++
            }
            if (words == 0) return to
            if (tokens.isSymbol(k, "(") && tokens.at(k + 1)?.kind == TokenKind.WORD && tokens.isSymbol(k + 2, ")")) {
                k += PROVINCE
            }
            to = k
        }
        return to
    }

    /**
     * After "at", a name in capitals: "at Elm Road Surgery", "at the Royal Oak", "at 22 Mill Lane,
     * Leeds", "at Luigi's". The words of a date are no name ("at Noon", "at 3 Tomorrow").
     */
    private fun named(i: Int): PlaceFound? {
        var from = i + 1
        // "at the Royal Oak" is the Royal Oak; "at The Ivy" is its name
        if (tokens.isWord(from, "the") && !tokens[from].capital) from++
        var j = from
        if (isSmallNumber(j) && rest.isName(j + 1)) j++
        var words = 0
        while (words < NAME_WORDS) {
            var k = j
            // "Hospital of St John": a small word between two of the name's
            if (words > 0 && tokens.word(k) in TextLexicon.particles && !tokens[k].capital) k++
            if (!rest.isName(k)) break
            if (words == 0 && tokens[k].text in TextLexicon.notPlaces) return null
            val word = tokens[k]
            k++
            when {
                // "Luigi's"
                tokens.isSymbol(k, "'") && !tokens[k].spaced && tokens.isWord(k + 1, "s") -> k += 2

                // "St. Mary", "Dr. Lee"
                tokens.isSymbol(k, ".") && !tokens[k].spaced && word.text in TextLexicon.abbreviations &&
                    rest.isName(k + 1) -> k++
            }
            words++
            j = k
        }
        if (words == 0) return null
        // "Gate 4", "Room 12B"
        if (isSmallNumber(j) && tokens[j].spaced) {
            j++
            if (isLetter(j) && !tokens[j].spaced) j++
        }
        return place(from, town(j), i, PlaceForm.NAMED)
    }

    private fun isSmallNumber(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        return token.kind == TokenKind.NUMBER && token.text.length <= HOUSE_DIGITS && !rest.isTaken(k) &&
            tokens.isAlone(k)
    }

    /** "in room 4B", "in the Room 12", "in aula 3", "nell'aula magna", "nella sala riunioni". */
    private fun room(i: Int): PlaceFound? {
        var j = i + 1
        when {
            tokens[i].text == "nell" -> if (tokens.isSymbol(j, "'")) j++ else return null
            tokens.isWord(j, "the") -> j++
        }
        if (tokens.word(j) !in TextLexicon.rooms) return null
        val from = j
        j++
        var said = 0
        while (said < ROOM_WORDS) {
            val token = tokens.at(j) ?: break
            if (rest.isTaken(j) || rest.gap(j)) break
            when (token.kind) {
                TokenKind.NUMBER -> {
                    if (!isSmallNumber(j)) break
                    j++
                    if (isLetter(j) && !tokens[j].spaced) j++
                }

                TokenKind.WORD -> {
                    val goesOn = !token.capital && (
                        token.text in TextLexicon.glue || token.text in TextLexicon.afterPlace ||
                            token.text in TextLexicon.afterTitle
                        )
                    if (goesOn) break
                    j++
                    // "sala d'attesa", "aula d'informatica": the word goes on past its apostrophe
                    val elided = tokens.isSymbol(j, "'") && !tokens[j].spaced && !rest.isTaken(j + 1) &&
                        tokens.at(j + 1)?.let { it.kind == TokenKind.WORD && !it.spaced } == true
                    if (elided) j += 2
                }

                else -> break
            }
            said++
        }
        return if (said == 0) null else place(from, j, i, PlaceForm.ROOM)
    }

    private companion object {
        /** A place is shorter than this: an address is, and a paragraph after "presso" is not one. */
        const val MAX_LENGTH = 80
        const val CARE_OF = 3
        const val NAME_WORDS = 5
        const val HOUSE_DIGITS = 4
        const val POSTAL_DIGITS = 5
        const val TOWN_PARTS = 2
        const val TOWN_WORDS = 3
        const val PROVINCE = 3
        const val ROOM_WORDS = 2

        val STREETS = TextWords.streets + setOf("localita", "loc")
        val ARTICLES = setOf("il", "lo", "la", "i", "gli", "le", "l", "the")

        /** 🏥 🏢 🏠 📌: before a place, and before much else. */
        val WEAK_LABELS = setOf(0x1F3E5, 0x1F3E2, 0x1F3E0, 0x1F4CC)

        /** Before a street's word, what makes it one whatever its capitals: "in via Roma", "presso corso Italia". */
        val BEFORE_PLACE = TextLexicon.beforeStreet + setOf("presso", "da")

        /** At a place's end, what brought in the phone number that ended it. */
        val HANGING = setOf("tel", "telefono", "cell", "info", "phone") + TextWords.numberNames
    }
}
