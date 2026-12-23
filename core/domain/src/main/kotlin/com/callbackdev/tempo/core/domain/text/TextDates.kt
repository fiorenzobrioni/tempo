package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.TextSpan
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** Something read in the text, from one token until another. */
internal sealed interface Piece {
    val from: Int
    val to: Int
}

/**
 * A date read. [alternatives]: what else it could be, another reading of its figures first. [said]:
 * the weekday written beside it when the date is another. [daypart]: the part of the day its own
 * word names ("stasera"). [labelled], [deadline] and [time] are what ranks it among the text's
 * dates (rule 4): it follows a date label, it follows a deadline's words, a time comes with it.
 */
internal class DateFound(
    override val from: Int,
    override val to: Int,
    val date: Found<LocalDate>,
    val alternatives: List<LocalDate>,
    val said: DayOfWeek?,
    val daypart: Daypart?,
) : Piece {
    var labelled = false
    var deadline = false
    var time: TimeFound? = null
}

/**
 * A time read, with its [end] when it is a range, and the [date] it was written beside. [evening]:
 * the same words as an evening's hour, where they could be one and the text does not say ("alle 8"
 * as 20:00): for an appointment that is an evening's by its title (rule 5).
 */
internal class TimeFound(
    override val from: Int,
    override val to: Int,
    val start: Found<LocalTime>,
    val end: Found<LocalTime>?,
    val evening: TimeFound? = null,
) : Piece {
    var labelled = false
    var deadline = false
    var date: DateFound? = null
}

internal class LengthFound(override val from: Int, override val to: Int, val length: Found<Duration>) : Piece

/** A part of the day said where an hour would be: "nel pomeriggio", "in giornata" (no [daypart]). */
internal class VagueFound(override val from: Int, override val to: Int, val span: TextSpan, val daypart: Daypart?) :
    Piece

/**
 * Figures that are neither a date nor a time and are nobody's to read into a field (rule 10): a
 * phone number, the number of a booking or of a parcel.
 */
internal class CodeFound(override val from: Int, override val to: Int) : Piece

/** Everything read in a text, each list in the text's order. */
internal class TextFound(
    val dates: List<DateFound>,
    val times: List<TimeFound>,
    val lengths: List<LengthFound>,
    val vague: List<VagueFound>,
    val codes: List<CodeFound>,
)

/**
 * Finds every date and time of a text with its place in it (PLANNING.md §4.8): Italian and
 * English together, whatever [NumericDateOrder] only saying how "3/4" is read. Pure: today is
 * given, and no locale or clock is asked. Which of the dates is the event's is [TextEvent]'s.
 */
internal object TextDates {
    fun find(tokens: Tokens, today: LocalDate, order: NumericDateOrder): TextFound = Scan(tokens, today, order).find()
}

/**
 * One reading of a text, left to right: at each token the forms that can start there are tried, the
 * longest first, and what is read is stepped over. Then the labels, the deadlines and the pairs of
 * a date with its time are settled over the whole.
 */
private class Scan(private val tokens: Tokens, private val today: LocalDate, order: NumericDateOrder) {
    private val clocks = Clocks(tokens)
    private val days = Days(tokens, today, order)
    private val dates = ArrayList<DateFound>()
    private val times = ArrayList<TimeFound>()
    private val lengths = ArrayList<LengthFound>()
    private val vague = ArrayList<VagueFound>()
    private val codes = ArrayList<CodeFound>()
    private var last: Piece? = null

    fun find(): TextFound {
        var i = 0
        while (i < tokens.size) {
            i = when (tokens[i].kind) {
                TokenKind.NUMBER -> number(i)
                TokenKind.WORD -> word(i)
                else -> i + 1
            }
        }
        labels()
        deadlines()
        pairs()
        return TextFound(dates, times, lengths, vague, codes)
    }

    // Figures

    private fun number(i: Int): Int {
        val run = tokens.runAt(i)
        if (isNamedNumber(i)) return code(i, run.to)
        if (tokens.isAmount(run)) return run.to
        if (run.numbers.size > 1) return figures(run) ?: joined(run) ?: phone(run)?.let { code(i, it) } ?: run.to
        phone(run)?.let { return code(i, it) }
        days.dayAndMonth(i)?.let { return foundDate(i, it) }
        // "Giorno: 12": a day by itself after its label, as after "il"
        if (tokens.at(i - 1)?.role == LabelRole.DATE) {
            days.dayAlone(i)?.takeIf { endsDay(it.to) }?.let { return foundDate(i, it) }
        }
        // an hour by itself needs something that says it is one: "⏰ 10", "3pm", "3 del pomeriggio", "3 to 4pm"
        val labelled = tokens.at(i - 1)?.role == LabelRole.TIME
        val read = clocks.at(i, minutes = labelled)?.let { clocks.connect(it, Clocks.PLAIN) } ?: return i + 1
        val said = labelled || read.start.to > run.to || read.end?.settled == true
        return if (said) foundTime(read, i) else i + 1
    }

