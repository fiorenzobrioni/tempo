package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.DraftTitle

/**
 * A title read where the text names an appointment, from one token until another. [evening]: the
 * appointment is an evening's by its word, which says what its hour is (rule 5).
 */
internal class TitleFound(val from: Int, val to: Int, val title: DraftTitle, val evening: Boolean = false)

/**
 * Reads the title a text gives its event (PLANNING.md §4.8, «The title»), the surest first:
 *
 * 1. [named]: a word of the lexicon with what is said of it ("Visita cardiologica", "Cena con
 *    Marco", "Team meeting"), a person by their trade ("Dentista"), or who an appointment is with
 *    ("appuntamento con il Dott. Verdi");
 * 2. [sender]: a word that says there is an appointment and not which, with the place of care or
 *    business that sent it ("Appuntamento · Centro Medico Aurora"): what the message does not say
 *    is not made up;
 * 3. [sentence]: the sentence that says when, without its greeting, its date, its time and its
 *    place; the text's first where that one has no words of its own.
 *
 * An email's subject stands between the last two, and is the caller's to place. An appointment's
 * word that names a moment ("dopo cena", "before the meeting") is none of these.
 */
internal class Titles(private val rest: TextRest, private val places: List<PlaceFound>) {
    private val tokens = rest.tokens

    /** The tokens of a place, with the words that bring it in. */
    private val inPlace = BooleanArray(tokens.size).also { marks ->
        places.forEach { marks.fill(true, it.intro, it.to) }
    }

    /** The names of who sent the message, each from one token until another, in the text's order. */
    private val senders: List<IntRange> = senders()
    private val inSender = BooleanArray(tokens.size).also { marks ->
        senders.forEach { marks.fill(true, it.first, it.last + 1) }
    }

    /** The first word that says there is an appointment and not which, by its language. */
    private var weak: Tongue? = null

    /** The tokens of a moment an appointment's word names: "dopo cena", "before the meeting". */
    private val inMoment = BooleanArray(tokens.size)
    private val eveningMoments = ArrayList<Int>()

    /** Every title the text names, in its order. */
    val named: List<TitleFound> = named()

    /**
     * Where an evening's word names a moment and no appointment ("dopo cena", "before dinner"): the
     * hour said in its sentence is the evening's still (rule 5).
     */
    val evenings: List<Int> get() = eveningMoments

    // 1. The lexicon

    private fun named(): List<TitleFound> {
        val found = ArrayList<TitleFound>()
        var k = 0
        while (k < tokens.size) {
            val title = if (tokens[k].kind == TokenKind.WORD && !isOthers(k)) titleAt(k) else null
            val moment = title?.let(::momentOf)
            when {
                title == null -> k++

                moment != null -> {
                    // the word and what brings it in: what follows is the sentence going on ("…passo da te")
                    val end = twoWords(k) ?: (k + 1)
                    inMoment.fill(true, moment, end)
                    if (title.evening) eveningMoments += moment
                    k = end
                }

                else -> {
                    found += title
                    k = maxOf(title.to, k + 1)
                }
            }
        }
        return found
    }

    /**
     * Where the moment starts that [title] names, when it names one and not the appointment: "dopo
     * cena", "prima della visita", "after dinner", "before the meeting" say when something else is.
     */
    private fun momentOf(title: TitleFound): Int? {
        var k = title.from - 1
        if (tokens.isSymbol(k, "'") && !tokens[k].spaced) k--
        if (tokens.word(k) in TextLexicon.articles) k--
        if (rest.isTaken(k)) return null
        return when {
            tokens.word(k) in TextLexicon.beforeMoment -> k
            tokens.word(k) in TextLexicon.ofWords && tokens.isWord(k - 1, "prima") -> k - 1
            else -> null
        }
    }

    /** Whether the token at [k] is read already, or part of a place or of a sender's name. */
    private fun isOthers(k: Int): Boolean =
        rest.isTaken(k) || inPlace.getOrElse(k) { false } || inSender.getOrElse(k) { false }

    private fun titleAt(k: Int): TitleFound? {
        val word = tokens[k].text
        val tongue = TextLexicon.appointments[word]
        val two = twoWords(k)
        return when {
            tongue != null -> {
                val other = isVerb(k + 1, tongue) || isGone(k, k + 1) || isCount(k)
                if (other) null else appointment(k, k + 1, tongue)
            }

            two != null -> {
                val other = isVerb(two, Tongue.ENGLISH) || isGone(k, two) || isCount(k)
                if (other) null else appointment(k, two, Tongue.ENGLISH)
            }

            word in TextLexicon.trades -> if (isPerson(k)) found(k, k + 1) else null

            word in TextLexicon.weak -> {
                val language = TextLexicon.weak.getValue(word)
                val title = if (word in TextLexicon.meetings) whom(k) ?: described(k, language) else null
                if (title == null && weak == null) weak = language
                title
            }

            else -> null
        }
    }

