package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.NumericDateOrder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** A date read, and the [other] one the same figures could be ("3/4"). */
internal class DateRead(val date: LocalDate, val other: LocalDate? = null)

/** A date read, and the token after its last. */
internal class DateAt(val read: DateRead, val to: Int)

/**
 * Reads dates: the figures ("12/12/2026", "2026-12-12"), a day with its month's name ("12
 * dicembre", "Dec 12th"), a day alone ("il 12"), and which year a date without one is in. It only
 * reads: what a reading becomes is [TextDates]'s to decide.
 */
internal class Days(private val tokens: Tokens, private val today: LocalDate, private val order: NumericDateOrder) {
    /** The date written at [j], in any of the forms a weekday may stand before. */
    fun at(j: Int): DateAt? {
        val token = tokens.at(j) ?: return null
        return when (token.kind) {
            TokenKind.NUMBER -> {
                val run = tokens.runAt(j)
                if (run.numbers.size > 1) {
                    daysOfMonth(run) ?: ofRun(run)?.let { DateAt(it, run.to) }
                } else {
                    dayAndMonth(j) ?: dayAlone(j)
                }
            }

            TokenKind.WORD -> monthAndDay(j)

            else -> null
        }
    }

    /**
     * A run of figures as a date: "12/12", "12/12/2026", "12-12-26", "12.12.2026", "2026-12-12".
     * Two figures with a dash are never one ("9-12" is hours); two with a dot ("12.12") are read
     * here, and it is the caller that knows whether a time was the likelier. Two figures that count
     * several of something are one or the other of them, and no date: "10/15 minuti", "3/4 persone".
     */
    fun ofRun(run: Run): DateRead? {
        val seps = run.seps
        val numbers = run.numbers
        if (seps.isEmpty() || seps[0] !in "/-." || seps.any { it != seps[0] }) return null
        return when {
            numbers.size == 2 -> if (seps[0] == '-' || counts(run.to)) null else numeric(numbers[0], numbers[1], null)
            numbers.size != 3 -> null
            numbers[0].text.length == YEAR_DIGITS -> iso(numbers)
            else -> year(numbers[2])?.let { numeric(numbers[0], numbers[1], it) }
        }
    }

    /** "15-16 dicembre": two days of one month, read as the first of them. */
    fun daysOfMonth(run: Run): DateAt? {
        if (run.numbers.size != 2 || run.seps != "-") return null
        val first = run.numbers[0]
        val last = run.numbers[1]
        if (first.text.length > 2 || last.text.length > 2 || first.number >= last.number) return null
        return monthFrom(run.to, first.number)
    }

    /** "12 dicembre", "12 dic. 2026", "1° dicembre", "12th of December", "dal 15 al 18 dicembre". */
    fun dayAndMonth(i: Int): DateAt? {
        val day = day(i) ?: return null
        var j = afterOrdinal(i)
        if (tokens.month(j) == null && !tokens.isWord(j, "di", "of")) {
            // a span of days is read as its first: "dal 15 al 18 dicembre", "15 - 16 December"
            if (!tokens.isWord(j, "al", "to") && !tokens.isSymbol(j, "-")) return null
            val last = day(j + 1) ?: return null
            if (last <= day) return null
            j = afterOrdinal(j + 1)
        }
        if (tokens.isWord(j, "di", "of")) j++
        return monthFrom(j, day)
    }

    /** "December 12", "Dec. 12th, 2026". */
    fun monthAndDay(i: Int): DateAt? {
        val month = tokens.month(i) ?: return null
        val j = afterMonth(i)
        val day = day(j) ?: return null
        val k = afterOrdinal(j)
        // "giu 5 minuti": a figure that counts several of something is no day
        if (counts(k)) return null
        val year = yearAt(k)
        return date(day, month, year?.first)?.let { DateAt(DateRead(it), year?.second ?: k) }
    }

    /** "il 12", "giovedì 12": the first such day from today on. */
    fun dayAlone(j: Int): DateAt? {
        val day = day(j) ?: return null
        val to = afterOrdinal(j)
        // "Thu 3pm", "sabato 20 persone": an hour, a count
        if (tokens.word(to)?.let { it in TextWords.units || it == "am" || it == "pm" } == true && !isHourWord(to)) {
            return null
        }
        var month = YearMonth.from(today)
        repeat(MONTHS_AHEAD) {
            if (month.isValidDay(day) && month.atDay(day) >= today) return DateAt(DateRead(month.atDay(day)), to)
            month = month.plusMonths(1)
        }
        return null
    }

    /** "giovedì 10 ore 9", "12/12 h. 10": with a figure after it, "ore" brings in the hour and counts no hours. */
    private fun isHourWord(j: Int): Boolean {
        if (!tokens.isWord(j, "ore", "h")) return false
        return tokens.isNumber(if (tokens.isSymbol(j + 1, ".")) j + 2 else j + 1)
    }

    /** Whether the word at [j] says the figures before it count several of something ([TextWords.several]). */
    private fun counts(j: Int): Boolean = tokens.word(j) in TextWords.several && !isHourWord(j)

    /** The month's name at [j] with [day], and the year after it when there is one: "primo dicembre 2027". */
    fun monthFrom(j: Int, day: Int): DateAt? {
        val month = tokens.month(j) ?: return null
        val k = afterMonth(j)
        val year = yearAt(k)
        return date(day, month, year?.first)?.let { DateAt(DateRead(it), year?.second ?: k) }
    }

