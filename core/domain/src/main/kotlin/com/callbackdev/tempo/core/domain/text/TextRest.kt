package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.TextSpan
import java.util.Locale

/**
 * The text as the title and the place read it: its tokens, and which of them a date, a time or a
 * number of something already took. They are looked for in what is left (PLANNING.md §4.8).
 *
 * It holds the text to give back its own words, as written: nothing here is kept past the reading.
 */
internal class TextRest(private val text: String, val tokens: Tokens, found: TextFound) {
    private val read = BooleanArray(tokens.size)
    private val date = BooleanArray(tokens.size)
    private val code = BooleanArray(tokens.size)

    init {
        (found.dates + found.times + found.lengths + found.vague).forEach { read.fill(true, it.from, it.to) }
        found.dates.forEach { date.fill(true, it.from, it.to) }
        found.codes.forEach { code.fill(true, it.from, it.to) }
    }

    /** Whether the token at [k] is part of a date, a time, a length or a part of the day. */
    fun isRead(k: Int): Boolean = read.getOrElse(k) { false }

    /** Whether the token at [k] is part of a date. */
    fun isDate(k: Int): Boolean = date.getOrElse(k) { false }

    /** Whether the token at [k] is a phone number's or the number of something: never a field's (rule 10). */
    fun isCode(k: Int): Boolean = code.getOrElse(k) { false }

    /** Whether the token at [k] is somebody else's: read already, a number of something, a link. */
    fun isTaken(k: Int): Boolean = isRead(k) || isCode(k) || tokens.at(k)?.kind == TokenKind.ASIDE

    /** Whether the token at [k] is figures too many to be said in a title: a code's, wherever they stand. */
    fun isLongNumber(k: Int): Boolean =
        tokens.at(k)?.let { it.kind == TokenKind.NUMBER && it.text.length >= CODE_DIGITS } == true

    fun span(from: Int, to: Int): TextSpan = tokens.span(from, to)

    /** The token at [k] as the text writes it. */
    fun raw(k: Int): String = text.substring(tokens[k].start, tokens[k].end)

    /** The tokens from [from] until [to] as the text writes them, a space where it has one or more. */
    fun said(from: Int, to: Int): String = said(from until to)

    /**
     * The tokens at [indices] as written; a space also where the ones between them were left out,
     * and none before a comma or a full stop, whatever stood there ("*Teatro Verdi*, piazza Duomo").
     */
    fun said(indices: Iterable<Int>): String = join(indices) { raw(it) }

    private inline fun join(indices: Iterable<Int>, word: (Int) -> String): String {
        val said = StringBuilder()
        var last = -1
        for (k in indices) {
            val apart = tokens[k].spaced || k != last + 1
            if (said.isNotEmpty() && apart && !tokens[k].isSymbol(CLOSING)) said.append(' ')
            said.append(word(k))
            last = k
        }
        return said.toString()
    }

    /**
     * The tokens at [indices] as a sentence writes them: words in capitals in lower case ("VISITA
     * CARDIOLOGICA"), short ones kept where they are a name's letters ("ASL", "TAC"), and a capital
     * first.
     */
    fun sentence(indices: Iterable<Int>): String =
        capitalized(join(indices) { if (isShouted(it)) raw(it).lowercase(Locale.ROOT) else raw(it) })

    private fun isShouted(k: Int): Boolean =
        isCapitals(k) && (tokens[k].text.length > ACRONYM_LETTERS || isPlain(tokens[k].text))

    /** Whether the token at [k] is a word written all in capitals, two letters or more. */
    fun isCapitals(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        if (token.kind != TokenKind.WORD || token.text.length < 2) return false
        return raw(k).none { it.isLetter() && !it.isUpperCase() }
    }

    /**
     * The tokens at [indices] as a name is written. Where it is in capitals, each word comes out
     * with its capital alone ("POLIAMBULATORIO SAN LUCA" is "Poliambulatorio San Luca"), the small
     * words between them in lower case ("Ospedale di Circolo"), and the letters that are a name by
     * themselves as they are ("ASL"). A name is in capitals when a word of it longer than such
     * letters is, or when what it was read beside is ([loud]): "ANNA ROSA" alone could be either.
     */
    fun name(indices: Iterable<Int>, loud: Boolean = false): String {
        val capitals = loud || indices.any { isCapitals(it) && tokens[it].text.length > ACRONYM_LETTERS }
        if (!capitals) return said(indices)
        var first = true
        return join(indices) { k ->
            val written = raw(k)
            val word = tokens[k].text
            val named = when {
                !isCapitals(k) || word in TextLexicon.initials -> written

                // "DOTT.SSA": the tail of a title, written against its full stop
                !first && isTail(k) -> written.lowercase(Locale.ROOT)

                !first && word in TextLexicon.small -> written.lowercase(Locale.ROOT)

                else -> capitalized(written.lowercase(Locale.ROOT))
            }
            if (tokens[k].kind == TokenKind.WORD) first = false
            named
        }
    }

