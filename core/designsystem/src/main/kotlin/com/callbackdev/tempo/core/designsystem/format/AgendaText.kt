package com.callbackdev.tempo.core.designsystem.format

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import com.callbackdev.tempo.core.designsystem.R
import com.callbackdev.tempo.core.domain.agenda.EventZone
import com.callbackdev.tempo.core.domain.clock.SecondZone
import com.callbackdev.tempo.core.domain.today.AlarmDay
import com.callbackdev.tempo.core.domain.today.DaySummary
import com.callbackdev.tempo.core.domain.today.TodaySentence
import com.callbackdev.tempo.core.domain.today.Tomorrow
import com.callbackdev.tempo.core.model.ClockFormat
import com.callbackdev.tempo.core.model.DateStyle
import com.callbackdev.tempo.core.model.EventInstance
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/**
 * The agenda's words, for Today and for the widgets (Phase 4) alike: one place, so the two never
 * tell the day in two ways. Every word is a resource in both languages; the order of a date and a
 * time is the locale's ([DateTimeText]). Plain functions over [Resources], so a Glance card can
 * call them as well as a composable.
 */
class AgendaText(
    private val resources: Resources,
    private val locale: Locale,
    val zone: ZoneId,
    val uses24Hour: Boolean,
) {
    fun time(moment: Instant): String = DateTimeText.time(moment.atZone(zone), locale, uses24Hour)

    /** The day marker in [time]'s text ("AM"), where the reader's clock writes one: Today sets it small. */
    fun marker(moment: Instant): String? = DateTimeText.timeParts(moment.atZone(zone), locale, uses24Hour).marker

    fun title(event: EventInstance): String = event.title ?: resources.getString(R.string.event_no_title)

    /** "10:00 – 11:00"; a moment alone when the event has no length. */
    fun range(event: EventInstance): String = if (event.begin ==
        event.end
    ) {
        time(event.begin)
    } else {
        resources.getString(R.string.time_range, time(event.begin), time(event.end))
    }

    fun from(moment: Instant): String = resources.getString(R.string.time_from, time(moment))

    fun until(moment: Instant): String = resources.getString(R.string.time_until, time(moment))

    /**
     * "until 11:00"; an end on a later date says its day, so it never reads as today's: "until
     * tomorrow at 6:00", "until Friday at 17:00" (review of 30 Oct 2026).
     */
    fun until(moment: Instant, today: LocalDate): String {
        val date = endDate(moment)
        return when {
            date <= today -> until(moment)
            date == today.plusDays(1) -> resources.getString(R.string.time_until_tomorrow, time(moment))
            else -> resources.getString(R.string.time_until_day, time(moment), otherDay(date, today))
        }
    }

    /** The date a moment falls on, in the phone's zone. */
    fun dateOf(moment: Instant): LocalDate = LocalDate.ofInstant(moment, zone)

    /** The date an end falls on: an end at midnight closes the date before it ("until 00:00"). */
    fun endDate(moment: Instant): LocalDate = LocalDate.ofInstant(moment.minusNanos(1), zone)

    /**
     * Another date inside a sentence: its weekday within a week of [reference] ("Friday",
     * "venerdì"), else in full ("Wednesday 14 October"), as the locale writes it mid-sentence.
     */
    fun otherDay(date: LocalDate, reference: LocalDate): String =
        if (abs(ChronoUnit.DAYS.between(reference, date)) < DAYS_A_WEEKDAY_NAMES) {
            date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        } else {
            DateTimeText.date(date, locale, DateStyle.LONG, startsLine = false)
        }

    /** "45 min", "2 h", "1 h 30 min", rounded to the minute. */
    fun duration(length: Duration): String {
        val minutes = length.toMinutes().coerceAtLeast(0)
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0L -> resources.getString(R.string.duration_m, m)
            m == 0L -> resources.getString(R.string.duration_h, h)
            else -> resources.getString(R.string.duration_hm, h, m)
        }
    }

    /** The day in one sentence (PLANNING.md §6), ending with its full stop; [today] is the phone's date. */
    fun sentence(sentence: TodaySentence, today: LocalDate): String = sentenceText(sentence, today).text

    /**
     * The day's sentence with its first clause told apart, so Today can set it in ink and the rest
     * quieter: what is true now ("Design review until 11:00", "Nothing left today;"), before what
     * comes after it. A sentence of one clause is all lead.
     */
    fun sentenceText(sentence: TodaySentence, today: LocalDate): SentenceText = when (sentence) {
        is TodaySentence.UnderWay -> SentenceText(
            lead = resources.getString(
                R.string.sentence_under_way,
                title(sentence.event),
                until(sentence.event.end, today),
            ),
            rest = more(sentence.laterToday),
        )

        is TodaySentence.Soon -> SentenceText(
            lead = resources.getQuantityString(
                R.plurals.sentence_soon,
                sentence.minutes,
                title(sentence.event),
                sentence.minutes,
            ),
            rest = more(sentence.laterToday),
        )

        is TodaySentence.FreeUntil -> SentenceText(
            lead = resources.getString(
                R.string.sentence_free_until,
                time(sentence.event.begin),
                title(sentence.event),
            ),
            rest = andMore(sentence.laterToday),
        )

        is TodaySentence.AllDone -> when (val tomorrow = sentence.tomorrow) {
            is Tomorrow.StartsWith -> SentenceText.clauses(
                resources.getString(R.string.sentence_done_tomorrow, time(tomorrow.event.begin), title(tomorrow.event)),
            )

            Tomorrow.Free -> SentenceText(resources.getString(R.string.sentence_done_tomorrow_free))

            Tomorrow.NotShown -> SentenceText(resources.getString(R.string.sentence_done))
        }

        is TodaySentence.FreeDay -> when (val tomorrow = sentence.tomorrow) {
            is Tomorrow.StartsWith -> SentenceText.clauses(
                resources.getString(
                    R.string.sentence_free_day_tomorrow,
                    time(tomorrow.event.begin),
                    title(tomorrow.event),
                ),
            )

            Tomorrow.Free -> SentenceText(resources.getString(R.string.sentence_free_day_tomorrow_free))

            Tomorrow.NotShown -> SentenceText(resources.getString(R.string.sentence_free_day))
        }
    }

    /** ", then 2 more today." or ", the last today." */
    private fun more(count: Int): String = if (count > 0) {
        resources.getQuantityString(R.plurals.sentence_then_more, count, count)
    } else {
        resources.getString(R.string.sentence_last)
    }

    /** After "Free until 15:00, then Dentist": ", and 2 more after it." or the full stop. */
    private fun andMore(count: Int): String = if (count > 0) {
        resources.getQuantityString(R.plurals.sentence_and_more, count, count)
    } else {
        resources.getString(R.string.sentence_end)
    }

    /** A day after today in a few words: "3 events, 9:00 to 18:00." or "Nothing planned." */
    fun summary(summary: DaySummary): String {
        val first = summary.first
        val lastEnd = summary.lastEnd
        return when {
            summary.timedCount > 0 && first != null && lastEnd != null && summary.firstEventStartsOnDate ->
                resources.getQuantityString(
                    R.plurals.summary_events,
                    summary.timedCount,
                    summary.timedCount,
                    time(first),
                    time(lastEnd),
                )

            summary.timedCount > 0 -> resources.getQuantityString(
                R.plurals.summary_events_count,
                summary.timedCount,
                summary.timedCount,
            )

            summary.allDayCount > 0 -> resources.getQuantityString(
                R.plurals.summary_all_day,
                summary.allDayCount,
                summary.allDayCount,
            )

            else -> resources.getString(R.string.summary_nothing)
        }
    }

    /** A date in [style], capitalised as it starts a line. */
    fun date(date: LocalDate, style: DateStyle): String = DateTimeText.date(date, locale, style)

    /**
     * Two days as a span, in words: "From Monday 12 October to Tuesday 13 October", "From tomorrow
     * to Friday 9 October". Not two names around a dash, which read as one day named twice
     * ("Tomorrow – Friday 9 October" said tomorrow was Friday; owner, PLANNING.md §15, 10 Oct 2026).
     */
    fun span(from: LocalDate, to: LocalDate, style: DateStyle, fromTomorrow: Boolean): String {
        val end = DateTimeText.date(to, locale, style, startsLine = false)
        return if (fromTomorrow) {
            resources.getString(R.string.date_span_tomorrow, end)
        } else {
            resources.getString(R.string.date_span, DateTimeText.date(from, locale, style, startsLine = false), end)
        }
    }

    /** A run of empty days in a few words: "Nothing planned." for one, "4 days with nothing planned." */
    fun nothingPlanned(days: Int): String = if (days > 1) {
        resources.getQuantityString(R.plurals.summary_nothing_days, days, days)
    } else {
        nothingPlanned()
    }

    /** "Nothing planned.", a day's summary with nothing in it. */
    fun nothingPlanned(): String = resources.getString(R.string.summary_nothing)

    /**
     * An event's start in the zone it was written in, where the phone's clock reads another time
     * ([EventZone.differs]): "09:00 in Lisbon". Null where the event has no such zone, or the
     * zone no city to say.
     */
    fun ownZone(event: EventInstance): String? {
        val own = EventZone.differs(event, zone) ?: return null
        val city = ZoneCities.city(own, locale) ?: return null
        return resources.getString(
            R.string.time_in_zone,
            DateTimeText.time(event.begin.atZone(own), locale, uses24Hour),
            city,
        )
    }

    /**
     * The second clock at [now] (step 8.5): "New York 04:20", and its date where it is not the
     * phone's: "Tokyo 06:20 · tomorrow". Null where [other] has no city to say.
     */
    fun secondClock(now: Instant, other: ZoneId): String? {
        val city = ZoneCities.city(other, locale) ?: return null
        val time = DateTimeText.time(now.atZone(other), locale, uses24Hour)
        return when (val days = SecondZone.daysAhead(now, zone, other)) {
            0L -> resources.getString(R.string.second_clock, city, time)

            1L -> resources.getString(R.string.second_clock_tomorrow, city, time)

            -1L -> resources.getString(R.string.second_clock_yesterday, city, time)

            else -> resources.getString(
                R.string.second_clock_day,
                city,
                time,
                dateOf(now).plusDays(days).dayOfWeek.getDisplayName(TextStyle.FULL, locale),
            )
        }
    }

    /** "Alarm tomorrow at 7:00". */
    fun alarm(at: Instant, day: AlarmDay): String = when (day) {
        AlarmDay.Today -> resources.getString(R.string.alarm_today, time(at))

        AlarmDay.Tomorrow -> resources.getString(R.string.alarm_tomorrow, time(at))

        is AlarmDay.On -> resources.getString(
            R.string.alarm_on,
            day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
            time(at),
        )
    }
}

