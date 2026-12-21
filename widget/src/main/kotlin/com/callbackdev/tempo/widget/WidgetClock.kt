package com.callbackdev.tempo.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.callbackdev.tempo.core.designsystem.format.DateTimeText
import com.callbackdev.tempo.core.designsystem.format.ZoneCities
import com.callbackdev.tempo.core.domain.clock.SecondZone
import com.callbackdev.tempo.core.domain.clock.uses24Hour
import com.callbackdev.tempo.core.model.ClockFormat
import com.callbackdev.tempo.core.model.DateStyle
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.callbackdev.tempo.core.designsystem.R as DesignR

/*
 * The card's clock: the system's `TextClock` (PLANNING.md §7), in a small layout placed in the
 * card through Glance's `AndroidRemoteViews`. The launcher draws it and the system moves it every
 * minute, with no work by Tempo, asleep or awake; a card's own repaints never touch it.
 *
 * And its date, which is text: a `TextClock` writes a weekday in the locale's own case ("lunedì")
 * and cannot write it as the head of a line, so Tempo writes it as Today does, and the card's
 * redraw at midnight turns it (owner, 21 Dec 2026; `WidgetRefreshArming`).
 */

/**
 * The patterns a clock is set with, as `TextClock` takes them: one for a phone on the 12-hour
 * clock and one for the 24-hour, both the locale's own (`DateFormat.getBestDateTimePattern`). The
 * phone's switch picks between them; a reader who chose a format on the card or in Tempo gets
 * that pattern in both.
 */
internal data class ClockPatterns(val twelve: String, val twentyFour: String) {
    /** The pattern this phone draws now: the samples draw it as text. */
    fun current(context: Context): String = if (DateFormat.is24HourFormat(context)) twentyFour else twelve

    /**
     * The time with [city] before it, as the second clock writes it ("New York 04:20", step 8.5):
     * one `TextClock` line, the city a quoted literal the system prints as it is.
     */
    fun inCity(resources: Resources, city: String): ClockPatterns {
        val literal = literal(city)
        return ClockPatterns(
            resources.getString(DesignR.string.second_clock, literal, twelve),
            resources.getString(DesignR.string.second_clock, literal, twentyFour),
        )
    }

    companion object {
        fun time(locale: Locale, format: ClockFormat): ClockPatterns {
            val twelve = DateFormat.getBestDateTimePattern(locale, "hm")
            val twentyFour = DateFormat.getBestDateTimePattern(locale, "Hm")
            return when (format) {
                ClockFormat.SYSTEM -> ClockPatterns(twelve, twentyFour)
                ClockFormat.H24 -> ClockPatterns(twentyFour, twentyFour)
                ClockFormat.H12 -> ClockPatterns(twelve, twelve)
            }
        }

        /**
         * [text] as a pattern's literal: quoted, its own apostrophes doubled ("L'Avana" is
         * `'L''Avana'`), so no letter of a city's name is read as a field of the time.
         */
        fun literal(text: String): String = "'" + text.replace("'", "''") + "'"
    }
}

/**
 * A card's date in one style, as Today writes it, capital first.
 *
 * @property broken the same date over two lines; null where it has no place to break.
 */
internal data class CardDate(val text: String, val broken: String?) {
    /** The date as drawn over [lines] lines. */
    fun over(lines: Int): String = if (lines > 1) broken ?: text else text

    companion object {
        fun of(moment: ZonedDateTime, locale: Locale, style: DateStyle): CardDate =
            CardDate(DateTimeText.date(moment, locale, style), DateTimeText.dateOverTwoLines(moment, locale, style))
    }
}

/** Whether a card's times are on the 24-hour clock: its own format, Tempo's, or the phone's. */
internal fun widgetUses24Hour(context: Context, format: ClockFormat): Boolean =
    format.uses24Hour(DateFormat.is24HourFormat(context))

/** The face a header's line is set in: [live] (a `TextClock`), or [text] (a `TextView`: a date, a sample's time). */
internal enum class ClockFace(val live: Int, val text: Int, val weight: TextWeight) {
    BOLD(R.layout.widget_clock_bold, R.layout.widget_clock_bold_frozen, TextWeight.BOLD),
    MEDIUM(R.layout.widget_clock_medium, R.layout.widget_clock_medium_frozen, TextWeight.MEDIUM),
    REGULAR(R.layout.widget_clock_regular, R.layout.widget_clock_regular_frozen, TextWeight.REGULAR),
}

