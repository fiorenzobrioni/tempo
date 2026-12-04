package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.TextSpan
import java.text.Normalizer

internal enum class TokenKind {
    WORD,
    NUMBER,
    SYMBOL,

    /** A new line. */
    BREAK,

    /** A template's label, an emoji or a word with its colon ([TextLabels]). */
    LABEL,

    /** A link, an email address: set aside whole, so nothing inside it is read. */
    ASIDE,
}

/**
 * A piece of the text. [text] is what the reading compares: a word folded to lower case with no
 * accents, a number's digits, a symbol's one character. [start] and [end] point into the text as
 * received, so whatever is read keeps where it was. [spaced]: white space, or nothing, came before.
 * [accented]: a word written with an accent, which [text] no longer shows ("giù" is no "giu").
 * [bare]: a label that is a word alone, with no colon after it ("Tel 02 1234567"): it speaks for
 * the figures right after it and for nothing else of its line ([TextLabels]).
 */
internal class Token(
    val kind: TokenKind,
    val text: String,
    val start: Int,
    val end: Int,
    val spaced: Boolean,
    val capital: Boolean = false,
    val role: LabelRole? = null,
    val accented: Boolean = false,
    val bare: Boolean = false,
) {
    /** A number's value; -1 for one too long to be anything but a code. */
    val number: Int get() = if (kind == TokenKind.NUMBER && text.length <= MAX_DIGITS) text.toInt() else -1

    fun isWord(vararg words: String): Boolean = kind == TokenKind.WORD && text in words

    fun isSymbol(symbols: String): Boolean = kind == TokenKind.SYMBOL && text[0] in symbols

    private companion object {
        const val MAX_DIGITS = 9
    }
}

/**
 * Figures joined by single separators with no space: "12/12/2026", "10:30", "800.123.123". It is
 * read whole or not at all (rule 10): "800.123.123" holds no "23.12".
 */
internal class Run(val from: Int, val to: Int, val numbers: List<Token>, val seps: String) {
    val digits: Int get() = numbers.sumOf { it.text.length }
}

/** The tokens of a text, and the few questions every reading asks of them. */
internal class Tokens(private val list: List<Token>) {
    val size: Int get() = list.size

    operator fun get(i: Int): Token = list[i]

    fun at(i: Int): Token? = list.getOrNull(i)

    fun word(i: Int): String? = at(i)?.takeIf { it.kind == TokenKind.WORD }?.text

    /** The month the word at [i] names: none is written with an accent ("giù" is no "giu", June's short name). */
    fun month(i: Int): Int? =
        at(i)?.takeIf { it.kind == TokenKind.WORD && !it.accented }?.let { TextWords.months[it.text] }

    fun isWord(i: Int, vararg words: String): Boolean = at(i)?.isWord(*words) == true

    fun isSymbol(i: Int, symbols: String): Boolean = at(i)?.isSymbol(symbols) == true

    fun isNumber(i: Int): Boolean = at(i)?.kind == TokenKind.NUMBER

    fun span(from: Int, to: Int): TextSpan = TextSpan(list[from].start, list[to - 1].end)

    /** The run that starts at the number at [i]. */
    fun runAt(i: Int): Run {
        val numbers = arrayListOf(list[i])
        val seps = StringBuilder()
        var j = i + 1
        while (true) {
            val sep = at(j)
            val next = at(j + 1)
            if (sep == null || next == null || sep.spaced || next.spaced) break
            if (!sep.isSymbol(SEPARATORS) || next.kind != TokenKind.NUMBER) break
            seps.append(sep.text)
            numbers += next
            j += 2
        }
        return Run(i, j, numbers, seps.toString())
    }

    /**
     * Whether the number at [i] is the first of its run, no figure joined to it from before. A run
     * is asked what it is at its first figure only: one as long as the text is then walked once.
     */
    fun startsRun(i: Int): Boolean {
        val sep = at(i - 1) ?: return true
        val before = at(i - 2) ?: return true
        return sep.spaced || list[i].spaced || !sep.isSymbol(SEPARATORS) || before.kind != TokenKind.NUMBER
    }

    /** Whether the number at [i] stands alone, no figure joined to it. */
    fun isAlone(i: Int): Boolean = isNumber(i) && runAt(i).numbers.size == 1

    /** Whether [run] is money or a share: "12,50 €", "€ 12", "12 euro", "12%". */
    fun isAmount(run: Run): Boolean {
        val after = at(run.to)
        return isSymbol(run.from - 1, MONEY) || after?.isSymbol("$MONEY%") == true ||
            (after?.kind == TokenKind.WORD && after.text in TextWords.currencies)
    }

    companion object {
        private const val SEPARATORS = "/-.,:"
        private const val MONEY = "€\$£"

        /** [text] cut once, its labels marked: what every reading of it starts from. */
        fun of(text: String): Tokens = Tokens(TextLabels.mark(TextTokens.of(text)))
    }
}

