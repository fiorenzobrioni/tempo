package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.DraftTitle
import com.callbackdev.tempo.core.model.EventDraft
import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.TextReading
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * The events a text proposes (PLANNING.md §4.8; ADR 0006): for each its date, its time, its end or
 * its length, its title and its place, each with where it was read, and what could not be read
 * said as a note. Never a guessed date: a text with none gives a draft that says so.
 *
 * Pure, every input given: no locale and no clock is asked, and the text is held nowhere.
 */
object TextEvent {
    /** How much of a text is read (rule 11): a message is shorter, and a page pasted whole is not one. */
    const val MAX_LENGTH = 4_000

    /** How many appointments one text may propose (rule 16): a list longer than this is a timetable. */
    const val MAX_DRAFTS = 5

    /**
     * Reads [text] on the day [today], in [zone]. [order] says how a date of figures alone is read
     * ("3/4"): the caller's, from the reader's language. [subject] is an email's: the title when the
     * text names no appointment.
     *
     * No draft for a text with nothing in it; otherwise one, or one for each appointment the text
     * names with a date and a time of its own, in the text's order, up to [MAX_DRAFTS].
     */
    fun read(text: String, subject: String?, today: LocalDate, zone: ZoneId, order: NumericDateOrder): TextReading {
        if (text.isBlank()) return TextReading(emptyList())
        val read = text.substring(0, readLength(text))
        val tokens = Tokens.of(read)
        val found = TextDates.find(tokens, today, order)
        val rest = TextRest(read, tokens, found)
        val places = Places(rest).find()
        val titles = Titles(rest, places)
        val reading = Reading(found, rest, places, titles.evenings, today, zone, cut = text.length > MAX_LENGTH)

        val appointments = appointments(found, titles.named, rest)
        if (appointments.drafted.size > 1) return TextReading(reading.each(appointments, tokens.size))
        return TextReading(listOf(reading.one(titles, subject)))
    }

    /**
     * [read]'s `order` for a reader whose language writes a day and a month in figures with
     * [pattern] ("d/M", "M/d", "dd.MM."): the month first where its field comes first, the day
     * first otherwise, and for a pattern that says neither. Words written into a pattern between
     * quotes are not its fields.
     */
    fun order(pattern: String): NumericDateOrder {
        var quoted = false
        for (char in pattern) {
            when {
                char == '\'' -> quoted = !quoted
                quoted -> Unit
                char == 'd' -> return NumericDateOrder.DAY_MONTH
                char == 'M' || char == 'L' -> return NumericDateOrder.MONTH_DAY
            }
        }
        return NumericDateOrder.DAY_MONTH
    }

    /**
     * How many characters of [text] are read (rule 11): all of it up to [MAX_LENGTH]. Of a longer
     * one, [MAX_LENGTH] where a space stands there; where they fall inside a word or a run of
     * figures, up to the last space before them, so nothing is read by its half ("12/12/20" of
     * "12/12/2026"). A text with no space at all is cut at [MAX_LENGTH], never between the two
     * halves of a character.
     */
    fun readLength(text: String): Int {
        if (text.length <= MAX_LENGTH) return text.length
        var end = MAX_LENGTH
        while (end > 0 && !isBlank(text[end]) && !isBlank(text[end - 1])) end--
        return when {
            end > 0 -> end
            Character.isHighSurrogate(text[MAX_LENGTH - 1]) -> MAX_LENGTH - 1
            else -> MAX_LENGTH
        }
    }

    private fun isBlank(char: Char): Boolean = Character.isWhitespace(char) || Character.isSpaceChar(char)

    /** An appointment the text names by itself: a date with its time, and the word that says what it is. */
    private class Appointment(val date: DateFound, val title: TitleFound) {
        val from: Int get() = minOf(date.from, title.from)
    }

    /**
     * The appointments a text names: the ones it [drafted], and [all] the dates that are one's, the
     * ones said twice and the ones past [MAX_DRAFTS] too. None of them is another's other date.
     */
    private class Appointments(val drafted: List<Appointment>, val all: Set<DateFound>)

