package com.callbackdev.tempo.core.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/**
 * Where a part of a text stands: character offsets into the text as it was received, [end]
 * exclusive. The page that shows the text underlines what was read by these.
 */
data class TextSpan(val start: Int, val end: Int) {
    init {
        require(start in 0..end)
    }

    /** The part of [text] this span covers. */
    fun of(text: String): String = text.substring(start, end)
}

/** A value read in a text, and where. */
data class Found<T>(val value: T, val span: TextSpan)

/**
 * How a date of figures alone is read, "3/4": the day first, or the month. It is the reader's
 * language that says which, so it is given to the reading and never guessed from the text.
 */
enum class NumericDateOrder {
    DAY_MONTH,
    MONTH_DAY,
}

/**
 * The event a text proposes, as far as it could be read (PLANNING.md §4.8). Nothing in it is a
 * guess: what the text does not say is null, and [notes] says what the reader must be asked or
 * told. A [date] and no [start] is a whole day.
 *
 * [title] is read or made, and null only where the text has no words to make one from (a date and
 * nothing else). [place] is the text's own words, and null when it names none: never a sender's
 * name, never a city alone.
 *
 * [end] before [start] is a time past midnight ("dalle 22 alle 2"). [dateAlternatives] are the
 * other dates the text could mean, the likeliest first: another reading of the same figures (their
 * span is the date's own), or another date written in the text.
 */
data class EventDraft(
    val date: Found<LocalDate>? = null,
    val start: Found<LocalTime>? = null,
    val end: Found<LocalTime>? = null,
    val length: Found<Duration>? = null,
    val dateAlternatives: List<Found<LocalDate>> = emptyList(),
    val notes: Set<DraftNote> = emptySet(),
    val title: DraftTitle? = null,
    val place: Found<String>? = null,
) {
    val allDay: Boolean get() = date != null && start == null
}

/**
 * The title a draft proposes. [span] is where its words stand in the text when they are one run of
 * it ("VISITA CARDIOLOGICA" for "Visita cardiologica"; the name after the dot of "Appuntamento ·
 * Centro Medico Aurora"); null for a title put together from parts of a sentence, or taken from
 * outside the text (an email's subject).
 */
data class DraftTitle(val value: String, val span: TextSpan?)

/** What a draft cannot say by itself: the page says it in a line, or asks. */
sealed interface DraftNote {
    /** Neither a date nor a time was found. */
    data object NoDate : DraftNote

    /** A date and no time: the draft is a whole day. */
    data object NoTime : DraftNote

    /** A time and no date: today or tomorrow is the reader's to say. */
    data object TimeWithoutDate : DraftNote

    /**
     * A word for a part of the day ("pomeriggio", "evening") stands where an hour would: shown,
     * never turned into one.
     */
    data class VagueTime(val span: TextSpan) : DraftNote

    /** The weekday written beside the date is not the date's. */
    data class WeekdayMismatch(val said: DayOfWeek) : DraftNote

    /** The date is before today. */
    data object Past : DraftNote

    /** The clocks skip this time on this date: the night daylight saving starts. */
    data object SkippedByClocks : DraftNote

    /** The text was longer than what is read, and its end was not. */
    data object Cut : DraftNote
}

/** The events a text proposes, in the text's order; none for a text with nothing in it. */
data class TextReading(val drafts: List<EventDraft>)