/** A weekday's name alone says a date for six days either side; past that it needs its date. */
private const val DAYS_A_WEEKDAY_NAMES = 7

/**
 * The day's sentence in two parts: see [AgendaText.sentenceText].
 *
 * @property lead its first clause, with the mark that closes it where the words carry one.
 * @property rest what follows, to the full stop; empty for a sentence of one clause.
 */
data class SentenceText(val lead: String, val rest: String = "") {
    val text: String get() = lead + rest

    /**
     * The sentence with its line broken where its second clause starts ("Design review until
     * 11:00," over "then 3 more today."). The break comes after the space and does not replace it:
     * against the comma it made both lines 2 to 5 pixels taller (measured on Android 15's and
     * 17's images). Null where nothing follows the first clause but the full stop.
     */
    val broken: SentenceText?
        get() = rest.indexOf(' ').takeIf { it >= 0 }?.let { at -> copy(rest = rest.replaceRange(at, at + 1, " \n")) }

    companion object {
        /**
         * [whole] parted after its first semicolon, where today's clause ends and tomorrow's
         * starts in both languages; a translation that writes none is all lead.
         */
        fun clauses(whole: String): SentenceText {
            val end = whole.indexOf(';') + 1
            return if (end == 0) SentenceText(whole) else SentenceText(whole.substring(0, end), whole.substring(end))
        }
    }
}

/** The agenda's words for the current composition: its resources, its locale, the reader's clock. */
@Composable
fun rememberAgendaText(zone: ZoneId, clockFormat: ClockFormat): AgendaText {
    val resources = LocalResources.current
    val locale = LocalLocale.current.platformLocale
    val uses24 = uses24Hour(clockFormat)
    return remember(resources, locale, zone, uses24) { AgendaText(resources, locale, zone, uses24) }
}
