package com.callbackdev.tempo.feature.fromtext

import com.callbackdev.tempo.core.calendar.CalendarRead
import com.callbackdev.tempo.core.domain.agenda.AgendaBuilder
import com.callbackdev.tempo.core.domain.calendar.CalendarChoices
import com.callbackdev.tempo.core.domain.text.DraftDay
import com.callbackdev.tempo.core.domain.text.DraftEdit
import com.callbackdev.tempo.core.domain.text.DraftMark
import com.callbackdev.tempo.core.domain.text.SkippedTime
import com.callbackdev.tempo.core.domain.text.WrittenText
import com.callbackdev.tempo.core.model.ClockFormat
import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import com.callbackdev.tempo.core.model.UserSettings
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The sheet, as it is drawn (PLANNING.md §11 steps 11.4 and 11.5): the text the reader handed over,
 * the event read in it as they have corrected it, and what the calendar says of its day; or, back
 * from the calendar app, the event they saved there. Immutable, built by [FromTextViewModel]; the
 * sheet is a plain function of it, so its tests draw it without a provider. Held in memory and
 * nowhere else: the text is the reader's.
 *
 * @property text the text as received: what is underlined is underlined in it.
 * @property which the appointment shown, from 0, of the [count] the text names.
 * @property canOpen whether an app on the phone takes a new event: the button is not drawn
 *   otherwise, and the sheet says why.
 * @property written the sheet's own field, where the reader writes the text (PLANNING.md §11 step
 *   12.1); null for a text handed over.
 */
sealed interface FromTextUiState {
    val text: String
    val draft: DraftEdit
    val which: Int
    val count: Int
    val today: LocalDate
    val zone: ZoneId
    val clockFormat: ClockFormat
    val canOpen: Boolean
    val written: Written?

    /** What is underlined in [text]: the parts read in it that the draft still says. */
    val marks: List<DraftMark> get() = draft.marks()

    /**
     * An event with its date, ready to be handed over.
     *
     * @property day what the date already holds. Null while it is being read, for a date that has
     *   passed (the notes say so) and where the calendar cannot be read ([dayUnknown]).
     * @property dayUnknown Tempo may not read the calendar: said in place of the day.
     * @property notes what the reader is told about the draft as it stands, in the order said.
     * @property skipped the time of the draft that no clock shows that night, and the one shown
     *   in its place; with [DraftNote.SkippedByClocks] among the [notes].
     * @property attach whether the text goes into the event's notes.
     */
    data class Proposal(
        override val text: String,
        override val draft: DraftEdit,
        override val which: Int,
        override val count: Int,
        override val today: LocalDate,
        override val zone: ZoneId,
        override val clockFormat: ClockFormat,
        override val canOpen: Boolean,
        val date: LocalDate,
        val day: DraftDay?,
        val dayUnknown: Boolean,
        val notes: List<DraftNote>,
        val skipped: SkippedTime?,
        val attach: Boolean,
        override val written: Written? = null,
    ) : FromTextUiState {
        /**
         * The event as it would be handed over now: the text in its notes where the reader attaches
         * it and, written in the field, where it is a message rather than the sentence the event
         * was made from.
         */
        val filled: FilledEvent? get() = draft.filled(text.takeIf { attach && written?.attachable != false }, zone)
    }

    /**
     * No date could be read, or the reader refused the one that was: never a guessed one (ADR
     * 0006, decision 4). The sheet says so and asks; with a time read ([DraftEdit.start]), today
     * or tomorrow is the reader's to say.
     *
     * @property cut the text was longer than what was read.
     */
    data class NoDate(
        override val text: String,
        override val draft: DraftEdit,
        override val which: Int,
        override val count: Int,
        override val today: LocalDate,
        override val zone: ZoneId,
        override val clockFormat: ClockFormat,
        override val canOpen: Boolean,
        val cut: Boolean,
        override val written: Written? = null,
    ) : FromTextUiState