    /** A word of the language and no name's letters: in capitals it is only shouted. */
    private fun isPlain(word: String): Boolean =
        word in TextLexicon.appointments || word in TextLexicon.weak || word in TextLexicon.linkers ||
            word in TextLexicon.articles ||
            word in TextLexicon.glue || word in TextLexicon.afterTitle

    private fun isTail(k: Int): Boolean =
        !tokens[k].spaced && tokens[k].text.length <= TAIL_LETTERS && tokens.isSymbol(k - 1, ".")

    /**
     * Whether the token at [k] ends a sentence: a new line, "!", "?", ";", or a full stop that is not
     * an abbreviation's ("Dott. Verdi", "S. Luca", "n. 3") and has a space, or nothing, after it
     * ("10.30"). A letter joined to what is before it is no abbreviation: "in room 4B." ends there.
     */
    fun endsSentence(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        if (token.kind == TokenKind.BREAK) return true
        if (token.kind != TokenKind.SYMBOL) return false
        if (token.isSymbol("!?;…")) return true
        if (!token.isSymbol(".")) return false
        val next = tokens.at(k + 1)
        if (next != null && !next.spaced && next.kind != TokenKind.BREAK) return false
        val before = tokens.at(k - 1) ?: return true
        val abbreviated = before.kind == TokenKind.WORD && !token.spaced &&
            ((before.text.length == 1 && before.spaced) || before.text in TextLexicon.abbreviations)
        return !abbreviated
    }

    /** Whether no sentence ends between the tokens [from] and [to]. */
    fun sameSentence(from: Int, to: Int): Boolean = (minOf(from, to) until maxOf(from, to)).none { endsSentence(it) }

    /**
     * Whether a picture stands right before the token at [k]: an emoji that labels nothing is no
     * token, and it ends what was being said as a full stop does ("alle 11 😊 Se non riesci").
     */
    fun gap(k: Int): Boolean {
        val from = tokens.at(k - 1)?.end ?: return false
        val to = tokens.at(k)?.start ?: return false
        var i = from
        while (i < to) {
            val point = text.codePointAt(i)
            val type = Character.getType(point)
            if (type == Character.OTHER_SYMBOL.toInt() || type == Character.UNASSIGNED.toInt()) return true
            i += Character.charCount(point)
        }
        return false
    }

    /**
     * Whether the word at [k], written after a figure, is what the figure counts: "10 lezioni", "4
     * persone", "3 mesi". The figure is no number of a house, and what it counts no title.
     */
    fun isCounted(k: Int): Boolean {
        val word = tokens.at(k) ?: return false
        return word.kind == TokenKind.WORD && word.spaced && (
            word.text in TextWords.units || word.text in TextWords.several || word.text in TextLexicon.appointments
            )
    }

    /** Whether the word at [k] is written with a capital and is no word of a date ("Domani", "Lunedì"). */
    fun isName(k: Int): Boolean {
        val token = tokens.at(k) ?: return false
        return token.kind == TokenKind.WORD && token.capital && !isTaken(k) && !TextWords.isKnown(token.text)
    }

    companion object {
        /** [value] with its first letter a capital. */
        fun capitalized(value: String): String {
            if (value.isEmpty()) return value
            val first = value.codePointAt(0)
            val upper = Character.toTitleCase(first)
            if (upper == first) return value
            return String(Character.toChars(upper)) + value.substring(Character.charCount(first))
        }

        /**
         * [value] cut where a word ends, no longer than [max]; whole when it is that short already.
         * Never half of a word: one longer than [max] by itself is cut at [max].
         */
        fun cut(value: String, max: Int): String {
            if (value.length <= max) return value
            val space = value.lastIndexOf(' ', max)
            val end = if (space > 0) {
                space
            } else if (Character.isHighSurrogate(value[max - 1])) {
                max - 1
            } else {
                max
            }
            return value.substring(0, end).trimEnd(' ', ',', ';', ':', '-', '(')
        }

        /** The tail of a title after its full stop is no longer than this: "Dott.ssa", "Sig.ra", "Sig.na". */
        const val TAIL_LETTERS = 3

        /** The signs written against the word before them. */
        private const val CLOSING = ",.;:!?)"

        /** Figures this long are a code's wherever they stand: a title ends before them. */
        private const val CODE_DIGITS = 5

        /** In capitals and no longer than this, a word may be a name's letters: "ASL", "TAC". */
        private const val ACRONYM_LETTERS = 4
    }
}