/**
 * A text cut into [Token]s (PLANNING.md §4.8, rule 11). One pass, no regular expression: the time
 * it takes grows with the text's length and nothing else (rule 12).
 *
 * What is normalized here, each token keeping its place in the text as received: case and accents
 * (composed or not, so NFC and NFD read the same); every kind of space; typographic apostrophes and
 * dashes; the emoji variation selector, joiners and skin tones, which are skipped; the chat apps'
 * markup, which is a space; an emoji that is not a label, a space too.
 */
internal object TextTokens {
    fun of(text: String): List<Token> {
        val tokens = ArrayList<Token>(text.length / 3 + 1)
        val asides = Asides(text)
        var spaced = true
        var i = 0
        while (i < text.length) {
            val point = text.codePointAt(i)
            val width = Character.charCount(point)
            if (isBreak(point)) {
                tokens += Token(TokenKind.BREAK, "\n", i, i + width, spaced)
                spaced = true
                i += width
                continue
            }
            if (isUnseen(point)) {
                i += width
                continue
            }
            val token = if (isSpace(point)) null else tokenAt(text, asides, i, point, spaced)
            if (token == null) {
                spaced = true
                i += width
            } else {
                tokens += token
                spaced = false
                i = token.end
            }
        }
        return tokens
    }

    private fun tokenAt(text: String, asides: Asides, i: Int, point: Int, spaced: Boolean): Token? {
        val aside = asides.end(i, spaced)
        return when {
            aside > i -> Token(TokenKind.ASIDE, "", i, aside, spaced)

            point in '0'.code..'9'.code -> number(text, i, spaced)

            isLetter(point) -> word(text, i, spaced)

            else -> {
                val width = Character.charCount(point)
                val role = TextLabels.role(point)
                val symbol = symbol(point)
                when {
                    role != null -> Token(TokenKind.LABEL, "", i, i + width, spaced, role = role)

                    symbol != null -> Token(TokenKind.SYMBOL, symbol.toString(), i, i + width, spaced)

                    // an emoji that labels nothing, a pictograph: a space
                    else -> null
                }
            }
        }
    }

    private fun number(text: String, from: Int, spaced: Boolean): Token {
        var end = from
        while (end < text.length && text[end] in '0'..'9') end++
        // a figure in a keycap, "1️⃣", numbers a list: not a figure of the text
        var after = end
        if (after < text.length && text[after].code == VARIATION_SELECTOR) after++
        if (end == from + 1 && after < text.length && text[after].code == KEYCAP) {
            return Token(TokenKind.ASIDE, "", from, after + 1, spaced)
        }
        return Token(TokenKind.NUMBER, text.substring(from, end), from, end, spaced)
    }

    private fun word(text: String, from: Int, spaced: Boolean): Token {
        val folded = StringBuilder()
        var accented = false
        var end = from
        while (end < text.length) {
            val point = text.codePointAt(end)
            if (isLetter(point)) {
                val before = folded.length
                fold(point, folded)
                // one letter of the text, and not that letter in lower case: its accent was dropped
                if (point >= ASCII && folded.length == before + 1 && folded[before].code < ASCII) accented = true
            } else if (isMark(point)) {
                accented = true
            } else {
                break
            }
            end += Character.charCount(point)
        }
        val upper = Character.isUpperCase(text.codePointAt(from))
        return Token(TokenKind.WORD, folded.toString(), from, end, spaced, capital = upper, accented = accented)
    }

    /** [point] in lower case and without its accents: "Giovedì" and "giovedi" are one word. */
    private fun fold(point: Int, into: StringBuilder) {
        val lower = Character.toLowerCase(point)
        if (lower < ASCII) {
            into.append(lower.toChar())
            return
        }
        for (char in Normalizer.normalize(String(Character.toChars(lower)), Normalizer.Form.NFD)) {
            if (!isMark(char.code)) into.append(char)
        }
    }

    /**
     * Where the links and the email addresses of a text end: a link's "/2027/04/19/" is not a date.
     * A link with its scheme is seen anywhere, and so is an address, from where its name starts
     * ("<info@example.com>", "email:mario@example.com"); a site written with a path and no scheme
     * ("example.com/prenota") where a word would start: after a space, or after what opens a
     * bracket or a quote. What closes one, and the comma or the full stop of the sentence, is not
     * part of any of them.
     *
     * It remembers the run with no blank it last looked at, and where the next "@" and "/" of it
     * are: a text that is one long run is still gone over once (rule 12).
     */
    private class Asides(private val text: String) {
        private var runEnd = 0
        private var trimmedEnd = 0
        private val at = Seek('@')
        private val slash = Seek('/')
        private var named = -1
        private var nameStart = 0