    /** A run of two figures or more: a date, a time, a range, or nothing of it (rule 10). */
    private fun figures(run: Run): Int? {
        days.daysOfMonth(run)?.let { return foundDate(run.from, it) }
        val expectsTime = expectsTime(run.from)
        // "12.12" is the 12th of December after "il", and 12:12 after an hour's word or a date
        val dotted = run.numbers.size == 2 && run.seps == "."
        if (!isNoDate(run) && (!dotted || (expectsDate(run.from) && !expectsTime))) {
            days.ofRun(run)?.let { return foundDate(run.from, DateAt(it, run.to)) }
        }
        if (dotted && !expectsTime && !isPrice(run.from) && isBeforeHour(run)) {
            days.ofRun(run)?.let { return foundDate(run.from, DateAt(it, run.to)) }
        }
        // "Ticket 20.00", "costo: 15.50": a price written with no sign of its money
        if (dotted && !expectsTime && isPrice(run.from)) return null
        val read = clocks.ofRun(run, expectsTime) ?: return null
        return foundTime(clocks.connect(read, Clocks.PLAIN), run.from)
    }

    /**
     * Whether the two figures with a dot of [run] stand right before an hour, which a time does not:
     * "31.12 ore 20", "12.12, h 21"; and before "alle" and "dalle" where no clock shows them ("28.12
     * alle 9"), since "9.10 alle 10.05" is from one hour to another.
     */
    private fun isBeforeHour(run: Run): Boolean {
        if (run.numbers[1].text.length != 2) return false
        val j = if (tokens.isSymbol(run.to, ",")) run.to + 1 else run.to
        if (tokens.isWord(j, "ore", "h")) return tokens.isNumber(if (tokens.isSymbol(j + 1, ".")) j + 2 else j + 1)
        return tokens.isWord(j, "alle", "dalle") && clocks.ofRun(run, hint = true) == null
    }

    /**
     * A date and its time written as one run, with a dash or a comma and no space between them:
     * "12/12/2026-10:30", "12/12,10.30". The one run that is read in two pieces (rule 10), and only
     * when each is whole: a date with its slashes or its dots, an hour with its minutes.
     */
    private fun joined(run: Run): Int? {
        val cut = run.seps.indexOfFirst { it in "-," }
        if (cut < 1 || run.seps.indexOfLast { it in "-," } != cut || run.seps[0] !in "/.") return null
        val middle = run.from + 2 * cut + 1
        val day = Run(run.from, middle, run.numbers.subList(0, cut + 1), run.seps.substring(0, cut))
        val hour = Run(middle + 1, run.to, run.numbers.subList(cut + 1, run.numbers.size), run.seps.substring(cut + 1))
        if (hour.numbers.size < 2) return null
        val date = days.ofRun(day) ?: return null
        val time = clocks.ofRun(hour, hint = true) ?: return null
        foundDate(day.from, DateAt(date, day.to))
        return foundTime(time, hour.from)
    }

    /** Whether the figures at [i] come after a word of price: "ticket 20.00", "totale: 15.50", "costo di 9.90". */
    private fun isPrice(i: Int): Boolean {
        val j = if (tokens.isSymbol(i - 1, ":") || tokens.isWord(i - 1, "di", "da", "of")) i - 2 else i - 1
        return tokens.word(j) in TextWords.prices
    }

    /**
     * Two figures with a slash that only look like a day and a month (rule 10): "24/7" and "7/7"
     * where nothing says a date comes; the part a long message was sent in, alone in its brackets
     * at a line's start ("(1/2)"); and two hours, one or the other, after an hour's words ("verso le
     * 5/6"), which are no time either.
     */
    private fun isNoDate(run: Run): Boolean {
        if (run.numbers.size != 2 || run.seps != "/") return false
        val first = run.numbers[0].text
        val second = run.numbers[1].text
        if (second == "7" && (first == "24" || first == "7") && !expectsDate(run.from)) return true
        val bracketed = tokens.isSymbol(run.from - 1, "([") && tokens.isSymbol(run.to, ")]")
        if (bracketed && tokens.at(run.from - 2).let { it == null || it.kind == TokenKind.BREAK }) return true
        val hours = run.numbers.all { it.text.length <= 2 && it.number <= LAST_HOUR }
        return hours && isHourAhead(run.from)
    }

    /** Whether the words before [i] bring in an hour: "alle", "ore", "verso le", "per le", "tra le". */
    private fun isHourAhead(i: Int): Boolean = tokens.isWord(i - 1, "alle", "ore") ||
        (tokens.isWord(i - 1, "le") && tokens.isWord(i - 2, "verso", "per", "tra", "fra", "entro", "dopo"))