    /** The day of a month the number at [j] is: alone, one or two digits, 1 to 31. */
    fun day(j: Int): Int? {
        val token = tokens.at(j) ?: return null
        if (token.kind != TokenKind.NUMBER || token.text.length > 2 || !tokens.isAlone(j)) return null
        val after = tokens.at(j + 1)
        // "12h", "12k": joined to a word that is no ordinal's ending
        if (after != null && after.kind == TokenKind.WORD && !after.spaced && after.text !in ORDINALS) return null
        return token.number.takeIf { it in 1..LONGEST_MONTH }
    }

    /** Past the ordinal's mark after the day at [j]: "1°", "12th". */
    fun afterOrdinal(j: Int): Int {
        val after = tokens.at(j + 1) ?: return j + 1
        val ending = after.kind == TokenKind.WORD && !after.spaced && after.text in ORDINALS
        return if (ending || after.isSymbol("°ª")) j + 2 else j + 1
    }

    /** Whether the day at [j] is written as an ordinal: "the 12th". */
    fun isOrdinal(j: Int): Boolean = afterOrdinal(j) == j + 2

    /** Past the month's name at [j], and the full stop of a short one. */
    private fun afterMonth(j: Int): Int {
        val short = TextWords.isShortMonth(tokens[j].text) && tokens.isSymbol(j + 1, ".") && !tokens[j + 1].spaced
        return if (short) j + 2 else j + 1
    }

    /** A year after a date's month, "2026" or ", 2026": the year and the token after it. */
    private fun yearAt(j: Int): Pair<Int, Int>? {
        val k = if (tokens.isSymbol(j, ",")) j + 1 else j
        val token = tokens.at(k) ?: return null
        if (token.kind != TokenKind.NUMBER || token.text.length != YEAR_DIGITS || !tokens.isAlone(k)) return null
        return token.number.takeIf { it in YEARS }?.let { it to k + 1 }
    }

    private fun year(token: Token): Int? = when (token.text.length) {
        YEAR_DIGITS -> token.number.takeIf { it in YEARS }
        2 -> CENTURY + token.number
        else -> null
    }

    private fun iso(numbers: List<Token>): DateRead? {
        val year = numbers[0].number.takeIf { it in YEARS } ?: return null
        if (numbers[1].text.length > 2 || numbers[2].text.length > 2) return null
        return date(numbers[2].number, numbers[1].number, year)?.let { DateRead(it) }
    }

    /**
     * Two figures as a day and a month (rule 2): in the reader's [order], the other way round being
     * the [DateRead.other] reading when it is a date too. A figure over 12 decides by itself.
     */
    private fun numeric(a: Token, b: Token, year: Int?): DateRead? {
        if (a.text.length > 2 || b.text.length > 2) return null
        val dayFirst = date(a.number, b.number, year)
        val monthFirst = if (a.number == b.number) null else date(b.number, a.number, year)
        val first = if (order == NumericDateOrder.DAY_MONTH) dayFirst else monthFirst
        val second = if (order == NumericDateOrder.DAY_MONTH) monthFirst else dayFirst
        return when {
            first != null -> DateRead(first, second)
            second != null -> DateRead(second)
            else -> null
        }
    }

    /**
     * The date a day and a month are, or null for one no calendar has (31/11; 29/02 in a year without
     * it). With no [year] (rule 1): the first time that day comes from thirty days ago on. So a date
     * just gone stays where it was, to be said past, and is never moved a year ahead; any other is
     * the next one.
     */
    fun date(day: Int, month: Int, year: Int?): LocalDate? {
        if (month !in 1..MONTHS || day !in 1..LONGEST_MONTH) return null
        if (year != null) return YearMonth.of(year, month).takeIf { it.isValidDay(day) }?.atDay(day)
        val floor = today.minusDays(PAST_DAYS)
        for (candidate in today.year - 1..today.year + 1) {
            val yearMonth = YearMonth.of(candidate, month)
            // the month's last day stands in for a day it lacks, so 29/02 is looked for in the year it would be in
            if (yearMonth.atDay(minOf(day, yearMonth.lengthOfMonth())) >= floor) {
                return yearMonth.takeIf { it.isValidDay(day) }?.atDay(day)
            }
        }
        return null
    }

    /** The date nearest to [date] that is a [weekday], and not before today when the one after is as near. */
    fun nearest(date: LocalDate, weekday: DayOfWeek): LocalDate {
        val before = date.with(TemporalAdjusters.previous(weekday))
        val after = date.with(TemporalAdjusters.next(weekday))
        val nearer = ChronoUnit.DAYS.between(before, date) < ChronoUnit.DAYS.between(date, after)
        return if (nearer && before >= today) before else after
    }

    private companion object {
        val ORDINALS = setOf("st", "nd", "rd", "th")
        val YEARS = 1900..2100
        const val YEAR_DIGITS = 4
        const val CENTURY = 2000
        const val MONTHS = 12
        const val LONGEST_MONTH = 31
        const val MONTHS_AHEAD = 12

        /** How far behind today a date with no year is still this year's (rule 1). */
        const val PAST_DAYS = 30L
    }
}
