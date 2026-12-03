package com.callbackdev.tempo.feature.fromtext

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import com.callbackdev.tempo.core.designsystem.format.AgendaText
import com.callbackdev.tempo.core.designsystem.format.DateTimeText
import com.callbackdev.tempo.core.designsystem.format.rememberAgendaText
import com.callbackdev.tempo.core.domain.agenda.allDayDates
import com.callbackdev.tempo.core.domain.text.DraftDay
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.model.DateStyle
import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.EventInstance
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import com.callbackdev.tempo.core.designsystem.R as DesignR

/**
 * The sheet's words (PLANNING.md §11 step 11.4): the day's sentence from its structure
 * ([DraftDay]), a note from its kind ([DraftNote]), a date and a time as a chip says them. Every
 * word a resource in both languages, with plurals where a count is said; dates and times in the
 * locale's own patterns ([DateTimeText]). Plain functions over [Resources], so a test reads them
 * as the sheet does.
 */
internal class FromTextWords(
    private val resources: Resources,
    private val locale: Locale,
    private val agenda: AgendaText,
) {
    /**
     * What the day already holds, in one sentence; and after it, the day's all-day events by the
     * first one's title, since "Holidays" across the date is worth saying whatever the hour.
     *
     * @param date the draft's date: an event that began before it is not said by its start.
     */
    fun day(day: DraftDay, date: LocalDate): String {
        val sentence = when (day) {
            is DraftDay.Free -> resources.getString(R.string.from_text_day_free)

            is DraftDay.Fits -> fits(day)

            is DraftDay.Overlaps -> if (day.others > 0) {
                resources.getQuantityString(
                    R.plurals.from_text_day_overlaps_more,
                    day.others,
                    agenda.title(day.first),
                    agenda.range(day.first),
                    day.others,
                )
            } else {
                resources.getString(R.string.from_text_day_overlaps, agenda.title(day.first), agenda.range(day.first))
            }

            is DraftDay.Holds -> if (agenda.dateOf(day.first.begin) == date) {
                val first = agenda.time(day.first.begin)
                resources.getQuantityString(R.plurals.from_text_day_holds, day.count, day.count, first)
            } else {
                resources.getQuantityString(R.plurals.from_text_day_holds_count, day.count, day.count)
            }
        }
        val first = day.allDay.firstOrNull() ?: return sentence
        val more = day.allDay.size - 1
        val title = agenda.title(first.event)
        val beside = if (more > 0) {
            resources.getQuantityString(R.plurals.from_text_day_all_day_more, more, title, more)
        } else {
            resources.getString(R.string.from_text_day_all_day, title)
        }
        return "$sentence $beside"
    }

    private fun fits(day: DraftDay.Fits): String {
        val from = day.from?.let(agenda::time)
        val until = day.until?.let(agenda::time)
        return when {
            from != null && until != null -> resources.getString(R.string.from_text_day_fits_between, from, until)
            until != null -> resources.getString(R.string.from_text_day_fits_until, until)
            from != null -> resources.getString(R.string.from_text_day_fits_from, from)
            else -> resources.getString(R.string.from_text_day_fits)
        }
    }

    /**
     * A note in a line; null for the two a sheet with a date never has ([DraftNote.NoDate] and
     * [DraftNote.TimeWithoutDate] are the other state's own words).
     */
    fun note(note: DraftNote, state: FromTextUiState.Proposal): String? = when (note) {
        DraftNote.Past -> resources.getString(R.string.from_text_note_past)

        is DraftNote.WeekdayMismatch -> resources.getString(
            R.string.from_text_note_weekday,
            DateTimeText.date(state.date, locale, DateStyle.LONG, startsLine = false),
            note.said.getDisplayName(TextStyle.FULL, locale),
        )

        DraftNote.NoTime -> resources.getString(R.string.from_text_note_no_time)

        is DraftNote.VagueTime -> said(state.text, note)?.let { resources.getString(R.string.from_text_note_vague, it) }
            ?: resources.getString(R.string.from_text_note_no_time)

        DraftNote.SkippedByClocks -> state.skipped?.let {
            resources.getString(R.string.from_text_note_skipped, time(it.written), time(it.shown))
        }

        DraftNote.Cut -> resources.getString(R.string.from_text_note_cut)

        DraftNote.NoDate, DraftNote.TimeWithoutDate -> null
    }

    /** The text's own words for a part of the day, where the span still stands in the text. */
    private fun said(text: String, note: DraftNote.VagueTime): String? =
        note.span.takeIf { it.end <= text.length }?.of(text)?.takeIf { it.isNotBlank() }

    fun time(time: LocalTime): String = DateTimeText.time(time, locale, agenda.uses24Hour)

    /** "until 11:30", as the agenda says an end. */
    fun until(time: LocalTime): String = resources.getString(DesignR.string.time_until, time(time))

    /**
     * A date as a chip says it, short; with its year where it is not this year's: a date read
     * with no year is the next time that day comes, which in December is next year's.
     */
    fun chip(date: LocalDate, today: LocalDate): String =
        DateTimeText.date(date, locale, DateStyle.MEDIUM, withYear = date.year != today.year)

    /** A date in full, for a screen reader and for a sentence's start. */
    fun full(date: LocalDate, today: LocalDate): String =
        DateTimeText.date(date, locale, DateStyle.LONG, withYear = date.year != today.year)

    /** An event's title as the agenda says it: its own, or the words for one that has none. */
    fun title(event: EventInstance): String = agenda.title(event)

    /**
     * When an event saved in the calendar is, as the calendar holds it: its date and its times
     * ("Sat, 12 Dec · 10:30 – 11:30"), its date and the whole day, or, for one of several whole
     * days, from which to which. An all-day event's dates are read in UTC, where they are stored
     * (PLANNING.md §4.2), never by the phone's zone.
     */
    fun saved(event: EventInstance, today: LocalDate): String {
        if (!event.allDay) {
            return resources.getString(
                R.string.from_text_saved_when,
                chip(agenda.dateOf(event.begin), today),
                agenda.range(event),
            )
        }
        val dates = event.allDayDates()
        return if (dates.start == dates.endInclusive) {
            resources.getString(
                R.string.from_text_saved_when,
                chip(dates.start, today),
                resources.getString(R.string.from_text_all_day),
            )
        } else {
            agenda.span(dates.start, dates.endInclusive, DateStyle.MEDIUM, fromTomorrow = false)
        }
    }

    /** What an underlined part is, said before the text's words for it. */
    fun part(part: DraftPart, words: String): String {
        val name = when (part) {
            DraftPart.TITLE -> R.string.from_text_title
            DraftPart.DATE -> R.string.from_text_part_date
            DraftPart.START -> R.string.from_text_part_start
            DraftPart.END -> R.string.from_text_part_end
            DraftPart.LENGTH -> R.string.from_text_part_length
            DraftPart.PLACE -> R.string.from_text_place
        }
        return resources.getString(R.string.from_text_part, resources.getString(name), words)
    }
}

/** The sheet's words for the current composition: its resources, its locale, the reader's clock. */
@Composable
internal fun rememberFromTextWords(state: FromTextUiState): FromTextWords {
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val agenda = rememberAgendaText(state.zone, state.clockFormat)
    return remember(resources, locale, agenda) { FromTextWords(resources, locale, agenda) }
}