    /** Whether a time is expected at [i]: after a time label, after "orario", right after a date. */
    private fun expectsTime(i: Int): Boolean {
        val before = tokens.at(i - 1) ?: return false
        if (before.role == LabelRole.TIME || before.isWord("orario", "orari")) return true
        val piece = last ?: return false
        if (piece !is DateFound && piece !is VagueFound) return false
        return (piece.to until i).all { tokens.isSymbol(it, ",-(") } && i - piece.to <= 1
    }

    /** Whether a date is expected at [i]: after a date label, after "il", "del", "giorno", "on". */
    private fun expectsDate(i: Int): Boolean {
        val before = tokens.at(i - 1) ?: return false
        if (before.role == LabelRole.DATE) return true
        if (before.isWord("il", "del", "dal", "al", "giorno", "data", "on", "date")) return true
        return before.isSymbol("'") && tokens.isWord(i - 2, "l", "dell", "dall", "all")
    }

    /** After "n.", "codice", "#": the number of something (rule 10). */
    private fun isNamedNumber(i: Int): Boolean {
        var j = i - 1
        while (tokens.isSymbol(j, ".:°#")) {
            if (tokens.isSymbol(j, "#")) return true
            j--
        }
        var fillers = 0
        while (true) {
            val word = tokens.word(j) ?: return false
            if (word in TextWords.numberNames) return true
            if (word !in TextWords.numberFillers || ++fillers > 2) return false
            j--
        }
    }

    /**
     * Where the phone number that starts with [run] ends, or null when the figures are not one:
     * seven digits or more, in one group or in several split by spaces, dots, dashes, slashes and
     * brackets. A group that reads as a date or a time by itself is not one of them.
     */
    private fun phone(run: Run): Int? {
        var digits = run.digits
        var end = run.to
        while (true) {
            var j = end
            while (tokens.isSymbol(j, "()-./") && j - end < 2) j++
            if (!tokens.isNumber(j)) break
            val group = tokens.runAt(j)
            if (group.numbers.size > 1 &&
                (days.ofRun(group) != null || clocks.ofRun(group, hint = false) != null)
            ) {
                break
            }
            digits += group.digits
            end = group.to
        }
        return end.takeIf { digits >= PHONE_DIGITS }
    }

    /** Kept apart from what is read: it is not [last], so nothing that follows it changes its meaning. */
    private fun code(from: Int, to: Int): Int {
        codes += CodeFound(from, to)
        return to
    }

    // Words

    private fun word(i: Int): Int = weekday(i) ?: monthFirst(i) ?: relativeDay(i) ?: daysFromNow(i) ?: introduced(i)
        ?: named(i) ?: length(i) ?: dayAlone(i) ?: vague(i) ?: (i + 1)

    private fun weekday(i: Int): Int? {
        val word = tokens[i].text
        val whole = TextWords.weekdays[word]
        val day = whole ?: TextWords.shortWeekdays[word] ?: return null
        openingHours(i)?.let { return it }
        var j = i + 1
        if (whole == null && tokens.isSymbol(j, ".")) j++
        // "mercoledì prossimo, 9 dicembre"
        if (whole != null && tokens.isWord(j, "prossimo")) j++
        if (tokens.isSymbol(j, ",")) j++
        val article = tokens.isWord(j, "il", "the")
        if (article) j++
        val at = days.at(j)?.takeUnless { !article && isHour(j, it.read, day) }
        if (at != null) {
            // "mar 12" is the 12th of March when that 12th is no Tuesday
            val fits = at.read.date.dayOfWeek == day || at.read.other?.dayOfWeek == day
            if (whole == null && word in TextWords.months && !fits) return null
            return foundDate(i, at, said = day)
        }
        // a short one is read beside a date, or beside its hour in figures: "Thu 10.30", "gio 10:30"
        if (whole == null && !isClock(j)) return null
        val before = tokens.word(i - 1)
        val after = tokens.word(i + 1)
        // "ogni lunedì", "lunedì scorso": not a day to come
        if (before in TextWords.habit || before in TextWords.gone || after in TextWords.gone) return i + 1
        val from = if (before in TextWords.coming) i - 1 else i
        val to = if (after == "prossimo" || (whole == null && tokens.isSymbol(i + 1, "."))) i + 2 else i + 1
        val first = today.with(TemporalAdjusters.next(day))
        val others = buildList {
            if (today.dayOfWeek == day) add(today)
            // "next Monday" is, to some, the Monday of next week
            if (before == "next") add(first.plusWeeks(1))
        }
        return add(DateFound(from, to, Found(first, tokens.span(from, to)), others, null, null))
    }

