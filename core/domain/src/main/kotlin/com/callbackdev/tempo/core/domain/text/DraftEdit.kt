package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.EventDraft
import com.callbackdev.tempo.core.model.FilledEvent
import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.TextSpan
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * A value of a draft on its way to the calendar app: read in the text at [span], or the reader's
 * own, which stands nowhere in it (no span, and nothing to underline).
 */
data class Chosen<T>(val value: T, val span: TextSpan? = null)

/** What a draft is made of, each a part the reader can change or refuse by itself. */
enum class DraftPart {
    TITLE,
    DATE,
    START,
    END,
    LENGTH,
    PLACE,
}

/** A part of a draft that was read in the text and is still what the draft says: underlined at [span]. */
data class DraftMark(val part: DraftPart, val span: TextSpan)

/**
 * The two moments of a draft, as [DraftDay] weighs them and a [FilledEvent] carries them.
 *
 * @property begin for a whole day, midnight UTC of the date, as the provider stores one.
 * @property end null where the draft says neither an end nor a length: an hour for the door
 *   ([DraftDay.UNSAID_LENGTH]), and for the day's sentence. For a whole day, midnight UTC of the
 *   day after.
 */
data class DraftTimes(val begin: Instant, val end: Instant?, val allDay: Boolean)

/**
 * A time no clock shows on its night, the one daylight saving starts on: as [written], and as the
 * clocks have it instead, [shown], which is the moment the event is handed over at.
 */
data class SkippedTime(val written: LocalTime, val shown: LocalTime)

/**
 * A draft as the reader has it before handing it over (PLANNING.md §11 step 11.4; ADR 0006,
 * decision 3): what the text proposed ([EventDraft]) and every correction since. Immutable: a
 * correction gives another. Nothing here is guessed either: a part the reader refuses is gone, or
 * gives way to the next one the text offered, and a date is only ever one that was read or one the
 * reader chose.
 *
 * @property wholeDay the reader's own word that the event takes the whole day, whatever [start]
 *   says; a draft with no start is a whole day without it ([allDay]). The start is kept, so
 *   taking the word back brings the time back.
 * @property length only ever read: a reader corrects the end, and the end then speaks for both.
 * @property alternatives the other dates the text could mean, the likeliest first; never the
 *   date itself.
 * @property vague where the text says a part of the day in place of an hour ("pomeriggio").
 * @property cut the text was longer than what was read.
 * @property mismatch the weekday the text wrote beside the date it gave, where it is not that
 *   date's: said while the draft's date is still that one.
 */
