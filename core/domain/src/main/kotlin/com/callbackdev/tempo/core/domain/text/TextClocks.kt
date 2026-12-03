package com.callbackdev.tempo.core.domain.text

import java.time.LocalTime

/**
 * An hour as it was written, before it is decided which half of the day it is in (rule 5).
 * [settled]: the text itself said the half ("3pm", "9 di sera", "03:00", "mezzogiorno"), and
 * nothing moves it. Otherwise an hour from 1 to 6 is the afternoon's, with its minutes in figures
 * too ("alle 3", "alle 4.30"): people write it so, a template writes the zero, and an appointment
 * in those hours of the night is rare. [digital]: its minutes are figures ("10:30"), which makes a
 * run of figures an hour where a figure alone would need a word to say so.
 */
internal data class Clock(
    val hour: Int,
    val minute: Int,
    val from: Int,
    val to: Int,
    val digital: Boolean = false,
    val settled: Boolean = false,
    val pm: Boolean? = null,
) {
    /** The time this is, [daypart] being the part of the day said before it ("stasera alle 8"). */
    fun time(daypart: Daypart?): LocalTime {
        val moved = when {
            settled -> hour
            daypart != null -> daypart.hour(hour)
            hour in AFTERNOON_HOURS -> hour + HALF_DAY
            else -> hour
        }
        return LocalTime.of(moved % DAY, minute)
    }

    /** As written, on the 24-hour clock. */
    val written: LocalTime get() = LocalTime.of(hour % DAY, minute)

    fun said(pm: Boolean, to: Int = this.to): Clock {
        val moved = if (pm) (if (hour < HALF_DAY) hour + HALF_DAY else hour) else (if (hour == HALF_DAY) 0 else hour)
        return copy(hour = moved, to = to, settled = true, pm = pm)
    }

    fun inThe(daypart: Daypart, to: Int): Clock = copy(hour = daypart.hour(hour), to = to, settled = true)

    private companion object {
        val AFTERNOON_HOURS = 1..6
        const val HALF_DAY = 12
        const val DAY = 24
    }
}

/** A time read at a place of the text, or the two ends of a range. */
internal class TimeRead(val start: Clock, val end: Clock? = null) {
    val to: Int get() = (end ?: start).to
}

/**
 * Reads times: the figures ("10:30", "15-16", "3pm"), the hours as they are said ("alle 9 e
 * mezza", "half past 3", "mezzogiorno") and the ranges. It only reads: what a reading becomes is
 * [TextDates]'s to decide.
 */
internal class Clocks(private val tokens: Tokens) {
    /**
     * The time written at [j], where the words before it said one comes ("alle", "ore", "at"): there a
     * figure alone is an hour. [minutes] false where "e" joins two hours ("tra le 9 e le 13").
     */
    fun at(j: Int, minutes: Boolean = true): TimeRead? {
        val token = tokens.at(j) ?: return null
        return when (token.kind) {
            TokenKind.NUMBER -> {
                val run = tokens.runAt(j)
                // "ore 12 euro"
                if (tokens.isAmount(run)) return null
                if (run.numbers.size > 1) return ofRun(run, hint = true)
                val hour = hour(run) ?: return null
                TimeRead(qualified(if (minutes) spoken(hour) else hour))
            }

            TokenKind.WORD -> {
                val named = named(j)
                val hour = TextWords.italianHours[token.text]
                when {
                    named != null -> TimeRead(qualified(named))

                    hour != null ->
                        Clock(hour, 0, j, j + 1).let { TimeRead(qualified(if (minutes) spoken(it) else it)) }

                    else -> null
                }
            }

            else -> null
        }
    }

    /**
     * A run of figures as a time or a range: "10:30", "10.30", "10,30", "10:30:00", "15-16",
     * "9.30-11". Without a [hint] that a time is expected, figures that are as easily something
     * else are not one: "10,30", "3-4", and "10.42" where "10.30" is.
     */
    fun ofRun(run: Run, hint: Boolean): TimeRead? {
        val dash = run.seps.indexOf('-')
        if (dash < 0) {
            val clock = clock(run, 0, run.numbers.size) ?: return null
            val loose = run.seps[0] == ',' || (run.seps[0] == '.' && clock.minute % ROUND_MINUTES != 0)
            if (loose && !hint) return null
            return TimeRead(qualified(clock))
        }
        if (run.seps.lastIndexOf('-') != dash) return null
        val start = clock(run, 0, dash + 1) ?: return null
        val end = qualified(clock(run, dash + 1, run.numbers.size) ?: return null)
        if (!start.digital && !end.digital && !end.settled && !hint) return null
        return TimeRead(start, end)
    }