    /**
     * "giovedì 10.30": two figures with a dot after a weekday are its hour, as they are anywhere but
     * after "il" (rule 2), where their minutes are round as an hour's are. They stay a date when
     * that date is the weekday said, and near: "sabato 12.12" a week before Saturday the 12th.
     */
    private fun isHour(j: Int, read: DateRead, day: DayOfWeek): Boolean {
        if (!tokens.isNumber(j)) return false
        val run = tokens.runAt(j)
        if (run.numbers.size != 2 || run.seps != "." || clocks.ofRun(run, hint = false) == null) return false
        val date = read.date
        return date.dayOfWeek != day || date < today || date > today.plusDays(NEAR_DAYS)
    }

    /** Whether a time in figures with its minutes starts at [j]: "10.30", "10:30", "9.30-11". */
    private fun isClock(j: Int): Boolean {
        if (!tokens.isNumber(j)) return false
        val run = tokens.runAt(j)
        return run.numbers.size > 1 && clocks.ofRun(run, hint = true)?.start?.digital == true
    }

    /**
     * "dal lunedì al venerdì dalle 9 alle 13", "lun-ven 9-18": when a desk is open, not when the
     * reader is expected. The weekdays and the hours after them are stepped over.
     */
    private fun openingHours(i: Int): Int? {
        var j = i + 1
        if (tokens.isSymbol(j, ".")) j++
        if (!tokens.isSymbol(j, "-") && !tokens.isWord(j, "al", "a", "to", "through", "thru")) return null
        val other = tokens.word(j + 1) ?: return null
        if (other !in TextWords.weekdays && other !in TextWords.shortWeekdays) return null
        j += 2
        if (tokens.isSymbol(j, ".") && other in TextWords.shortWeekdays) j++
        repeat(HOURS_RANGES) {
            val k = if (tokens.isSymbol(j, ",:") || tokens.isWord(j, "e", "and")) j + 1 else j
            val read = when (tokens.at(k)?.kind) {
                TokenKind.WORD -> clocks.introduced(k, afterPiece = false)

                TokenKind.NUMBER ->
                    tokens.runAt(k).takeIf { it.numbers.size > 1 }?.let { clocks.ofRun(it, hint = true) }

                else -> null
            } ?: return j
            j = read.to
        }
        return j
    }

    private fun monthFirst(i: Int): Int? = days.monthAndDay(i)?.let { foundDate(i, it) }

    private fun relativeDay(i: Int): Int? {
        val word = tokens[i].text
        TextWords.relativeDays[word]?.let { (ahead, daypart) -> return relative(i, i + 1, ahead, daypart) }
        return when {
            word == "dopo" && tokens.isWord(i + 1, "domani") -> relative(i, i + 2, 2)

            word == "day" && tokens.isWord(i + 1, "after") && tokens.isWord(i + 2, "tomorrow") -> relative(i, i + 3, 2)

            word == "this" -> TextWords.vague[tokens.word(i + 1)]?.let { relative(i, i + 2, 0, it) }

            (word == "questa" && tokens.isWord(i + 1, "mattina", "sera")) ||
                (word == "questo" && tokens.isWord(i + 1, "pomeriggio")) ->
                relative(i, i + 2, 0, TextWords.vague[tokens.word(i + 1)])

            else -> null
        }
    }

    private fun relative(from: Int, to: Int, days: Long, daypart: Daypart? = null): Int =
        add(DateFound(from, to, Found(today.plusDays(days), tokens.span(from, to)), emptyList(), null, daypart))

    /** "tra 3 giorni", "fra una settimana", "in two weeks". */
    private fun daysFromNow(i: Int): Int? {
        val spans = when (tokens[i].text) {
            "tra", "fra" -> TextWords.italianSpans
            "in" -> TextWords.englishSpans
            else -> return null
        }
        val (count, after) = quantity(i + 1) ?: return null
        val unit = spans[tokens.word(after)] ?: return null
        val date = if (unit < 0) today.plusMonths(count.toLong()) else today.plusDays(count.toLong() * unit)
        return add(DateFound(i, after + 1, Found(date, tokens.span(i, after + 1)), emptyList(), null, null))
    }

    /** A count at [j], in figures or in a word, and the token after it: "3", "due", "un'". */
    private fun quantity(j: Int): Pair<Int, Int>? {
        val token = tokens.at(j) ?: return null
        val count = when (token.kind) {
            TokenKind.NUMBER -> token.number.takeIf { token.text.length <= COUNT_DIGITS && it > 0 && tokens.isAlone(j) }
            TokenKind.WORD -> TextWords.numbers[token.text]
            else -> null
        } ?: return null
        return count to if (token.kind == TokenKind.WORD && tokens.isSymbol(j + 1, "'")) j + 2 else j + 1
    }