    /**
     * Rule 16. The dates that have a time written beside them and a title of their own in their
     * sentence: the nearest one between the date before and them ("prima visita il 15/1 alle 9,
     * controllo il 22/1 alle 9"); or, in a text that says the date first, the first one between them
     * and the next date ("il 15/1 alle 9 la prima visita, il 22/1 alle 9 il controllo"). Which way a
     * text goes is its first date's to say: a title between two dates is one's, never either's. A
     * deadline's date is no appointment, and one said twice is one.
     */
    private fun appointments(found: TextFound, titles: List<TitleFound>, rest: TextRest): Appointments {
        val dates = found.dates.filter { !it.deadline && it.time != null }
        val first = dates.firstOrNull() ?: return Appointments(emptyList(), emptySet())
        val titleFirst = titles.any { it.to <= first.from && rest.sameSentence(it.to, first.from) }
        val seen = HashSet<Pair<LocalDate, LocalTime?>>()
        val appointments = ArrayList<Appointment>()
        val all = HashSet<DateFound>()
        dates.forEachIndexed { n, date ->
            val title = if (titleFirst) {
                val after = dates.getOrNull(n - 1)?.to ?: 0
                titles.lastOrNull { it.from >= after && it.to <= date.from && rest.sameSentence(it.to, date.from) }
            } else {
                val before = dates.getOrNull(n + 1)?.from ?: rest.tokens.size
                titles.firstOrNull { it.from >= date.to && it.to <= before && rest.sameSentence(date.to, it.from) }
            }
            if (title != null) {
                all += date
                if (seen.add(date.date.value to date.time?.start?.value)) appointments += Appointment(date, title)
            }
        }
        return Appointments(appointments.take(MAX_DRAFTS), all)
    }