/**
 * One clock line as `RemoteViews`: [patterns] in [face] at [sizeSp] and [color], over at most
 * [maxLines] lines; a touch on it sends [tap]. With [zone] it keeps that zone's time (the second
 * clock: `TextClock`'s own time zone, moved by the system as the first). With [frozenAt] it is the
 * same line drawn as text at that moment (the samples, the previews, the pictures), so it shows
 * the sample's time and not the moment a test happened to run.
 */
internal fun clockViews(
    context: Context,
    face: ClockFace,
    patterns: ClockPatterns,
    sizeSp: Float,
    color: Color,
    maxLines: Int,
    tap: PendingIntent?,
    frozenAt: ZonedDateTime?,
    zone: ZoneId? = null,
): RemoteViews {
    if (frozenAt != null) {
        val time = DateTimeFormatter.ofPattern(patterns.current(context), context.widgetLocale())
            .format(zone?.let { frozenAt.withZoneSameInstant(it) } ?: frozenAt)
        return textViews(context, face, time, sizeSp, color, maxLines, tap)
    }
    return RemoteViews(context.packageName, face.live).apply {
        setCharSequence(R.id.widget_clock, "setFormat12Hour", patterns.twelve)
        setCharSequence(R.id.widget_clock, "setFormat24Hour", patterns.twentyFour)
        if (zone != null) setString(R.id.widget_clock, "setTimeZone", zone.id)
        dress(sizeSp, color, maxLines, tap)
    }
}

/** One line of the header as plain text in the clock's own faces and measures: the date. */
internal fun textViews(
    context: Context,
    face: ClockFace,
    text: String,
    sizeSp: Float,
    color: Color,
    maxLines: Int,
    tap: PendingIntent?,
): RemoteViews = RemoteViews(context.packageName, face.text).apply {
    setTextViewText(R.id.widget_clock, text)
    dress(sizeSp, color, maxLines, tap)
}

private fun RemoteViews.dress(sizeSp: Float, color: Color, maxLines: Int, tap: PendingIntent?) {
    setTextViewTextSize(R.id.widget_clock, TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(R.id.widget_clock, color.toArgb())
    setInt(R.id.widget_clock, "setMaxLines", maxLines)
    if (tap != null) setOnClickPendingIntent(R.id.widget_clock, tap)
}

/**
 * A card's second clock (step 8.5): the zone it keeps and its line's patterns, the city before the
 * time as the card's own clock writes it.
 */
internal class SecondClock(val zone: ZoneId, val patterns: ClockPatterns)

/**
 * The second clock [model]'s card shows, with [time] as its own clock's patterns; null where the
 * reader did not turn it on for this card, chose no city in Tempo, or is in that city now.
 */
internal fun secondClock(context: Context, model: WidgetModel, time: ClockPatterns): SecondClock? {
    if (!model.look.showSecondZone) return null
    val zone = SecondZone.of(model.settings.secondZone, model.now.zone) ?: return null
    val city = ZoneCities.city(zone, context.widgetLocale()) ?: return null
    return SecondClock(zone, time.inCity(context.resources, city))
}

/**
 * The header's touch as a pending intent of the card's own, rather than Glance's action: Glance
 * gives an intent with no data a made-up one of its own, and the clock app's front door is opened
 * as the launcher opens it. Immutable, one per card and door.
 */
internal fun headerTap(context: Context, appWidgetId: Int, intent: Intent?): PendingIntent? = intent?.let {
    PendingIntent.getActivity(
        context,
        HEADER_REQUEST + appWidgetId,
        it,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

private const val HEADER_REQUEST = 0x7E40_0000

/**
 * The width of a clock line's widest text, in ems of [face]: the pattern the phone draws now, at a
 * late, wide minute. Only that one: switching the phone between 12 and 24 hours sends
 * `ACTION_TIME_CHANGED`, which draws every card again (`WidgetSystemReceiver`).
 */
internal fun clockEm(context: Context, patterns: ClockPatterns, face: ClockFace, at: ZonedDateTime): Float {
    val formatter = DateTimeFormatter.ofPattern(patterns.current(context), context.widgetLocale())
    return WideMinutes.maxOf { (h, m) -> textEm(context, formatter.format(at.withHour(h).withMinute(m)), face.weight) }
}

/** Minutes whose digits are the widest a clock shows, in the morning and in the evening. */
private val WideMinutes = listOf(10 to 58, 20 to 48, 23 to 58)