    private fun introduced(i: Int): Int? = clocks.introduced(i, afterPiece = last?.to == i)?.let { foundTime(it, i) }

    private fun named(i: Int): Int? {
        if (clocks.named(i) == null) return null
        return clocks.at(i)?.let { foundTime(clocks.connect(it, Clocks.PLAIN), i) }
    }

    /** "durata 30 minuti", "per un'ora", "for 45 minutes": a length needs its word (rule 6). */
    private fun length(i: Int): Int? {
        if (tokens[i].text !in TextWords.lengthWords) return null
        var j = i + 1
        if (tokens.isSymbol(j, ":")) j++
        var fillers = 0
        while (tokens.word(j) in TextWords.lengthFillers && fillers++ < 2) j++
        val (minutes, to) = amount(j) ?: return null
        // "15 minuti prima", "10 minutes early": how long before, not how long
        val notice = tokens.word(to) in TextWords.early ||
            (tokens.isWord(to, "di", "in") && tokens.isWord(to + 1, "anticipo"))
        if (notice || minutes !in 1..DAY_MINUTES) return null
        // its word is taken with it: "durata" is no title
        return add(LengthFound(i, to, Found(Duration.ofMinutes(minutes.toLong()), tokens.span(j, to))))
    }

    /**
     * An amount of time at [j] in minutes, and the token after it: "30 minuti", "un'ora e mezza", "1h30",
     * "un quarto d'ora", "1,5 ore", "half an hour".
     */
    private fun amount(j: Int): Pair<Int, Int>? {
        quartersOfAnHour(j)?.let { return it }
        halfHours(j)?.let { return it }
        if (tokens.isWord(j, "mezzora")) return HALF_HOUR to j + 1
        if (tokens.isWord(j, "mezz") && tokens.isSymbol(j + 1, "'") && tokens.isWord(j + 2, "ora")) {
            return HALF_HOUR to j + 3
        }
        if (tokens.isWord(j, "half") && tokens.isWord(j + 1, "an") && tokens.isWord(j + 2, "hour")) {
            return HALF_HOUR to j + 3
        }
        val (count, after) = quantity(j) ?: return null
        val unit = TextWords.minutes[tokens.word(after)] ?: return null
        var total = count * unit
        var to = after + 1
        if (unit == HOUR) {
            minutesAfterHour(to)?.let { (more, end) -> return total + more to end }
            when {
                tokens.isWord(to, "e") && tokens.isWord(to + 1, "mezza", "mezzo") -> {
                    total += HALF_HOUR
                    to += 2
                }

                tokens.isWord(to, "and") && tokens.isWord(to + 1, "a") && tokens.isWord(to + 2, "half") -> {
                    total += HALF_HOUR
                    to += 3
                }
            }
        }
        return total to to
    }

    /** "un quarto d'ora", "tre quarti d'ora". */
    private fun quartersOfAnHour(j: Int): Pair<Int, Int>? {
        val quarters = quarters(j) ?: return null
        val hour = tokens.isWord(j + 2, "d") && tokens.isSymbol(j + 3, "'") && tokens.isWord(j + 4, "ora")
        return if (hour) quarters to j + 5 else null
    }

    private fun quarters(j: Int): Int? = when {
        tokens.isWord(j, "un") && tokens.isWord(j + 1, "quarto") -> QUARTER_HOUR
        tokens.isWord(j, "tre") && tokens.isWord(j + 1, "quarti") -> 3 * QUARTER_HOUR
        else -> null
    }

    /** "1,5 ore", "2.5 hours": hours and a half, in figures. */
    private fun halfHours(j: Int): Pair<Int, Int>? {
        if (!tokens.isNumber(j)) return null
        val run = tokens.runAt(j)
        if (run.numbers.size != 2 || run.seps !in ".," || run.numbers[1].text != "5") return null
        val hours = run.numbers[0].number.takeIf { it in 0..LAST_HOUR } ?: return null
        return if (TextWords.minutes[tokens.word(run.to)] == HOUR) hours * HOUR + HALF_HOUR to run.to + 1 else null
    }

    /**
     * The minutes said after an amount's hours at [j]: "un'ora e un quarto", "1 ora e 30", "1 hour and 20
     * minutes", "1h30", "1h 30min". With no unit of their own they are an hour's, five by five, or
     * written against it.
     */
    private fun minutesAfterHour(j: Int): Pair<Int, Int>? {
        val joined = tokens.isWord(j, "e", "and")
        val k = if (joined) j + 1 else j
        if (joined) quarters(k)?.let { return it to k + 2 }
        val (minutes, after) = quantity(k)?.takeIf { it.first < HOUR } ?: return null
        if (!joined && !tokens.isNumber(k)) return null
        if (TextWords.minutes[tokens.word(after)] == 1) return minutes to after + 1
        val against = !joined && !tokens[k].spaced && tokens[k].text.length == 2
        if (against) return minutes to if (tokens.isWord(after, "m") && !tokens[after].spaced) after + 1 else after
        val said = joined && minutes >= FIVE && minutes % FIVE == 0 && tokens.word(after) !in TextWords.units &&
            tokens.month(after) == null
        return if (said) minutes to after else null
    }