        /** Where the link or the address starting at [from] ends, or [from] when there is none. */
        fun end(from: Int, spaced: Boolean): Int {
            val link = SCHEMES.any { text.regionMatches(from, it, 0, it.length, ignoreCase = true) }
            if (!link && text[from] in OPENING) return from
            val end = runEnd(from)
            if (end <= from) return from
            if (link) return end
            val at = at.next(from + 1, end)
            if (at >= 0 && nameStart(at) == from && text[at - 1].isLetterOrDigit() && hasDomain(text, at + 1, end)) {
                return end
            }
            if (!spaced && (from == 0 || text[from - 1] !in OPENING)) return from
            val slash = slash.next(from + 1, end)
            return if (slash >= 0 && hasDomain(text, from, slash)) end else from
        }

        /** Where the name before the "@" at [at] starts: letters, figures and the few signs a name is written with. */
        private fun nameStart(at: Int): Int {
            if (at != named) {
                var start = at
                while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] in NAME_SIGNS)) start--
                named = at
                nameStart = start
            }
            return nameStart
        }

        /** The end of the run with no blank that holds [from], less what closes a sentence or a bracket. */
        private fun runEnd(from: Int): Int {
            if (from >= runEnd) {
                var end = from
                while (end < text.length && !isBlank(text[end].code)) end++
                runEnd = end
                while (end > from && text[end - 1] in CLOSING) end--
                trimmedEnd = end
            }
            return trimmedEnd
        }

        /** The next [char] of the run, looked for once: asked again from further on, it is where it was. */
        private inner class Seek(private val char: Char) {
            private var from = 0
            private var found = -1

            /** The first [char] from [start] until [end], or -1. */
            fun next(start: Int, end: Int): Int {
                if (start < from || start > found) {
                    var i = start
                    while (i < runEnd && text[i] != char) i++
                    from = start
                    found = i
                }
                return if (found < end) found else -1
            }
        }
    }

    /** Whether [from] until [to] ends as a site's name does: a dot, then two letters or more. */
    private fun hasDomain(text: String, from: Int, to: Int): Boolean {
        var dot = to - 1
        while (dot > from && text[dot].isLetter()) dot--
        return dot > from && text[dot] == '.' && to - dot > 2 && (from until dot).any { text[it].isLetter() }
    }

    private fun symbol(point: Int): Char? = when (point) {
        '\''.code, 0x2019, 0x2018, 0x02BC, 0xB4 -> '\''

        '-'.code, 0x2010, 0x2011, 0x2012, 0x2013, 0x2014, 0x2212 -> '-'

        0xB0, 0xBA -> '°'

        0xAA -> 'ª'

        0x201C, 0x201D, 0x201E, 0xAB, 0xBB -> '"'

        0x2026 -> '…'

        else -> when {
            point < ASCII -> point.toChar()

            Character.getType(point) == Character.CURRENCY_SYMBOL.toInt() && point <= Char.MAX_VALUE.code ->
                point.toChar()

            else -> null
        }
    }

    // The ordinal marks of "1º" and "1ª" are letters to Unicode, and a degree sign to a date.
    private fun isLetter(point: Int): Boolean = Character.isLetter(point) && point != 0xBA && point != 0xAA

    private fun isBreak(point: Int): Boolean =
        point == '\n'.code || point == 0x0B || point == 0x0C || point == 0x2028 || point == 0x2029

    private fun isBlank(point: Int): Boolean = Character.isWhitespace(point) || Character.isSpaceChar(point)

    private fun isSpace(point: Int): Boolean = isBlank(point) || (point < ASCII && point.toChar() in MARKUP)

    private fun isMark(point: Int): Boolean = when (Character.getType(point)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        -> true

        else -> false
    }

    /** Drawn with what is before it, or not at all: skipped, and no space either. */
    private fun isUnseen(point: Int): Boolean =
        isMark(point) || Character.getType(point) == Character.FORMAT.toInt() || point in SKIN_TONES

    private val SCHEMES = listOf("http://", "https://", "www.")

    /** Between the letters and the figures of an address's name. */
    private const val NAME_SIGNS = "._%+-"

    /** What a site may stand right after, with no space: a bracket, a quote, a colon. */
    private const val OPENING = "<([\"'\u00AB:"

    /** What is written against an address and is not part of it. */
    private const val CLOSING = ".,;:!?)>]\"'\u00BB"
    private val SKIN_TONES = 0x1F3FB..0x1F3FF

    /** What the chat apps wrap a word in to draw it bold, slanted, struck or as code. */
    private const val MARKUP = "*_~`"
    private const val ASCII = 0x80
    private const val VARIATION_SELECTOR = 0xFE0F
    private const val KEYCAP = 0x20E3
}