    /** The token after "check-up", "check up" or "pick-up" at [k], written in two words. */
    private fun twoWords(k: Int): Int? {
        val first = tokens[k].text
        val second = TextLexicon.twoWords[first] ?: return null
        val dash = tokens.isSymbol(k + 1, "-") && !tokens[k + 1].spaced
        if (!dash && first !in TextLexicon.spacedTwoWords) return null
        val at = if (dash) k + 2 else k + 1
        if (!tokens.isWord(at, second) || isOthers(at)) return null
        return if (dash && tokens[at].spaced) null else at + 1
    }

    /**
     * Whether the appointment's word that ends before [end] is a verb there: an article and a thing
     * follow it, "visita il sito", "consegna il pacco". With a date after the article it is the
     * appointment ("visita il 12/12", "visita il giorno 12"), and what the verb says is the
     * sentence's to say. The article is one of the word's own language ([tongue]): after an Italian
     * word "a" brings in where ("cena a casa mia").
     */
    private fun isVerb(end: Int, tongue: Tongue): Boolean {
        if (tokens.word(end) !in TextLexicon.beforeObject(tongue)) return false
        var k = end + 1
        if (tokens.isSymbol(k, "'") && !tokens[k].spaced) k++
        val thing = tokens.at(k) ?: return false
        if (thing.kind != TokenKind.WORD || rest.isRead(k)) return false
        return thing.text !in TextLexicon.glue && thing.text !in TextWords.coming
    }

    /**
     * Whether the appointment's word from [head] until [end] names one that was: "la cena di ieri",
     * "la riunione scorsa", "la scorsa riunione", "dinner last night", "yesterday's dinner", "last
     * week's meeting". The text proposes another, or none.
     */
    private fun isGone(head: Int, end: Int): Boolean {
        val after = if (tokens.isWord(end, "di", "of")) end + 1 else end
        if (tokens.word(after) in TextLexicon.gone) return true
        if (tokens.isWord(after, "last") && tokens.word(after + 1) in TextLexicon.lastSpans) return true
        var before = head - 1
        if (tokens.isWord(before, "s") && tokens.isSymbol(before - 1, "'")) before -= 2
        if (tokens.word(before) in TextLexicon.gone) return true
        return tokens.word(before) in TextLexicon.lastSpans && tokens.isWord(before - 1, "last")
    }

    /**
     * Whether the appointment's word at [k] is what a figure counts of something else, and no
     * appointment: "Corso yoga 10 lezioni", "pacchetto da 10 lezioni". The figure follows a word of
     * the sentence; where it starts one ("2 visite questa settimana"), or follows its article ("le 3
     * lezioni di prova"), the word is the appointment still.
     */
    private fun isCount(k: Int): Boolean {
        val counts = tokens.isNumber(k - 1) && tokens.isAlone(k - 1) && !isOthers(k - 1) && tokens[k].spaced
        if (!counts) return false
        val before = tokens.at(k - 2) ?: return false
        return before.kind == TokenKind.WORD && !rest.isTaken(k - 2) && !isArticle(k - 2)
    }

    private fun isArticle(k: Int): Boolean =
        tokens.word(k).let { it in TextLexicon.articles || it in TextLexicon.determiners }

    /**
     * An appointment's word from [head] until [end], with what is said of it. In Italian that comes
     * after ("visita cardiologica", "esame del sangue", "cena con Marco"), an ordinal before ("prima
     * visita"); in English before ("dental check-up", "team meeting"), and "with" or "of" after.
     */
    private fun appointment(head: Int, end: Int, tongue: Tongue): TitleFound {
        val from = when (tongue) {
            Tongue.ITALIAN -> if (isBefore(head - 1, head) &&
                tokens[head - 1].text in TextLexicon.ordinals
            ) {
                head - 1
            } else {
                head
            }

            Tongue.ENGLISH -> described(head)
        }
        return found(from, said(end, italian = tongue == Tongue.ITALIAN), tokens[head].text in TextLexicon.evenings)
    }

    /** "dental appointment": the weak word with what says which, a title as any other. */
    private fun described(k: Int, tongue: Tongue): TitleFound? {
        if (tongue != Tongue.ENGLISH) return null
        val from = described(k)
        return if (from < k) found(from, k + 1) else null
    }