    /** "il 12", "del 12", "giorno 12", "l'8", "the 12th", "primo dicembre": a day with no month, or the first of one. */
    private fun dayAlone(i: Int): Int? {
        val word = tokens[i].text
        val j = when {
            word == "primo" -> return firstOf(i)
            word == "il" || word == "del" || word == "giorno" || word == "the" -> i + 1
            word in ELIDED && tokens.isSymbol(i + 1, "'") -> i + 2
            else -> return null
        }
        if (word == "the" && !days.isOrdinal(j)) return null
        // with its month after it, the number's own turn reads it
        if (days.dayAndMonth(j) != null) return null
        val at = days.dayAlone(j) ?: return null
        // "a mezzogiorno del 26 pranzo", "alle 20 del 26 cena": after an hour it is its day, whatever follows
        val ofAnHour = word == "del" && (last as? TimeFound)?.to == i
        return if (ofAnHour || endsDay(at.to)) foundDate(j, at) else null
    }

    /** "primo dicembre", "primo dicembre 2027". */
    private fun firstOf(i: Int): Int? = days.monthFrom(i + 1, 1)?.let { foundDate(i, it) }

    /** Whether what follows "il 12" lets the 12 be a day: the end of a sentence, an hour's words. */
    private fun endsDay(j: Int): Boolean {
        val after = tokens.at(j) ?: return true
        return when (after.kind) {
            TokenKind.BREAK, TokenKind.LABEL, TokenKind.ASIDE -> true
            TokenKind.SYMBOL -> after.isSymbol(".,;!?)-")
            TokenKind.NUMBER -> false
            TokenKind.WORD -> after.text in TextWords.afterDay || isDaypartAhead(j)
        }
    }

    /** "il 12 di mattina", "the 12th in the morning": the part of that day, and no hour of it. */
    private fun isDaypartAhead(j: Int): Boolean {
        if (tokens.isWord(j, "di", "del", "della", "nel", "in") && tokens.word(j + 1) in TextWords.vague) return true
        return tokens.isWord(j, "in") && tokens.isWord(j + 1, "the") && tokens.word(j + 2) in TextWords.vague
    }

    private fun vague(i: Int): Int? {
        if (tokens.isWord(i, "in") && tokens.isWord(i + 1, "giornata")) {
            return add(VagueFound(i, i + 2, tokens.span(i, i + 2), null))
        }
        val daypart = TextWords.vague[tokens[i].text] ?: return null
        // "buona serata", "every morning"
        if (tokens.word(i - 1) in TextWords.notVague) return i + 1
        // "Parents' evening": whose evening it is, a school's meeting and no part of a day
        if (tokens.isSymbol(i - 1, "'") && !tokens[i - 1].spaced && tokens.word(i - 2) != null) return i + 1
        return add(VagueFound(i, i + 1, tokens.span(i, i + 1), daypart))
    }

    // What is read

    /**
     * The date read from [from], with the weekday [said] before it or written after it ("12/12
     * (sabato)"). The weekday says which reading two figures are, when it is the day of one of
     * them; when it is the day of neither it is a mismatch to tell. A reading already past is not
     * offered beside one to come.
     */
    private fun foundDate(from: Int, at: DateAt, said: DayOfWeek? = null): Int {
        // "via XX Settembre 20", "piazza 4 Novembre": a street's name
        if (isStreet(from, at.to)) return at.to
        val after = if (said == null) weekdayAfter(at) else null
        val weekday = said ?: after?.first
        val to = after?.second ?: at.to
        var date = at.read.date
        var other = at.read.other
        val others = ArrayList<LocalDate>()
        var mismatch: DayOfWeek? = null
        when {
            weekday == null -> Unit

            date.dayOfWeek == weekday -> other = null

            other?.dayOfWeek == weekday -> {
                date = other
                other = null
            }

            else -> {
                mismatch = weekday
                others += days.nearest(date, weekday)
            }
        }
        if (other != null && (other >= today || date < today)) others.add(0, other)
        return add(DateFound(from, to, Found(date, tokens.span(from, to)), others, mismatch, null))
    }