    /** What one reading of a text builds its drafts from. */
    private class Reading(
        private val found: TextFound,
        private val rest: TextRest,
        private val places: List<PlaceFound>,
        private val evenings: List<Int>,
        private val today: LocalDate,
        private val zone: ZoneId,
        private val cut: Boolean,
    ) {
        /**
         * The text's one event: the likeliest of its dates (rule 4), the time that goes with it, and
         * the title in the order rule 14 says: an appointment named, a weak word with who sent it,
         * the email's subject, the sentence that says when.
         */
        fun one(titles: Titles, subject: String?): EventDraft {
            val ranked = found.dates.sortedWith(likeliest(today))
            val date = ranked.firstOrNull()
            // The time written beside a date said in a sentence is that date's: a time after a label elsewhere
            // ("Orario: 9-13", when a desk is open) does not take its place. Otherwise a time after its label,
            // then the one beside the date, then the first that is no other date's.
            val own = date?.time?.takeIf { !date.labelled }
            val time = own
                ?: found.times.firstOrNull { it.labelled }
                ?: date?.time
                ?: found.times.firstOrNull { it.date == null && !it.deadline }
            val notes = buildSet {
                when {
                    date == null && time == null -> add(DraftNote.NoDate)
                    date == null -> add(DraftNote.TimeWithoutDate)
                    time == null -> add(DraftNote.NoTime)
                }
                if (time == null) vagueTime(date)?.let(::add)
            }
            val named = titles.near(date)
            val title = named?.title
                ?: titles.sender()
                ?: Titles.ofSubject(subject)
                ?: titles.sentence(date ?: time)
            return draft(
                date = date,
                time = time?.of(named),
                length = found.lengths.firstOrNull(),
                others = ranked,
                title = title,
                place = places.firstOrNull { it.form == PlaceForm.LABELLED } ?: places.firstOrNull(),
                notes = notes,
            )
        }

        /**
         * One draft for each of [appointments]. Each has what is written from its own words to the
         * next one's: its length, its place, and the dates with no title of their own, which stay its
         * alternatives (the first draft has what comes before it too). No draft's date is another's
         * alternative, by its day, and no date of an appointment the text names is: one said again, one
         * past the fifth. A text that names one place names it for all of them.
         */
        fun each(named: Appointments, size: Int): List<EventDraft> {
            val appointments = named.drafted
            val theirs = appointments.mapTo(HashSet()) { it.date.date.value }
            return appointments.mapIndexed { n, appointment ->
                val from = if (n == 0) 0 else appointment.from
                val to = appointments.getOrNull(n + 1)?.from ?: size
                val others = found.dates
                    .filter { it !in named.all && it.date.value !in theirs && it.from in from until to }
                    .sortedBy { it.deadline }
                draft(
                    date = appointment.date,
                    time = appointment.date.time?.of(appointment.title),
                    length = found.lengths.firstOrNull { it.from in from until to },
                    others = others,
                    taken = theirs,
                    title = appointment.title.title,
                    place = places.firstOrNull { it.from in from until to } ?: places.singleOrNull(),
                    notes = emptySet(),
                )
            }
        }

        /**
         * Rule 5: the time of an appointment that [title] names. An evening's ("cena", "dinner") has
         * its hour from 7 to 11 in the evening, where the text does not say which half of the day, and
         * says both in one sentence: the dinner of another sentence moves no hour ("Grazie per la cena!
         * Ci vediamo lunedì alle 8 in ufficio"). An evening's word that names a moment there moves it
         * too, whatever the title ("Dopo cena ci vediamo alle 9").
         */
        private fun TimeFound.of(title: TitleFound?): TimeFound {
            val moved = evening ?: return this
            val named = title?.evening == true && rest.sameSentence(title.from, from)
            return if (named || evenings.any { rest.sameSentence(it, from) }) moved else this
        }

        private fun draft(
            date: DateFound?,
            time: TimeFound?,
            length: LengthFound?,
            others: List<DateFound>,
            title: DraftTitle?,
            place: PlaceFound?,
            notes: Set<DraftNote>,
            taken: Set<LocalDate> = emptySet(),
        ): EventDraft = EventDraft(
            date = date?.date,
            start = time?.start,
            end = time?.end,
            length = length?.length,
            dateAlternatives = if (date == null) emptyList() else alternatives(date, others, taken),
            notes = buildSet {
                if (cut) add(DraftNote.Cut)
                addAll(notes)
                if (date != null) {
                    if (date.date.value < today) add(DraftNote.Past)
                    date.said?.let { add(DraftNote.WeekdayMismatch(it)) }
                    val times = listOfNotNull(time?.start?.value, time?.end?.value)
                    if (times.any { isSkipped(date.date.value, it) }) add(DraftNote.SkippedByClocks)
                }
            },
            title = title,
            place = place?.place,
        )

        /**
         * The chosen date's own other readings, then up to three of [others], the text's other dates;
         * none of them a day that is [taken], another draft's.
         */
        private fun alternatives(
            chosen: DateFound,
            others: List<DateFound>,
            taken: Set<LocalDate>,
        ): List<Found<LocalDate>> {
            val seen = HashSet(taken)
            seen += chosen.date.value
            val alternatives = ArrayList<Found<LocalDate>>()
            chosen.alternatives.forEach { if (seen.add(it)) alternatives += Found(it, chosen.date.span) }
            var count = 0
            for (other in others) {
                if (count == OTHER_DATES) break
                if (seen.add(other.date.value)) {
                    alternatives += other.date
                    count++
                }
            }
            return alternatives
        }

        /**
         * Rule 7: the part of the day said where an hour would be. The date's own word ("stasera"), or
         * the one right after the date ("domani pomeriggio"), or the first of the text.
         */
        private fun vagueTime(date: DateFound?): DraftNote.VagueTime? {
            val span = date?.takeIf { it.daypart != null }?.date?.span
                ?: found.vague.firstOrNull { date != null && it.from == date.to }?.span
                ?: found.vague.firstOrNull()?.span
            return span?.let(DraftNote::VagueTime)
        }

        /** Rule 9: no clock in [zone] shows [time] on [date], the night daylight saving starts. */
        private fun isSkipped(date: LocalDate, time: LocalTime): Boolean =
            zone.rules.getValidOffsets(LocalDateTime.of(date, time)).isEmpty()
    }

    /**
     * Rule 4, the likeliest date first: a deadline's gives way to any other; then one after a date
     * label; then one with its time; then the earliest from today on, the past ones last and the
     * nearest of them first. Dates that tie stay in the text's order.
     */
    private fun likeliest(today: LocalDate): Comparator<DateFound> = compareBy<DateFound> { it.deadline }
        .thenByDescending { it.labelled }
        .thenByDescending { it.time != null }
        .thenBy { it.date.value < today }
        .thenBy { if (it.date.value < today) -it.date.value.toEpochDay() else it.date.value.toEpochDay() }

    private const val OTHER_DATES = 3
}