    /** The hour a number alone is, where one is expected: no "12th", no "10k". */
    fun hour(run: Run): Clock? {
        val after = tokens.at(run.to)
        if (after != null && after.kind == TokenKind.WORD && !after.spaced && meridiem(run.to) == null) return null
        return clock(run, 0, 1)
    }

    /** The numbers [a] until [b] of [run] as one clock time, or null. */
    private fun clock(run: Run, a: Int, b: Int): Clock? {
        val count = b - a
        val hour = run.numbers[a]
        if (count !in 1..3 || hour.text.length > 2) return null
        if (count >= 2 && (run.seps[a] !in ":.," || !isSixtieth(run.numbers[a + 1]))) return null
        if (count == 3 && (run.seps[a] != ':' || run.seps[a + 1] != ':' || !isSixtieth(run.numbers[a + 2]))) return null
        val minute = if (count >= 2) run.numbers[a + 1].number else 0
        if (hour.number > LAST_HOUR || (hour.number == LAST_HOUR && minute != 0)) return null
        val zero = hour.text.length == 2 && hour.text[0] == '0'
        return Clock(
            hour.number,
            minute,
            run.from + 2 * a,
            run.from + 2 * (b - 1) + 1,
            digital = count >= 2,
            settled = zero,
        )
    }

    private fun isSixtieth(token: Token): Boolean = token.text.length == 2 && token.number < SIXTY

    /** The minutes said after an hour: "9 e mezza", "9 e un quarto", "10 meno un quarto", "9 e 30". */
    private fun spoken(clock: Clock): Clock {
        if (clock.digital) return clock
        val j = clock.to
        if (tokens.isWord(j, "e")) {
            if (tokens.isWord(j + 1, "mezza", "mezzo")) return clock.copy(minute = 30, to = j + 2)
            if (tokens.isWord(j + 1, "un") && tokens.isWord(j + 2, "quarto")) return clock.copy(minute = 15, to = j + 3)
            if (tokens.isWord(j + 1, "tre") && tokens.isWord(j + 2, "quarti")) {
                return clock.copy(minute = 45, to = j + 3)
            }
            val minutes = quantity(j + 1)
            val counts = tokens.word(j + 2)?.let {
                it in TextWords.months || (it in TextWords.units && it !in TextWords.minutes)
            }
            if (minutes != null && minutes in 5..55 && minutes % ROUND_MINUTES == 0 && counts != true) {
                return clock.copy(minute = minutes, to = j + 2)
            }
        }
        if (tokens.isWord(j, "meno") && clock.hour > 0) {
            if (tokens.isWord(j + 1, "un") && tokens.isWord(j + 2, "quarto")) {
                return clock.copy(hour = clock.hour - 1, minute = 45, to = j + 3)
            }
            val minutes = quantity(j + 1)
            if (minutes != null && minutes in 5..25 && minutes % ROUND_MINUTES == 0) {
                return clock.copy(hour = clock.hour - 1, minute = SIXTY - minutes, to = j + 2)
            }
        }
        return clock
    }

    private fun quantity(j: Int): Int? {
        val token = tokens.at(j) ?: return null
        return when (token.kind) {
            TokenKind.NUMBER -> token.number.takeIf { token.text.length <= 2 && tokens.isAlone(j) }
            TokenKind.WORD -> TextWords.numbers[token.text]
            else -> null
        }
    }

    /** What may follow an hour and says its half of the day: "pm", "o'clock", "di sera", "in the evening". */
    private fun qualified(clock: Clock): Clock {
        var read = clock
        var j = read.to
        if (tokens.isWord(j, "o") && tokens.isSymbol(j + 1, "'") && tokens.isWord(j + 2, "clock")) {
            j += 3
            read = read.copy(to = j)
        }
        val meridiem = meridiem(j)
        if (meridiem != null && read.hour in 1..12) return read.said(meridiem.first, meridiem.second)
        val italian = tokens.isWord(j, "di", "del", "della")
        val english = tokens.isWord(j, "in") && tokens.isWord(j + 1, "the")
        val part = when {
            italian -> TextWords.afterHour[tokens.word(j + 1)]
            english -> TextWords.afterHour[tokens.word(j + 2)]
            tokens.isWord(j, "at") && tokens.isWord(j + 1, "night") -> Daypart.NIGHT
            else -> null
        } ?: return read
        return read.inThe(part, if (english) j + 3 else j + 2)
    }