    /**
     * The weekday written after a date, and the token after it. In brackets it is the date's,
     * whatever it says; after a comma or a space only when it is the date's day, or it is the start
     * of something else ("il 12/12, lunedì chiuso").
     */
    private fun weekdayAfter(at: DateAt): Pair<DayOfWeek, Int>? {
        var j = at.to
        val bracket = tokens.isSymbol(j, "(")
        if (bracket || tokens.isSymbol(j, ",")) j++
        val word = tokens.word(j) ?: return null
        val day = TextWords.weekdays[word] ?: (if (bracket) TextWords.shortWeekdays[word] else null) ?: return null
        j++
        if (bracket) {
            if (tokens.isSymbol(j, ".")) j++
            return if (tokens.isSymbol(j, ")")) day to j + 1 else null
        }
        val fits = at.read.date.dayOfWeek == day || at.read.other?.dayOfWeek == day
        return if (fits && !tokens.isNumber(j)) day to j else null
    }

    /**
     * Whether the date read from [from] until [to] is a street's name. A street is named after a
     * day and its month in words ("piazza 4 Novembre"), never after a weekday's date or one in
     * figures: "lezione del corso giovedì 10 dicembre", "corso 12/12" are dates. And "corso" is a
     * course too: with no capital on it or on the month, and no word that brings in a place before
     * it, "inizio corso 15 gennaio" is the day the course starts.
     */
    private fun isStreet(from: Int, to: Int): Boolean {
        // "via XX Settembre 20": the day of the street's name is a word
        if (tokens.word(from) in TextWords.months) {
            return tokens.word(from - 1) in TextWords.streets || tokens.word(from - 2) in TextWords.streets
        }
        val street = tokens.at(from - 1)?.takeIf { it.kind == TokenKind.WORD && it.text in TextWords.streets }
        if (street == null || !tokens.isAlone(from)) return false
        val course = street.text == "corso" && !street.capital && !tokens.isWord(from - 2, "in", "a", "presso", "da")
        return !course || (from + 1 until to).any { tokens.month(it) != null && tokens[it].capital }
    }

    /**
     * The time [read], from the token [at] where its words start. The part of the day said before it
     * is its own: right before it ("stasera alle 8" is 20:00, "sabato notte alle 2" 2:00), or earlier
     * in its sentence, with no other date or time between ("stasera cinema alle 9" is 21:00, "domani
     * mattina sveglia alle 6" 6:00).
     */
    private fun foundTime(read: TimeRead, at: Int): Int {
        val atNight = tokens.isWord(at - 1, "notte", "night") && tokens.word(at - 2) !in TextWords.notVague
        val before = last?.takeIf { piece -> (piece.to until at).none { tokens[it].endsWhatIsSaid(it) } }
        val adjacent = before != null &&
            (before.to == at || (before.to == at - 1 && tokens.isSymbol(before.to, ",")))
        val daypart = if (atNight) {
            Daypart.NIGHT
        } else {
            (before as? VagueFound)?.daypart ?: (before as? DateFound)?.daypart
        }
        val range = read.end
        fun found(times: Pair<LocalTime, LocalTime?>, evening: TimeFound?): TimeFound {
            val (start, end) = times
            return TimeFound(
                from = if (atNight) at - 1 else read.start.from,
                to = read.to,
                start = Found(start, tokens.span(read.start.from, read.start.to)),
                end = if (range != null && end != null) Found(end, tokens.span(range.from, range.to)) else null,
                evening = evening,
            )
        }
        // with the part of the day said right before it, the hour is settled: no other reading
        val settled = atNight || (adjacent && daypart != null)
        val evening = if (!settled) clocks.evening(read)?.let { found(it, null) } else null
        return add(found(clocks.resolve(read, daypart), evening))
    }

    /** Whether this token, at [k], ends a sentence or a line, or labels what comes after it. */
    private fun Token.endsWhatIsSaid(k: Int): Boolean =
        kind == TokenKind.BREAK || kind == TokenKind.LABEL || endsSentence(k)

    private fun add(piece: Piece): Int {
        when (piece) {
            is DateFound -> dates += piece
            is TimeFound -> times += piece
            is LengthFound -> lengths += piece
            is VagueFound -> vague += piece
            is CodeFound -> codes += piece
        }
        last = piece
        return piece.to
    }

    // The whole text