    /**
     * The event is in the calendar: the reader saved it in the calendar app, and Tempo found it
     * there when they came back (ADR 0006, decision 7). Drawn from what was saved and not from
     * what was proposed: the editor had the last word. It stays until the reader closes the sheet.
     *
     * @property event the calendar's own row: its title, its date and its times as saved.
     * @property canView whether an app on the phone opens the event's page: «See in calendar» is
     *   not drawn otherwise.
     * @property left how many of the text's appointments are not in the calendar yet.
     * @property next the first of them, from 0, for «Propose it»; null when none is left.
     */
    data class Done(
        override val text: String,
        override val draft: DraftEdit,
        override val which: Int,
        override val count: Int,
        override val today: LocalDate,
        override val zone: ZoneId,
        override val clockFormat: ClockFormat,
        override val canOpen: Boolean,
        val event: EventInstance,
        val canView: Boolean,
        val left: Int,
        val next: Int?,
        override val written: Written? = null,
    ) : FromTextUiState
}

/**
 * The sheet's own field, where the reader writes the text rather than hands it over (PLANNING.md §11
 * step 12.1; ADR 0007).
 *
 * @property day the date the month had chosen when the field was opened from it: offered, never
 *   taken, for a text that names a time and no day. Null from the launcher and from Today.
 * @property attachable the text is a message rather than a sentence typed ([WrittenText.isMessage]):
 *   only then may it go into the event's notes, and «Attach the message» is offered.
 */
data class Written(val day: LocalDate?, val attachable: Boolean)

/**
 * An event found in the calendar after the sheet handed one over ([FromTextUiState.Done]).
 *
 * @property canView whether an app on the phone opens its page.
 */
data class SavedEvent(val event: EventInstance, val canView: Boolean)

/**
 * The sheet's state from what is known at [now]: the drafts as corrected, the reader's settings and
 * one look at the phone. Pure, so the view model and the sheet's tests build the same state from
 * the same things.
 *
 * @param which the draft on screen, from 0.
 * @param read the calendar on that draft's date: null while it is being read, and where the draft
 *   has no date. Weighed with the reader's own choices, as Today weighs a day.
 * @param saved the drafts found saved in the calendar, each by its place among [drafts]: one of
 *   them on screen is [FromTextUiState.Done].
 * @param written the sheet's own field; null for a text handed over.
 */
internal fun fromTextState(
    text: String,
    drafts: List<DraftEdit>,
    which: Int,
    settings: UserSettings,
    read: CalendarRead?,
    canOpen: Boolean,
    now: ZonedDateTime,
    saved: Map<Int, SavedEvent> = emptyMap(),
    written: Written? = null,
): FromTextUiState {
    val draft = drafts[which]
    val zone = now.zone
    val today = now.toLocalDate()
    saved[which]?.let { found ->
        val left = drafts.indices.filter { it !in saved }
        return FromTextUiState.Done(
            text = text,
            draft = draft,
            which = which,
            count = drafts.size,
            today = today,
            zone = zone,
            clockFormat = settings.clockFormat,
            canOpen = canOpen,
            event = found.event,
            canView = found.canView,
            left = left.size,
            next = left.firstOrNull(),
            written = written,
        )
    }
    val date = draft.date?.value
    val times = draft.times(zone)
    if (date == null || times == null) {
        return FromTextUiState.NoDate(
            text = text,
            draft = draft,
            which = which,
            count = drafts.size,
            today = today,
            zone = zone,
            clockFormat = settings.clockFormat,
            canOpen = canOpen,
            cut = draft.cut,
            written = written,
        )
    }
    val day = (read as? CalendarRead.Read)?.let {
        val on = AgendaBuilder.days(
            instances = it.instances,
            calendars = it.calendars,
            filter = CalendarChoices.agendaFilter(settings, it.calendars),
            now = now.toInstant(),
            zone = zone,
            from = date,
            to = date,
        ).single()
        DraftDay.of(times.begin, times.end, times.allDay, on, now.toInstant(), zone)
    }
    return FromTextUiState.Proposal(
        text = text,
        draft = draft,
        which = which,
        count = drafts.size,
        today = today,
        zone = zone,
        clockFormat = settings.clockFormat,
        canOpen = canOpen,
        date = date,
        day = day,
        dayUnknown = read == CalendarRead.NoPermission,
        notes = draft.notes(today, zone),
        skipped = draft.skipped(zone),
        attach = settings.attachMessage,
        written = written,
    )
}