    /**
     * Where the words said before the English word at [head] start: one or two, after "your", "the"
     * or the like, at a sentence's start or after a date. [head] itself when what stands before it
     * is the sentence going on ("we have lunch", "let's grab dinner").
     */
    private fun described(head: Int): Int {
        var from = head
        while (head - from < BEFORE_WORDS && isBefore(from - 1, from)) {
            val word = tokens[from - 1].text
            if (word in TextLexicon.determiners || word in TextLexicon.articles) return from
            if (word in TextLexicon.beforeTitle || word in TextLexicon.glue ||
                word in TextLexicon.afterTitle
            ) {
                return head
            }
            from--
        }
        // "parent-teacher meeting": the two halves of one word
        if (from < head && isHyphenated(from)) from -= 2
        val before = tokens.at(from - 1) ?: return from
        val opens = when {
            // "Tomorrow team meeting", "12 Dec dental check-up", "at 3pm eye test"
            rest.isRead(from - 1) -> true

            before.kind == TokenKind.BREAK || before.kind == TokenKind.LABEL -> true

            before.kind == TokenKind.SYMBOL -> before.isSymbol(",:;.!?(\"") || (before.isSymbol("-") && before.spaced)

            before.kind == TokenKind.WORD ->
                before.text in TextLexicon.determiners ||
                    before.text in TextLexicon.articles

            else -> false
        }
        return if (opens) from else head
    }

    /** Whether the word at [k] is the second half of one written with a dash: "parent-teacher". */
    private fun isHyphenated(k: Int): Boolean {
        val dash = tokens.at(k - 1) ?: return false
        val first = tokens.at(k - 2) ?: return false
        return dash.isSymbol("-") && !dash.spaced && !tokens[k].spaced && first.kind == TokenKind.WORD &&
            !isOthers(k - 2) && first.text !in TextLexicon.beforeTitle
    }

    /** Whether the token at [k] is a word of the same run as the one at [next]: its own, with a space between. */
    private fun isBefore(k: Int, next: Int): Boolean {
        val token = tokens.at(k) ?: return false
        return token.kind == TokenKind.WORD && !isOthers(k) && tokens[next].spaced && !rest.gap(next)
    }

    /**
     * The token after what is said of an appointment from [start]: up to [SAID_WORDS] words. A
     * linker with the word it brings in ("del sangue", "con i docenti", "with Sarah") in either
     * language; in [italian] plain words too, an adjective or a noun ("cardiologica", "caldaia"),
     * and where or how it is, said with "a" ("a casa mia", "a domicilio", "a Roma"), which leaves
     * room for whose or of what ("a casa di Luca", "a base di pesce").
     * It ends where the sentence goes on: at a date, at a verb, at the words that bring in a place.
     */
    private fun said(start: Int, italian: Boolean): Int {
        var to = start
        var words = 0
        var plainWords = 0
        while (words < SAID_WORDS) {
            if (!isSaid(to)) break
            val word = tokens[to].text
            val towards = italian && word in TextLexicon.towards
            if (towards || word in TextLexicon.linkers) {
                val next = linked(to + 1) ?: break
                val said = if (towards) 1 else 2
                if (words + said > SAID_WORDS) break
                words += said
                to = next
            } else {
                if (!italian || plainWords == PLAIN_WORDS || ends(to)) break
                plainWords++
                words++
                to++
            }
        }
        return to
    }

    /** Whether the token at [k] can be said of the appointment before it: a word of the same run. */
    private fun isSaid(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        return token.kind == TokenKind.WORD && token.spaced && !isOthers(k) && !rest.gap(k)
    }

    private fun ends(k: Int): Boolean = tokens[k].text.let {
        it in TextLexicon.afterTitle || it in TextLexicon.glue || it in TextWords.numberNames
    }

    /** The token after the word a linker brings in from [start], past its article: "della sua Panda", "dell'auto". */
    private fun linked(start: Int): Int? {
        var k = start
        if (tokens.isSymbol(k, "'") && !tokens[k].spaced) k++
        var articles = 0
        while (articles < ARTICLES && tokens.word(k) in TextLexicon.articles && !isOthers(k)) {
            k++
            if (tokens.isSymbol(k, "'") && !tokens[k].spaced) k++
            articles++
        }
        val word = tokens.at(k) ?: return null
        if (word.kind != TokenKind.WORD || isOthers(k) || rest.gap(k) || ends(k)) return null
        k++
        // "con il Dott. Neri", "con la Dott.ssa Neri": a title's full stop, and what is written against it
        val titled = word.text in TextLexicon.honorifics && tokens.isSymbol(k, ".") && !tokens[k].spaced
        if (titled) k = pastStop(k)
        // "con Marco Rossi", "with Acme Ltd": a name goes on in capitals
        var names = 0
        while ((word.capital || titled) && names < NAME_WORDS && isSaid(k) && tokens[k].capital && !ends(k)) {
            k++
            names++
        }
        return k
    }

    /** Whether the trade's word at [k] is the person: after "dal", "the", a date, or nothing ("dentista domani"). */
    private fun isPerson(k: Int): Boolean {
        val before = tokens.at(k - 1) ?: return true
        if (before.kind != TokenKind.WORD || rest.isRead(k - 1)) return true
        return before.text in TextLexicon.beforeTrade || before.text in TextLexicon.glue
    }