    /**
     * Rule 13. A label speaks for what follows it on its line, up to the next label; alone on its
     * line, for the next line. A date label ranks the dates there and a time label the times; a «not
     * a date» label silences what is there, to the end of its sentence at most (a message of one
     * line keeps the date that comes after the phone number), and one that is a word alone, with no
     * colon, only the figures right after it.
     */
    private fun labels() {
        for (k in 0 until tokens.size) {
            val role = tokens[k].takeIf { it.kind == TokenKind.LABEL }?.role ?: continue
            var from = k + 1
            if (role != LabelRole.NOT_A_DATE && tokens.at(from)?.kind == TokenKind.BREAK) from++
            var to = from
            if (tokens[k].bare) {
                // "Tel 02 1234567 il 12/12": a word alone speaks for its figures, and the line goes on
                while (tokens.isNumber(to) || tokens.isSymbol(to, FIGURES)) to++
            } else {
                while (to < tokens.size && tokens[to].kind != TokenKind.BREAK && tokens[to].kind != TokenKind.LABEL) {
                    if (role == LabelRole.NOT_A_DATE && endsSentence(to)) break
                    to++
                }
            }
            val scope = from until to
            when (role) {
                LabelRole.DATE -> dates.forEach { if (it.from in scope) it.labelled = true }

                LabelRole.TIME -> times.forEach { if (it.from in scope) it.labelled = true }

                LabelRole.NOT_A_DATE -> {
                    dates.removeAll { it.from in scope }
                    times.removeAll { it.from in scope }
                    lengths.removeAll { it.from in scope }
                    vague.removeAll { it.from in scope }
                }

                LabelRole.PLACE -> Unit
            }
        }
    }

    private fun endsSentence(k: Int): Boolean {
        val next = tokens.at(k + 1) ?: return false
        return tokens.isSymbol(k, ".!?;") && next.kind == TokenKind.WORD && next.spaced
    }

    /** Rule 4: a date, or a time, a few words after "entro", "disdire", "by", "before". */
    private fun deadlines() {
        dates.forEach { it.deadline = isDeadline(it.from) }
        times.forEach { it.deadline = isDeadline(it.from) }
    }

    private fun isDeadline(from: Int): Boolean {
        var words = 0
        var k = from - 1
        while (k >= 0 && words < DEADLINE_REACH) {
            val token = tokens[k]
            if (token.kind == TokenKind.BREAK || token.kind == TokenKind.LABEL || token.isSymbol(".!?;")) return false
            if (token.kind == TokenKind.WORD) {
                words++
                TextWords.deadline[token.text]?.let { if (words <= it) return true }
            }
            k--
        }
        return false
    }

    /**
     * A date and the time written beside it: after it ("12/12 alle 10:30", "📅 12/12 ⏰ 10:30") with
     * nothing but an hour's words between, or before it ("alle 10:30 del 12/12", "at 3pm on Monday").
     */
    private fun pairs() {
        for (date in dates) {
            val time = times.firstOrNull { it.from >= date.to } ?: continue
            if (time.date == null && joins(date.to, time.from, AFTER_DATE, AFTER_DATE_REACH, timeLabel = true)) {
                date.time = time
                time.date = date
            }
        }
        for (date in dates) {
            if (date.time != null) continue
            val time = times.lastOrNull { it.to <= date.from } ?: continue
            if (time.date == null && joins(time.to, date.from, BEFORE_DATE, BEFORE_DATE_REACH, timeLabel = false)) {
                date.time = time
                time.date = date
            }
        }
    }

    private fun joins(from: Int, to: Int, words: Set<String>, reach: Int, timeLabel: Boolean): Boolean {
        if (to - from > reach) return false
        return (from until to).all { k ->
            val token = tokens[k]
            when (token.kind) {
                // "9 dicembre, h. 17:30"
                TokenKind.SYMBOL -> token.isSymbol(",-():'@") || (token.isSymbol(".") && tokens.isWord(k - 1, "h"))

                TokenKind.WORD -> token.text in words || token.text in TextWords.vague

                TokenKind.LABEL -> timeLabel && token.role == LabelRole.TIME

                // a time label on the next line is still the date's: "Data: 12/12 ⏎ Ora: 10:30"
                TokenKind.BREAK -> timeLabel && tokens.at(k + 1)?.role == LabelRole.TIME

                else -> false
            }
        }
    }

    private companion object {
        const val PHONE_DIGITS = 7
        const val LAST_HOUR = 24

        /** How far ahead a date in figures after its own weekday is still that date ("sabato 12.12"). */
        const val NEAR_DAYS = 90L

        /** What a phone number, a code or an amount is written with, between its figures. */
        const val FIGURES = "+()-./:,"
        const val COUNT_DIGITS = 3
        const val HOUR = 60
        const val HALF_HOUR = 30
        const val QUARTER_HOUR = 15
        const val FIVE = 5
        const val DAY_MINUTES = 24 * 60
        const val HOURS_RANGES = 3
        const val DEADLINE_REACH = 6
        const val AFTER_DATE_REACH = 6
        const val BEFORE_DATE_REACH = 4

        /** "l'8", "dell'11", "dall'8", "all'11". */
        val ELIDED = setOf("l", "dell", "dall", "all")
        val AFTER_DATE = setOf(
            "alle", "all", "ore", "h", "a", "dalle", "tra", "fra", "le", "verso", "per",
            "at", "from", "between", "around", "about",
        )
        val BEFORE_DATE = setOf("del", "di", "il", "dell", "l", "giorno", "on", "of", "the", "this", "next")
    }
}
