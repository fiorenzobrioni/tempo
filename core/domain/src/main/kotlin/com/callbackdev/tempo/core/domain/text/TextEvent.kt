package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.EventDraft
import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.TextReading
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * The event a text proposes (PLANNING.md §4.8; ADR 0006): its date, its time, its end or its
 * length, each with where it was read, and what could not be read said as a note. Never a guessed
 * date: a text with none gives a draft that says so.
 *
 * Pure, every input given: no locale and no clock is asked, and the text is held nowhere.
 */
object TextEvent {
    /** How much of a text is read (rule 11): a message is shorter, and a page pasted whole is not one. */
    const val MAX_LENGTH = 4_000

    /**
     * Reads [text] on the day [today], in [zone]. [order] says how a date of figures alone is read
     * ("3/4"): the caller's, from the reader's language. [subject], an email's, is the title's to use.
     *
     * At most one draft, and none for a text with nothing in it.
     */
    @Suppress("UNUSED_PARAMETER")
    fun read(text: String, subject: String?, today: LocalDate, zone: ZoneId, order: NumericDateOrder): TextReading {
        if (text.isBlank()) return TextReading(emptyList())
        val found = TextDates.find(text.substring(0, readLength(text)), today, order)
        val ranked = found.dates.sortedWith(likeliest(today))
        val date = ranked.firstOrNull()
        // A time after its label, then the one written beside the date, then the first that is no other date's.
        val time = found.times.firstOrNull { it.labelled }
            ?: date?.time
            ?: found.times.firstOrNull { it.date == null && !it.deadline }

        val notes = buildSet {
            if (text.length > MAX_LENGTH) add(DraftNote.Cut)
            when {
                date == null && time == null -> add(DraftNote.NoDate)
                date == null -> add(DraftNote.TimeWithoutDate)
                time == null -> add(DraftNote.NoTime)
            }
            if (time == null) vagueTime(found, date)?.let(::add)
            if (date != null) {
                if (date.date.value < today) add(DraftNote.Past)
                date.said?.let { add(DraftNote.WeekdayMismatch(it)) }
                val times = listOfNotNull(time?.start?.value, time?.end?.value)
                if (times.any { isSkipped(date.date.value, it, zone) }) add(DraftNote.SkippedByClocks)
            }
        }
        val draft = EventDraft(
            date = date?.date,
            start = time?.start,
            end = time?.end,
            length = found.lengths.firstOrNull()?.length,
            dateAlternatives = if (date == null) emptyList() else alternatives(date, ranked),
            notes = notes,
        )
        return TextReading(listOf(draft))
    }

    /** [MAX_LENGTH], or one less where that would cut a character of two halves. */
    private fun readLength(text: String): Int = when {
        text.length <= MAX_LENGTH -> text.length
        Character.isHighSurrogate(text[MAX_LENGTH - 1]) -> MAX_LENGTH - 1
        else -> MAX_LENGTH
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

    /** The chosen date's own other readings, then up to three of the other dates of the text. */
    private fun alternatives(chosen: DateFound, ranked: List<DateFound>): List<Found<LocalDate>> {
        val seen = hashSetOf(chosen.date.value)
        val alternatives = ArrayList<Found<LocalDate>>()
        chosen.alternatives.forEach { if (seen.add(it)) alternatives += Found(it, chosen.date.span) }
        var others = 0
        for (other in ranked) {
            if (others == OTHER_DATES) break
            if (seen.add(other.date.value)) {
                alternatives += other.date
                others++
            }
        }
        return alternatives
    }

    /**
     * Rule 7: the part of the day said where an hour would be. The date's own word ("stasera"), or
     * the one right after the date ("domani pomeriggio"), or the first of the text.
     */
    private fun vagueTime(found: TextFound, date: DateFound?): DraftNote.VagueTime? {
        val span = date?.takeIf { it.daypart != null }?.date?.span
            ?: found.vague.firstOrNull { date != null && it.from == date.to }?.span
            ?: found.vague.firstOrNull()?.span
        return span?.let(DraftNote::VagueTime)
    }

    /** Rule 9: no clock in [zone] shows [time] on [date], the night daylight saving starts. */
    private fun isSkipped(date: LocalDate, time: LocalTime, zone: ZoneId): Boolean =
        zone.rules.getValidOffsets(LocalDateTime.of(date, time)).isEmpty()

    private const val OTHER_DATES = 3
}