data class DraftEdit(
    val title: Chosen<String>? = null,
    val date: Chosen<LocalDate>? = null,
    val start: Chosen<LocalTime>? = null,
    val end: Chosen<LocalTime>? = null,
    val length: Chosen<Duration>? = null,
    val wholeDay: Boolean = false,
    val place: Chosen<String>? = null,
    val alternatives: List<Found<LocalDate>> = emptyList(),
    val vague: TextSpan? = null,
    val cut: Boolean = false,
    val mismatch: Mismatch? = null,
) {
    /** The weekday the text wrote beside [date], which is not that date's. */
    data class Mismatch(val date: LocalDate, val said: DayOfWeek)

    val allDay: Boolean get() = wholeDay || start == null

    /** The end as a clock shows it: the one said, or the start and the length; null with neither. */
    val endTime: LocalTime?
        get() {
            val from = start?.value ?: return null
            return end?.value ?: length?.let { from.plus(it.value) }
        }

    /** The reader wrote [text] as the title; nothing left of it is no title. */
    fun withTitle(text: String): DraftEdit = when {
        text.isBlank() -> copy(title = null)
        text == title?.value -> this
        else -> copy(title = Chosen(text))
    }

    /** As [withTitle], for the place. */
    fun withPlace(text: String): DraftEdit = when {
        text.isBlank() -> copy(place = null)
        text == place?.value -> this
        else -> copy(place = Chosen(text))
    }

    /**
     * The reader chose [picked]. One of the [alternatives] is taken as the text's own ([choose]);
     * any other is the reader's, and the date it replaces stays offered where it was read.
     */
    fun withDate(picked: LocalDate): DraftEdit {
        if (picked == date?.value) return this
        val offered = alternatives.indexOfFirst { it.value == picked }
        if (offered >= 0) return choose(offered)
        return copy(date = Chosen(picked), alternatives = (listOfNotNull(date.read()) + alternatives).take(OFFERED))
    }

    /** The alternative at [index] becomes the date; the date it replaces takes its place, if it was read. */
    fun choose(index: Int): DraftEdit {
        val chosen = alternatives.getOrNull(index) ?: return this
        val others = alternatives.toMutableList()
        val replaced = date.read()
        if (replaced != null) others[index] = replaced else others.removeAt(index)
        return copy(date = Chosen(chosen.value, chosen.span), alternatives = others)
    }

    /**
     * The reader set the start: the event is no whole day any more, and an end said as a clock's
     * time moves with it, so the event lasts what it lasted (what every calendar app does, and
     * what a reader correcting "3" into "15" expects of "4").
     */
    fun withStart(time: LocalTime): DraftEdit {
        val from = start?.value
        val until = end?.value
        val moved = if (from != null && until != null && time != from) {
            Chosen(time.plus(Duration.between(from, until).let { if (it.isNegative) it.plusDays(1) else it }))
        } else {
            end
        }
        return copy(start = if (time == from) start else Chosen(time), end = moved, wholeDay = false)
    }

    /**
     * The start set to [time] as a value, and nothing else moved: a correction applied again to
     * another reading of the text ([DraftCorrection.Start]), where an end written after it is the
     * reader's word and is not to be carried along. The sheet's own gesture is [withStart].
     */
    internal fun startingAt(time: LocalTime): DraftEdit =
        copy(start = if (time == start?.value) start else Chosen(time), wholeDay = false)

    /** The end [withStart] carried along with a start, set again as it was: the length untouched. */
    internal fun endMovedTo(time: LocalTime): DraftEdit = if (start == null) this else copy(end = Chosen(time))

    /** The reader set the end, which then speaks for the length too. Nothing to end without a start. */
    fun withEnd(time: LocalTime): DraftEdit {
        if (start == null) return this
        return copy(end = if (time == end?.value) end else Chosen(time), length = null)
    }

    /** The reader's word on the whole day. Taken back, the time read is there again, if there is one. */
    fun withWholeDay(on: Boolean): DraftEdit = copy(wholeDay = on)

    /**
     * «Not this»: [part] is not what the reader means. A date gives way to the next one the text
     * offered, or to none; a start takes its end and its length with it, and leaves a whole day.
     */
    fun without(part: DraftPart): DraftEdit = when (part) {
        DraftPart.TITLE -> copy(title = null)

        DraftPart.DATE -> {
            val next = alternatives.firstOrNull()
            copy(date = next?.let { Chosen(it.value, it.span) }, alternatives = alternatives.drop(1))
        }

        DraftPart.START -> copy(start = null, end = null, length = null, wholeDay = false)

        DraftPart.END -> copy(end = null)

        DraftPart.LENGTH -> copy(length = null)

        DraftPart.PLACE -> copy(place = null)
    }

    /**
     * What to underline in the text: the parts read in it that the draft still says, in the text's
     * order. Where two stand on the same words (a place that is also the title's name) the words
     * are underlined once, for the first of [DraftPart]'s order after the date and the times.
     */
    fun marks(): List<DraftMark> {
        val timed = !allDay
        val read = listOfNotNull(
            date?.span?.let { DraftMark(DraftPart.DATE, it) },
            start?.span?.takeIf { timed }?.let { DraftMark(DraftPart.START, it) },
            end?.span?.takeIf { timed }?.let { DraftMark(DraftPart.END, it) },
            length?.span?.takeIf { timed && end == null }?.let { DraftMark(DraftPart.LENGTH, it) },
            place?.span?.let { DraftMark(DraftPart.PLACE, it) },
            title?.span?.let { DraftMark(DraftPart.TITLE, it) },
        )
        val kept = ArrayList<DraftMark>()
        for (mark in read) {
            val span = mark.span
            val free = kept.none { it.span.start < span.end && span.start < it.span.end }
            if (span.start < span.end && free) kept += mark
        }
        return kept.sortedBy { it.span.start }
    }

    /**
     * The draft's two moments in [zone]; null without a date. An end before its start is the next
     * day's ("dalle 22 alle 2"); a length adds to the start; a start the clocks skip that night is
     * the time they show in its place, an hour later ([notes] says so).
     */
    fun times(zone: ZoneId): DraftTimes? {
        val day = date?.value ?: return null
        val from = start?.value
        if (wholeDay || from == null) {
            return DraftTimes(
                begin = day.atStartOfDay(ZoneOffset.UTC).toInstant(),
                end = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                allDay = true,
            )
        }
        val begin = LocalDateTime.of(day, from).atZone(zone).toInstant()
        val until = end?.value
        val ends = when {
            until != null && until != from ->
                LocalDateTime.of(if (until < from) day.plusDays(1) else day, until).atZone(zone).toInstant()

            until != null -> null

            else -> length?.value?.takeIf { !it.isNegative && !it.isZero }?.let(begin::plus)
        }
        return DraftTimes(begin, ends?.takeIf { it > begin }, allDay = false)
    }

    /**
     * What the reader is told or asked about the draft as it stands, in the order it is said:
     * computed from the corrections, so a date changed to one to come is no longer past, and a
     * time added to a whole day is no longer missing.
     */
    fun notes(today: LocalDate, zone: ZoneId): List<DraftNote> {
        val day = date?.value
        if (day == null) {
            val asked = if (start == null) DraftNote.NoDate else DraftNote.TimeWithoutDate
            return listOfNotNull(asked, DraftNote.Cut.takeIf { cut })
        }
        return buildList {
            if (day < today) add(DraftNote.Past)
            if (mismatch != null && mismatch.date == day && mismatch.said != day.dayOfWeek) {
                add(DraftNote.WeekdayMismatch(mismatch.said))
            }
            when {
                start != null -> if (!wholeDay && skipped(day, zone) != null) add(DraftNote.SkippedByClocks)
                vague != null -> add(DraftNote.VagueTime(vague))
                else -> add(DraftNote.NoTime)
            }
            if (cut) add(DraftNote.Cut)
        }
    }

    /**
     * The time of the draft that no clock in [zone] shows on its date, the night daylight saving
     * starts: its start, or else its end. Null when both are times like any other.
     */
    fun skipped(zone: ZoneId): SkippedTime? = date?.value?.let { skipped(it, zone) }

    private fun skipped(day: LocalDate, zone: ZoneId): SkippedTime? {
        val from = start?.value ?: return null
        if (wholeDay) return null
        skippedOn(day, from, zone)?.let { return it }
        val until = endTime ?: return null
        return skippedOn(if (until < from) day.plusDays(1) else day, until, zone)
    }

    private fun skippedOn(day: LocalDate, time: LocalTime, zone: ZoneId): SkippedTime? {
        val local = LocalDateTime.of(day, time)
        if (zone.rules.getValidOffsets(local).isNotEmpty()) return null
        return SkippedTime(written = time, shown = local.atZone(zone).toLocalTime())
    }

    /**
     * The event to hand to the calendar app's new-event page; null without a date. An end left
     * unsaid is [DraftDay.UNSAID_LENGTH] after the start: what the day's sentence weighed.
     *
     * @param description the event's notes: the text, when the reader attaches it.
     */
    fun filled(description: String?, zone: ZoneId): FilledEvent? {
        val times = times(zone) ?: return null
        return FilledEvent(
            title = title?.value?.trim()?.takeIf { it.isNotEmpty() },
            place = place?.value?.trim()?.takeIf { it.isNotEmpty() },
            description = description?.takeIf { it.isNotBlank() },
            begin = times.begin,
            end = times.end ?: times.begin.plus(DraftDay.UNSAID_LENGTH),
            allDay = times.allDay,
        )
    }

    /** This date as an alternative, when it was read in the text: the reader's own is not offered back. */
    private fun Chosen<LocalDate>?.read(): Found<LocalDate>? = this?.span?.let { Found(value, it) }

    companion object {
        /** How many other dates are offered beside the draft's: the text's, and the one a correction replaced. */
        const val OFFERED = 4

        /** [draft] as the text proposed it, before any correction. */
        fun of(draft: EventDraft): DraftEdit {
            val said = draft.notes.firstNotNullOfOrNull { it as? DraftNote.WeekdayMismatch }?.said
            val date = draft.date
            return DraftEdit(
                title = draft.title?.let { Chosen(it.value, it.span) },
                date = date?.let { Chosen(it.value, it.span) },
                start = draft.start?.let { Chosen(it.value, it.span) },
                end = draft.end?.let { Chosen(it.value, it.span) },
                length = draft.length?.let { Chosen(it.value, it.span) },
                place = draft.place?.let { Chosen(it.value, it.span) },
                alternatives = draft.dateAlternatives.filter { it.value != date?.value }.take(OFFERED),
                vague = draft.notes.firstNotNullOfOrNull { it as? DraftNote.VagueTime }?.span,
                cut = DraftNote.Cut in draft.notes,
                mismatch = if (said != null && date != null) Mismatch(date.value, said) else null,
            )
        }
    }
}