    /**
     * Who the appointment at [k] is with: "appuntamento con il Dott. Verdi", "appointment with Dr.
     * Lee", "appuntamento dal dentista". The date and the time may be said between ("appuntamento
     * di giovedì 10 dicembre alle ore 15.30 con il Dott. Verdi").
     */
    private fun whom(k: Int): TitleFound? {
        var j = k + 1
        var steps = 0
        while (steps++ < WHOM_REACH && tokens.word(j) !in TextLexicon.withWhom) {
            val token = tokens.at(j) ?: return null
            val between = rest.isRead(j) || token.isSymbol(",'") ||
                (token.kind == TokenKind.WORD && token.text in TextLexicon.glue)
            if (!between) return null
            j++
        }
        if (tokens.word(j) !in TextLexicon.withWhom) return null
        var article = tokens[j].text in TextLexicon.withArticle
        j++
        if (tokens.isSymbol(j, "'") && !tokens[j].spaced) j++
        if (tokens.word(j) in TextLexicon.articles && !isOthers(j)) {
            j++
            if (tokens.isSymbol(j, "'") && !tokens[j].spaced) j++
            article = true
        }
        // a text written all in capitals: a capital says nothing of a word, and a name comes out of them
        val loud = rest.isCapitals(k)
        val to = person(j, article, loud) ?: return null
        val name = TextRest.cut(TextRest.capitalized(rest.name(j until to, loud)), MAX_LENGTH)
        return TitleFound(k, to, DraftTitle(name, rest.span(j, to)))
    }

    /**
     * The token after the person named at [j]: a trade, a name in capitals with its title, or one
     * plain word after its [article] ("con la maestra", "dalla nonna"). With none, a plain word is
     * the sentence going on: "appuntamento da confermare", "appuntamento con urgenza". In a text that
     * is [loud] a capital names no one by itself: a title or an article does.
     */
    private fun person(j: Int, article: Boolean, loud: Boolean): Int? {
        val first = tokens.at(j) ?: return null
        if (first.kind != TokenKind.WORD || isOthers(j) || first.text in TextLexicon.pronouns) return null
        if (first.text in TextLexicon.trades) return j + 1
        // one plain word, which only its article makes a person; a name in capitals or a title needs none
        if ((loud || !first.capital) && first.text !in TextLexicon.honorifics) {
            return if (!article || ends(j) || first.text in TextLexicon.glue) null else j + 1
        }
        var k = j
        var words = 0
        while (words < PERSON_WORDS) {
            val token = tokens.at(k) ?: break
            val titled = token.text in TextLexicon.honorifics
            if (token.kind != TokenKind.WORD || isOthers(k) || !(token.capital || titled)) break
            if (words > 0 && (!token.spaced || rest.gap(k))) break
            // "DOTT. VERDI IL 12/12": the sentence going on, whatever its capitals
            if (words > 0 && (ends(k) || token.text in TextLexicon.glue || token.text in TextLexicon.articles)) break
            k++
            words++
            if (titled) k = pastStop(k, loud)
        }
        return k.takeIf { words > 0 }
    }

    /**
     * The token after the full stop of the title that ends before [k], and after what is written
     * against it: "Dott. Verdi", "Dott.ssa Rossi", "Sig.ra Bianchi". [k] itself where no full stop
     * stands. In a text that is [loud] the tail is in capitals as the name is ("DOTT.SSA ROSSI"),
     * and is told from it by its few letters.
     */
    private fun pastStop(k: Int, loud: Boolean = false): Int {
        if (!tokens.isSymbol(k, ".") || tokens[k].spaced) return k
        val tail = tokens.at(k + 1)?.takeIf { it.kind == TokenKind.WORD && !it.spaced } ?: return k + 1
        val joined = if (loud) tail.text.length <= TextRest.TAIL_LETTERS else !tail.capital
        return if (joined) k + 2 else k + 1
    }

    /** The title said from [from] until [to]. [evening]: its word is an evening's ("cena", "dinner"). */
    private fun found(from: Int, to: Int, evening: Boolean = false): TitleFound {
        val title = DraftTitle(TextRest.cut(rest.sentence(from until to), MAX_LENGTH), rest.span(from, to))
        return TitleFound(from, to, title, evening)
    }

    /**
     * The title of the appointment nearest to the date at [date] in its own sentence, the one before
     * it first ("la visita del 12/12", then "il 12/12 la visita"); with no date, or none in its
     * sentence, the text's first.
     */
    fun near(date: Piece?): TitleFound? {
        if (date != null) {
            named.lastOrNull { it.to <= date.from && rest.sameSentence(it.to, date.from) }?.let { return it }
            named.firstOrNull { it.from >= date.to && rest.sameSentence(date.to, it.from) }?.let { return it }
        }
        return named.firstOrNull()
    }

    // 2. A weak word and who sent it

