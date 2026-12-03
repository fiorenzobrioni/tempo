package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.Rome
import com.callbackdev.tempo.core.model.DraftTitle
import com.callbackdev.tempo.core.model.EventDraft
import com.callbackdev.tempo.core.model.Found
import com.callbackdev.tempo.core.model.NumericDateOrder
import java.time.LocalDate
import java.time.ZoneId

/** The day the texts are read on unless a test says another: Thursday 3 December 2026. */
internal val Today: LocalDate = LocalDate.of(2026, 12, 3)

internal fun find(
    text: String,
    today: LocalDate = Today,
    order: NumericDateOrder = NumericDateOrder.DAY_MONTH,
): TextFound = TextDates.find(Tokens.of(text), today, order)

/** The one draft of [text]. */
internal fun read(
    text: String,
    today: LocalDate = Today,
    zone: ZoneId = Rome,
    order: NumericDateOrder = NumericDateOrder.DAY_MONTH,
    subject: String? = null,
): EventDraft = TextEvent.read(text, subject, today, zone, order).drafts.single()

/** Every draft of [text]. */
internal fun drafts(text: String, today: LocalDate = Today): List<EventDraft> =
    TextEvent.read(text, null, today, Rome, NumericDateOrder.DAY_MONTH).drafts

/** The title of [text]'s one draft. */
internal fun title(text: String, subject: String? = null): String? = read(text, subject = subject).title?.value

/** The place of [text]'s one draft. */
internal fun place(text: String): String? = read(text).place?.value

/** What was read and what it is, "12 dicembre=2026-12-12": a span is checked by the words it covers. */
internal fun Found<*>.said(text: String): String = "${span.of(text)}=$value"

/**
 * A title as [said] writes a value: the words it was read at, then what it is, "VISITA
 * CARDIOLOGICA=Visita cardiologica"; nothing before the "=" for a title that is no one run of the text.
 */
internal fun DraftTitle.said(text: String): String = "${span?.of(text).orEmpty()}=$value"

/** The dates of [text], each as [said]. */
internal fun dates(
    text: String,
    today: LocalDate = Today,
    order: NumericDateOrder = NumericDateOrder.DAY_MONTH,
): List<String> = find(text, today, order).dates.map { it.date.said(text) }

/** The times of [text], each as [said], a range as its two ends. */
internal fun times(text: String): List<String> =
    find(text).times.map { time -> listOfNotNull(time.start, time.end).joinToString(" - ") { it.said(text) } }