    /** "am", "pm", "a.m.", "p.m." at [j]: whether it is the afternoon's, and where it ends. */
    fun meridiem(j: Int): Pair<Boolean, Int>? {
        val word = tokens.word(j) ?: return null
        if (word == "am" || word == "pm") return (word == "pm") to j + 1
        if (word != "a" && word != "p") return null
        val dotted = tokens.isSymbol(j + 1, ".") && tokens.isWord(j + 2, "m") &&
            !tokens[j + 1].spaced && !tokens[j + 2].spaced
        if (!dotted) return null
        val closed = tokens.isSymbol(j + 3, ".") && !tokens[j + 3].spaced
        return (word == "p") to if (closed) j + 4 else j + 3
    }

    /** The hours that have a name, and the English ones said from the half or the quarter. */
    fun named(j: Int): Clock? {
        val hour = when (tokens.word(j)) {
            "mezzogiorno", "noon", "midday" -> 12
            "mezzanotte", "midnight" -> 0
            else -> return past(j)
        }
        val half = tokens.isWord(j + 1, "e") && tokens.isWord(j + 2, "mezzo", "mezza")
        return Clock(hour, if (half) 30 else 0, j, if (half) j + 3 else j + 1, settled = true)
    }

    /** "half past 3", "a quarter past 3", "quarter to 4". */
    private fun past(j: Int): Clock? {
        val k = if (tokens.isWord(j, "a")) j + 1 else j
        val minute = when {
            tokens.isWord(k, "half") && tokens.isWord(k + 1, "past") -> 30
            tokens.isWord(k, "quarter") && tokens.isWord(k + 1, "past") -> 15
            tokens.isWord(k, "quarter") && tokens.isWord(k + 1, "to") -> -15
            else -> return null
        }
        val hour = quantity(k + 2)?.takeIf { it in 1..12 } ?: return null
        return if (minute > 0) Clock(hour, minute, j, k + 3) else Clock(hour - 1, SIXTY + minute, j, k + 3)
    }

    /**
     * The time the words at [i] bring in ("alle 9", "ore 10:30", "dalle 15 alle 16", "tra le 9 e le
     * 13", "at 3", "from 3 to 4pm"), or null when they bring none. [afterPiece]: a date or a time
     * ends right before [i], so a number there is its own and "ore" is no unit ("12/12/2026 ore 10").
     */
    fun introduced(i: Int, afterPiece: Boolean): TimeRead? {
        var j = i + 1
        when (tokens[i].text) {
            "alle" -> {
                if (tokens.isWord(j, "ore")) j++
                return at(j)?.let { connect(it, PLAIN) }
            }

            "all" -> {
                // "all'una"; "all'8" is a day
                if (!tokens.isSymbol(j, "'")) return null
                return at(j + 1)?.takeIf { it.start.hour == 1 && !it.start.digital }?.let { connect(it, PLAIN) }
            }

            "ore", "h" -> {
                // "48 ore", "48h": so many hours, never an hour
                if (tokens.isNumber(i - 1) && !afterPiece) return null
                if (tokens.isSymbol(j, ".")) j++
                return at(j)?.let { connect(it, PLAIN) }
            }

            "dalle" -> return at(afterHourWord(j))?.let { connect(it, UNTIL_ITALIAN) }

            "verso", "per" -> {
                // "verso l'una"; "per l'8" is a day
                if (tokens.isWord(j, "l") && tokens.isSymbol(j + 1, "'")) {
                    return at(j + 2)?.takeIf { it.start.hour == 1 && !it.start.digital }
                }
                if (!tokens.isWord(j, "le")) return null
                return at(afterHourWord(j + 1))?.let { connect(it, PLAIN) }
            }

            "tra", "fra" -> {
                if (!tokens.isWord(j, "le")) return null
                j++
                if (tokens.isWord(j, "ore")) j++
                return at(j, minutes = false)?.let { connect(it, AND_ITALIAN) }?.takeIf { it.end != null }
            }

            "between" -> return at(j, minutes = false)?.let { connect(it, AND_ENGLISH) }?.takeIf { it.end != null }

            "from" -> return at(j)
                ?.let { connect(it, PLAIN) }
                ?.takeIf { it.end != null || it.start.digital || it.start.settled }

            "at" -> {
                if (tokens.isWord(j, "about", "around", "approximately")) j++
                val read = at(j)?.let { connect(it, PLAIN) } ?: return null
                // "at 3 Main Street", "at 3 locations": a bare figure after "at" is an hour unless it counts something
                val bare = read.end == null && !read.start.digital && !read.start.settled
                return read.takeIf { !bare || endsHour(read.to) }
            }

            else -> return null
        }
    }