    /**
     * «Appuntamento · X», «Appointment · X» when the word read was English: X the place said after
     * "presso", "at" or a place label when it is a name, or else the name of a place of care or
     * business written in the text. Null with no weak word, or no such name.
     */
    fun sender(): DraftTitle? {
        val tongue = weak ?: return null
        val name = places.firstNotNullOfOrNull(::nameOf) ?: senders.firstOrNull() ?: return null
        val to = name.last + 1
        // the name is cut to what the word leaves it, inside a word if it must: never the word and its dot alone
        val word = "${TextLexicon.appointment(tongue)} · "
        val said = TextRest.cut(TextRest.capitalized(rest.name(name)), MAX_LENGTH - word.length)
        return DraftTitle(word + said, rest.span(name.first, to))
    }

    /** The name a place starts with, up to its first comma: "Poliambulatorio San Luca" of "…, Via Roma 3". */
    private fun nameOf(place: PlaceFound): IntRange? {
        if (place.form == PlaceForm.STREET || place.form == PlaceForm.ROOM) return null
        val first = tokens[place.from]
        if (first.kind != TokenKind.WORD || !first.capital || first.text in TextWords.streets) return null
        var to = place.from
        var words = 0
        while (to < place.to && !tokens.isSymbol(to, ",(-") && words < SENDER_WORDS) {
            if (tokens[to].kind == TokenKind.WORD) words++
            to++
        }
        return place.from until to
    }

    /**
     * The names of places of care or business: a run of words in capitals that holds one of their
     * words, "Centro Medico Aurora", "Studio dentistico Bianchi", "Elm Road Surgery". Two words at
     * least: "Studio" alone names no one.
     */
    private fun senders(): List<IntRange> {
        val names = ArrayList<IntRange>()
        var k = 0
        while (k < tokens.size) {
            val name = if (isCare(k)) senderAt(k) else null
            if (name == null) {
                k++
            } else {
                names += name
                k = name.last + 1
            }
        }
        return names
    }

    private fun isCare(k: Int): Boolean {
        val token = tokens[k]
        if (token.kind != TokenKind.WORD || !token.capital || rest.isTaken(k)) return false
        // "Casa di Cura"
        return token.text in TextLexicon.care ||
            (token.text == "casa" && tokens.isWord(k + 1, "di") && tokens.isWord(k + 2, "cura"))
    }

    private fun senderAt(k: Int): IntRange? {
        var from = k
        // in English the name comes first: "Elm Road Surgery", "St Mary's Hospital"
        repeat(SENDER_BEFORE) {
            var before = from - 1
            if (tokens.isWord(before, "s") && tokens.isSymbol(before - 1, "'")) before -= 2
            if (!isNamePart(before) || !tokens[from].spaced || isWording(before)) return@repeat
            from = before
        }
        var to = if (tokens[k].text == "casa") k + CASA_DI_CURA else k + 1
        // "Studio dentistico Bianchi", "Centro medico Aurora": one plain word, then the name
        if (isQualifier(to) && isNamePart(to + 1)) to++
        var words = to - from
        while (words < SENDER_WORDS) {
            var next = to
            while (tokens.word(next) in TextLexicon.particles && isJoined(next) && !tokens[next].capital) {
                next++
                if (tokens.isSymbol(next, "'") && !tokens[next].spaced) next++
            }
            // "dell'Angelo": the name is joined to its small word
            val joined = isJoined(next) || (next > to && tokens.isSymbol(next - 1, "'"))
            if (!isNamePart(next) || !joined) break
            to = next + 1
            words++
            // "S. Luca"
            if (tokens.isSymbol(to, ".") && !tokens[to].spaced && tokens[next].text.length == 1 &&
                isNamePart(to + 1)
            ) {
                to++
            }
        }
        return if (to - from < 2) null else from until to
    }

    private fun isNamePart(k: Int): Boolean = rest.isName(k) && !inPlace.getOrElse(k) { false }

    /** Whether the token at [k] goes on the run before it: a space between them, and no picture. */
    private fun isJoined(k: Int): Boolean = tokens.at(k)?.spaced == true && !rest.gap(k)

    private fun isQualifier(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        return token.kind == TokenKind.WORD && !token.capital && isJoined(k) && !rest.isTaken(k) && !isWording(k)
    }

    /** A word of the message's own wording, whatever its capital: no part of a name ("Appuntamento Studio Bianchi"). */
    private fun isWording(k: Int): Boolean {
        val word = tokens.word(k) ?: return false
        return word in TextLexicon.glue || word in TextLexicon.afterTitle || word in TextLexicon.beforeTitle ||
            word in TextLexicon.afterPlace || word in TextLexicon.greetings || word in TextLexicon.weak ||
            word in TextLexicon.appointments || word in TextLexicon.determiners || word in TextLexicon.linkers ||
            word in TextLexicon.articles || word in TextLexicon.beforeTrade || word == "presso" ||
            TextLexicon.formulas.any { word in it }
    }

    // 3. A sentence

    /**
     * The title made of a sentence, without its greeting, its formula, its date, its time and its
     * place, no longer than [MAX_LENGTH] and cut at a word. Its span when the words kept are one run
     * of the text. Null for a text with no words of its own ("12/12 alle 10").
     *
     * The sentence is the one that holds [at], the draft's date or else its time: what a message
     * says where it says when is the event ("Come stai? Ci vediamo giovedì alle 18 al bar" is "Ci
     * vediamo al bar"). Where that sentence has no words of its own ([isOwn]: "Saggio di danza.
     * Sabato alle 17 in palestra."), and for a text that says no when, the first sentence of the
     * text that leaves something to say.
     */
    fun sentence(at: Piece?): DraftTitle? = at?.let(::own) ?: made(0, tokens.size, at = null)

    /** The title made of the sentence that holds [at], when it has words of its own. */
    private fun own(at: Piece): DraftTitle? {
        var from = at.from
        while (from > 0 && !closes(from - 1)) from--
        var to = at.to
        while (to < tokens.size && !closes(to)) to++
        return made(from, to, at.from)
    }

    private fun closes(k: Int): Boolean = rest.endsSentence(k) || tokens[k].kind == TokenKind.LABEL

    /**
     * The first title the clauses from [from] until [to] leave; with [at], where what says when
     * stands, the first that [isOwn].
     */
    private fun made(from: Int, to: Int, at: Int?): DraftTitle? {
        var k = from
        while (k < to) {
            val start = opening(k)
            if (start >= to) break
            val kept = ArrayList<Int>()
            val end = clause(start, kept)
            val title = title(kept)
            if (title != null && (at == null || isOwn(kept, at))) return title
            k = maxOf(end, k + 1)
        }
        return null
    }

    /**
     * Whether the words [kept] of the sentence that says when, at [at], are its own: something said
     * before it ("Ci vediamo giovedì…", "Ti aspetto domani…"), or after it two words at least that
     * no preposition brings in ("Sabato alle 17 tutti in palestra"). What only says where, with whom
     * or how ("…in palestra", "…at the gym", "…puntuali") leaves the title to the text's first
     * sentence.
     */
    private fun isOwn(kept: List<Int>, at: Int): Boolean {
        if (kept.first() < at) return true
        val words = kept.count { tokens[it].kind == TokenKind.WORD }
        return words >= OWN_WORDS && tokens[kept.first()].text !in TextLexicon.tails
    }

    /** Past what a message opens with from [start]: signs, a greeting and its name, a reminder's formula. */
    private fun opening(start: Int): Int {
        var k = start
        while (k < tokens.size) {
            val token = tokens[k]
            val next = when {
                token.kind == TokenKind.SYMBOL || token.kind == TokenKind.BREAK || token.kind == TokenKind.LABEL ->
                    k +
                        1

                token.kind != TokenKind.WORD || rest.isTaken(k) -> k

                isGreeting(k) -> afterGreeting(k)

                else -> afterFormula(k)
            }
            if (next == k) break
            k = next
        }
        return k
    }

    private fun isGreeting(k: Int): Boolean {
        val word = tokens[k].text
        // "Good morning", "Good evening"
        return word in TextLexicon.greetings || (word == "good" && tokens.word(k + 1) in TextWords.vague)
    }

    /**
     * Past the greeting at [k] and who it is to: a name in capitals, a title, the few words a
     * message calls its reader by ("Gentile assistito,", "Hi team,", "Dear Mr. Smith,"), and the
     * sign after them. Any other word is the message starting ("Ciao ci vediamo domani").
     */
    private fun afterGreeting(k: Int): Int {
        var j = if (tokens[k].text == "good") k + 2 else k + 1
        val loud = rest.isCapitals(k)
        var words = 0
        var name = -1
        while (words < GREETING_REACH) {
            val token = tokens.at(j) ?: break
            if (token.kind != TokenKind.WORD || rest.isTaken(j)) break
            val titled = token.text in TextLexicon.honorifics
            val addressed = titled || token.text in TextLexicon.addressees
            if (!addressed && !rest.isName(j)) break
            if (!addressed && name < 0) name = j
            j++
            words++
            // "Mr. Smith", "Sig.ra Rossi", "Dott.ssa Bianchi": a title's full stop, and what is written against it
            if (titled) j = pastStop(j, loud)
        }
        if (tokens.isSymbol(j, ",:!.")) return j + 1
        // with no sign after it, a capital that starts what the event is called is no name: "Salve Saggio di danza"
        if (name >= 0 && tokens.word(j) in TextLexicon.ofWords) return name
        return j
    }

    /** Past the formula at [k], when one starts there: "Le ricordiamo", "Si comunica che", "Reminder:". */
    private fun afterFormula(k: Int): Int {
        val formula = TextLexicon.formulas.firstOrNull { words ->
            words.indices.all { tokens.isWord(k + it, words[it]) && !rest.isTaken(k + it) }
        } ?: return k
        var j = k + formula.size
        if (tokens.word(j) in TextLexicon.afterFormula) j++
        return j
    }