    /** Past "ore", "h" or "h." at [j]: "dalle ore 15", "alle h. 11". */
    private fun afterHourWord(j: Int): Int = when {
        tokens.isWord(j, "h") && tokens.isSymbol(j + 1, ".") -> j + 2
        tokens.isWord(j, "ore", "h") -> j + 1
        else -> j
    }

    private fun endsHour(j: Int): Boolean {
        val after = tokens.at(j) ?: return true
        return when (after.kind) {
            TokenKind.NUMBER -> false
            TokenKind.WORD -> after.text !in TextWords.units && (!after.capital || TextWords.isKnown(after.text))
            else -> true
        }
    }

    /**
     * [read] with the end that follows it, when one does: "- 16", "to 4pm", "fino alle 16", and after
     * "dalle", "tra le" and "between" their own "alle", "e le", "and". The end is read as an hour: it
     * comes after one.
     */
    fun connect(read: TimeRead, words: Set<String>): TimeRead {
        if (read.end != null) return read
        var j = read.start.to
        when {
            tokens.isWord(j, "fino") && tokens.isWord(j + 1, "alle") -> j += 2
            tokens.isSymbol(j, "-") || tokens.word(j)?.let { it in words } == true -> j++
            else -> return read
        }
        if (tokens.isWord(j, "alle", "le")) j++
        val end = at(afterHourWord(j))?.takeIf { it.end == null }?.start ?: return read
        // "ore 9 - 12 dicembre": the 12 is the date's
        if (!end.digital && tokens.word(end.to) in TextWords.months) return read
        return TimeRead(read.start, end)
    }

    /**
     * The times [read] is. A range is settled together: "pm" after the end speaks for the start too
     * ("3-4pm", but "11-1pm" starts in the morning), and an end written as an hour is the first one
     * after the start ("dalle 9 alle 5" ends at 17, "dalle 22 alle 2" at 2).
     */
    fun resolve(read: TimeRead, daypart: Daypart?): Pair<LocalTime, LocalTime?> {
        val end = read.end ?: return read.start.time(daypart) to null
        var first = read.start
        val pm = end.pm
        if (pm != null && !first.settled && first.hour in 1..12) {
            first = first.said(pm).takeIf { it.written <= end.written } ?: first.said(!pm)
        }
        val from = first.time(daypart)
        if (end.settled) return from to end.written
        val preferred = end.time(daypart)
        val other = if (preferred == end.written) end.written.plusHours(HALF_DAY) else end.written
        val to = when {
            preferred > from -> preferred
            end.hour in 1..11 && other > from -> other
            else -> end.written
        }
        return from to to
    }

    /**
     * [read] as an evening's, where the text does not say which half of the day its hour from 7 to
     * 11 is in ("alle 8", "8.30", "dalle 8 alle 10"): what the hour of a dinner is, for the caller
     * that knows it is one (rule 5). Null where the text settles it ("08:00", "8 am", "8 di
     * mattina"), by its end too: "dalle 8 alle 09:30" is a morning, and no evening that ends the
     * day after.
     */
    fun evening(read: TimeRead): Pair<LocalTime, LocalTime?>? {
        if (read.start.hour !in EVENING_HOURS) return null
        val plain = resolve(read, null)
        val late = resolve(read, Daypart.EVENING)
        if (late.first == plain.first) return null
        val forward = plain.second?.let { it > plain.first } ?: false
        val backward = late.second?.let { it <= late.first } ?: false
        return late.takeUnless { read.end?.settled == true && forward && backward }
    }

    companion object {
        /** After an hour brought in by "alle", "ore", "at" or by nothing: a dash, or these words. */
        val PLAIN = setOf("to", "until", "till")
        private val UNTIL_ITALIAN = setOf("alle")
        private val AND_ITALIAN = setOf("e")
        private val AND_ENGLISH = setOf("and")
        private const val ROUND_MINUTES = 5
        private const val SIXTY = 60
        private const val LAST_HOUR = 24
        private const val HALF_DAY = 12L
        private val EVENING_HOURS = 7..11
    }
}