    /**
     * The tokens of the clause that starts at [start], into [kept], and the token after it. A date,
     * a time and a place are left out with the words that bring them in ("è fissato per", "is on",
     * "nel tardo"); once one is, the next comma or bracket ends what the event is called
     * ("…dopodomani nel pomeriggio, mi faccia sapere"), and so does a dash right after one ("…ore
     * 20:00 - 4 persone") and the words between two of them, which are kept ("Giovedì calcetto alle
     * 20") unless they stand between two dates. A code, a phone number and a link end it too: they
     * are never in a title; and "presso", where what follows it was no place ("presso di noi"); and
     * what something costs or how many there are ("Corso yoga 80 euro", "Corso yoga 10 lezioni"). A
     * moment an appointment's word names is passed over ("Dopo cena ci vediamo…").
     */
    private fun clause(start: Int, kept: MutableList<Int>): Int {
        var passed = false
        var dated = false
        var before = 0
        var k = start
        while (k < tokens.size) {
            val token = tokens[k]
            val left = rest.isRead(k) || inPlace[k]
            // "45,90" is asked once what it counts, at its "45"
            val asked = token.kind == TokenKind.NUMBER && !left && tokens.startsRun(k)
            val counted = if (asked) afterCount(k) else null
            when {
                token.kind == TokenKind.BREAK || token.kind == TokenKind.LABEL || rest.endsSentence(k) -> return k + 1

                k > start && rest.gap(k) && kept.isNotEmpty() -> return k

                rest.isCode(k) || rest.isLongNumber(k) || token.kind == TokenKind.ASIDE -> return k + 1

                inMoment[k] -> Unit

                // "80 euro", "10 lezioni", "4 persone": what it costs and how many are never what it is called
                counted != null -> return counted

                left -> {
                    unhang(kept, parted = true)
                    // What stands between two things left out ends what the event is called. Between a
                    // date and its own time, or a place, it is still the event's: "Giovedì calcetto alle
                    // 20". Between two dates, in a text that said something before the first, it is about
                    // the second one: "…il 14/12 alle 18 e in seconda convocazione il 15/12".
                    if (passed && kept.size > before) {
                        if (dated && before > 0 && rest.isDate(k)) {
                            while (kept.size > before) kept.removeAt(kept.size - 1)
                        }
                        return k
                    }
                    passed = true
                    dated = dated || rest.isDate(k)
                    before = kept.size
                }

                passed && token.isSymbol(",(") -> return k + 1

                // "…ore 20:00 - 4 persone": after what says when, a dash starts something else
                passed && token.isSymbol("-") && token.spaced && (rest.isRead(k - 1) || inPlace[k - 1]) -> return k + 1

                // "presso di noi": it brought in no place, and is no part of what the event is called
                token.isWord("presso") -> return k

                // a capital right after a date starts something else ("TAC torace 12/01 h 7:45 Ospedale…"),
                // unless the text is written all in capitals
                kept.isNotEmpty() && token.kind == TokenKind.WORD && token.capital && !tokens[kept.last()].capital &&
                    (rest.isRead(k - 1) || inPlace[k - 1]) -> return k

                // more than a title holds is never said: the clause is still read to its end
                kept.size < KEPT_TOKENS -> kept += k
            }
            k++
        }
        return k
    }

    /**
     * The token after what the figure at [k] costs or counts, with its word: "80 euro", "€ 120", "10
     * lezioni", "4 persone", "3 mesi". Null for a figure that does neither, and for one that an
     * article or a preposition brings in, which is said of the thing ("tavolo per 4 persone", "i 18
     * anni di Luca", "addebito di 45,90 EUR"): the price and the count that end a title are the ones
     * set beside it.
     */
    private fun afterCount(k: Int): Int? {
        val before = tokens.word(k - 1)
        if (isArticle(k - 1) || before in TextLexicon.tails) return null
        val run = tokens.runAt(k)
        val after = tokens.at(run.to)
        val priced = after != null &&
            (after.isSymbol(MONEY) || (after.kind == TokenKind.WORD && after.text in TextWords.currencies))
        return when {
            priced -> run.to + 1
            tokens.isSymbol(k - 1, MONEY) -> run.to
            rest.isCounted(run.to) -> run.to + 1
            else -> null
        }
    }

    /**
     * Takes from the end of [kept] the words that brought in what was just left out: "alle ore", "is
     * on". [parted]: what was left out may be a part of the day, and the word that says how far into
     * it goes too ("nel tardo pomeriggio", "in the early morning").
     */
    private fun unhang(kept: MutableList<Int>, parted: Boolean = false) {
        while (kept.isNotEmpty()) {
            val last = tokens[kept.last()]
            val hangs = when (last.kind) {
                // a quote that closes one stays: `Webinar "Kotlin 2.4"`
                TokenKind.SYMBOL -> last.isSymbol(HANGING) && !(last.isSymbol("\"") && isClosed(kept))

                TokenKind.WORD ->
                    last.text in TextLexicon.glue || last.text in BEFORE_NUMBER ||
                        (parted && last.text in TextLexicon.dayparts)

                else -> false
            }
            if (!hangs) break
            kept.removeAt(kept.size - 1)
        }
    }

    /** Whether every quote among [kept] has its other half. */
    private fun isClosed(kept: List<Int>): Boolean = kept.count { tokens.isSymbol(it, "\"") } % 2 == 0

    private fun title(kept: MutableList<Int>): DraftTitle? {
        unhang(kept)
        while (kept.isNotEmpty() && tokens[kept.first()].isSymbol(LEADING)) kept.removeAt(0)
        while (kept.isNotEmpty() && rest.said(kept).length > MAX_LENGTH) {
            kept.removeAt(kept.size - 1)
            unhang(kept)
        }
        // something to call it by: a word, not a figure or a sign alone
        if (kept.none { tokens[it].kind == TokenKind.WORD && tokens[it].text.length > 1 }) return null
        val run = kept.last() - kept.first() + 1 == kept.size
        return DraftTitle(rest.sentence(kept), if (run) rest.span(kept.first(), kept.last() + 1) else null)
    }

    companion object {
        /** A title is no longer than this: what a calendar shows of one. */
        const val MAX_LENGTH = 60

        /**
         * An email's subject as a title: without what a reply or a forward put before it ("Re:",
         * "Fwd:", "I:"), its spaces single, no longer than [MAX_LENGTH]; and, as any title, without its
         * links, its addresses, the number of something ("n. 482913", "#88213") and figures too many
         * to be said. Null when nothing is left.
         */
        fun ofSubject(subject: String?): DraftTitle? {
            var words = subject?.take(SUBJECT_LENGTH)
                ?.split(' ', '\t', '\n', '\r', '\u00A0')
                ?.filter { it.isNotEmpty() }
                ?: return null
            while (words.isNotEmpty() && isPrefix(words.first())) words = words.drop(1)
            val kept = ArrayList<String>(words.size)
            var i = 0
            while (i < words.size) {
                val word = words[i]
                // "n. 482913": the sign and its number, when a number follows it
                val numbered = word.lowercase() in TextLexicon.subjectNumbers &&
                    words.getOrNull(i + 1)?.first()?.isDigit() == true
                if (!numbered && !isAside(word)) kept += word
                i += if (numbered) 2 else 1
            }
            val title = TextRest.cut(kept.joinToString(" "), MAX_LENGTH)
            return if (title.any { it.isLetterOrDigit() }) DraftTitle(TextRest.capitalized(title), null) else null
        }

        private fun isPrefix(word: String): Boolean =
            word.endsWith(':') && word.dropLast(1).lowercase() in TextLexicon.subjectPrefixes

        /**
         * A word of a subject that is no part of a title: a link, an address, the number of something
         * written against its sign ("#88213", "n.482913"), figures too many to be said.
         */
        private fun isAside(word: String): Boolean {
            val lower = word.lowercase()
            if ('@' in word || "://" in word || "www." in lower) return true
            if (word.count { it.isDigit() } >= CODE_DIGITS) return true
            return TextLexicon.subjectNumbers.any {
                lower.startsWith(it) && word.length > it.length && word[it.length].isDigit()
            }
        }

        private const val BEFORE_WORDS = 2
        private const val SAID_WORDS = 3
        private const val PLAIN_WORDS = 2
        private const val ARTICLES = 2
        private const val WHOM_REACH = 14
        private const val PERSON_WORDS = 4
        private const val SENDER_WORDS = 6
        private const val SENDER_BEFORE = 3
        private const val GREETING_REACH = 4
        private const val OWN_WORDS = 2
        private const val CASA_DI_CURA = 3
        private const val NAME_WORDS = 2
        private const val KEPT_TOKENS = 2 * MAX_LENGTH

        /** A subject is read as far as a title could come from: one handed over longer is no subject. */
        private const val SUBJECT_LENGTH = 500

        /** Figures this many are a code's, in a subject as in the text. */
        private const val CODE_DIGITS = 5
        private const val LEADING = ",.;:-)!?'\">]"

        /** The sign a price is said in: "12 €", "€ 12". */
        private const val MONEY = "€\$£"

        /** The signs that hang at a title's end, where what followed them was left out: "Corso nuoto €". */
        private const val HANGING = "',-(:.°#<[\"$MONEY"

        /** At a title's end, what brought in the number that ended it: "Prenotazione n.", "chiami il numero". */
        private val BEFORE_NUMBER = setOf("n", "nr", "num", "numero", "tel")
    }
}
