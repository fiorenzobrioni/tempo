package com.callbackdev.tempo.feature.fromtext

import com.callbackdev.tempo.core.calendar.CalendarRead
import com.callbackdev.tempo.core.domain.text.DraftEdit
import com.callbackdev.tempo.core.domain.text.TextEvent
import com.callbackdev.tempo.core.domain.text.WrittenText
import com.callbackdev.tempo.core.model.Availability
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.UserSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/**
 * Texts a reader could hand over, and the days they fall on, for the sheet's tests and the README's
 * picture: read in Rome on Thursday 3 December 2026 at 10:20. Every text is invented, in the
 * shapes real ones have; every state is built as the view model builds it, from the domain's own
 * reader and the agenda's own builder, never from a provider (PLANNING.md §12).
 */
object FromTextSample {
    val zone: ZoneId = ZoneId.of("Europe/Rome")
    val now: ZonedDateTime = at("2026-12-03T10:20")

    /** A booking from a clinic's template: its date, its time, its place, and what it leaves in the text. */
    const val BOOKING = "Dear patient, this is a reminder of your CARDIOLOGY VISIT on 12/12/2026 at 10:30 at " +
        "San Luca Medical Centre, 3 Roma Street. To cancel call 800 123 123 at least 48 hours before. " +
        "Booking no. 2026/004512."

    const val BOOKING_IT = "Gentile assistito, si conferma la prenotazione della prestazione VISITA CARDIOLOGICA " +
        "per il giorno 12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3. Per disdire " +
        "entro 48 ore dall'appuntamento chiamare il numero verde 800.123.123. Codice prenotazione 2026/004512."

    /** 12 December 2026 is a Saturday. */
    const val WRONG_WEEKDAY = "Dentist on Thursday 12 December at 3pm"
    const val TWO_VISITS = "First visit on 15/1 at 9, check-up on 22/1 at 9. Both at Elm Road Surgery."
    const val NO_DATE = "Call me when you can, thanks!"
    const val TIME_ONLY = "Meeting at 10:30 in room 4B"
    const val AFTERNOON = "Dentist tomorrow afternoon"
    const val GONE = "Your delivery was on 1 December at 9"
    const val TWO_READINGS = "Meeting on 3/4 at 10"
    const val CLOCKS_FORWARD = "Team meeting on 28 March 2027 at 02:30"
    const val WHOLE_DAY = "School trip on 12 December"
    const val DINNER = "Dinner with Marco on Friday from 8 to 10 at The Ivy"
    const val THREE_VISITS = "Your bookings:\nEye test 10/12 at 9:00\nBlood test 11/12 at 7:30\nScan 14/12 at 15:00"

    val personal = calendar(1, "Personal", 0xFF0B8043.toInt())
    val work = calendar(2, "Work", 0xFF039BE5.toInt())
    val calendars = listOf(personal, work)

    /** Saturday 12 December, the booking's day. */
    val breakfast = timed(1, "2026-12-12T08:30", "2026-12-12T09:30", "Breakfast with Anna", personal)
    val meeting = timed(2, "2026-12-12T10:00", "2026-12-12T11:30", "Meeting", work)
    val call = timed(3, "2026-12-12T11:00", "2026-12-12T11:15", "Call with Lisbon", work)
    val lunch = timed(4, "2026-12-12T12:00", "2026-12-12T13:00", "Lunch", personal)
    val holidays = allDay(5, "2026-12-12", 2, "Holidays", personal)
    val birthday = allDay(6, "2026-12-12", 1, "Anna’s birthday", personal)

    /**
     * The booking as the reader saved it in the calendar app: in the work calendar, under a title
     * and to an end they set there. What the sheet says is in the calendar is this, not its proposal.
     */
    val savedVisit = timed(20, "2026-12-12T10:30", "2026-12-12T11:15", "Cardiologist", work).copy(color = work.color)
    val savedTrip = allDay(21, "2026-12-12", 1, "School trip", personal).copy(color = personal.color)

    /** What a reader writes in the sheet's own field (Phase 12), in their words. */
    const val DINNER_WRITTEN = "Dinner with Marco Friday at 8pm"
    const val DINNER_WRITTEN_IT = "Cena con Marco venerdì alle 20"

    /** Friday 4 December, the dinner's day: drinks before it. */
    val drinks = timed(7, "2026-12-04T18:30", "2026-12-04T19:30", "Drinks with Anna", work)

    val settings = UserSettings(onboardingCompleted = true)

    fun at(local: String): ZonedDateTime = LocalDateTime.parse(local).atZone(zone)

    /** [text] as the domain reads it at [now]: one draft for each appointment it names. */
    fun drafts(
        text: String,
        subject: String? = null,
        order: NumericDateOrder = NumericDateOrder.DAY_MONTH,
    ): List<DraftEdit> = TextEvent.read(text, subject, now.toLocalDate(), zone, order).drafts.map(DraftEdit::of)

    /**
     * The sheet for [text], on a day that holds [events].
     *
     * @param correct what the reader changed since the text was read, on the draft shown.
     * @param permission false where Tempo may not read the calendar.
     */
    fun state(
        text: String = BOOKING,
        events: List<EventInstance> = emptyList(),
        which: Int = 0,
        settings: UserSettings = this.settings,
        permission: Boolean = true,
        canOpen: Boolean = true,
        saved: Map<Int, SavedEvent> = emptyMap(),
        correct: (DraftEdit) -> DraftEdit = { it },
    ): FromTextUiState {
        val drafts = drafts(text).mapIndexed { n, draft -> if (n == which) correct(draft) else draft }
        return fromTextState(
            text = text,
            drafts = drafts,
            which = which,
            settings = settings,
            read = when {
                drafts[which].date == null -> null
                permission -> CalendarRead.Read(calendars, events)
                else -> CalendarRead.NoPermission
            },
            canOpen = canOpen,
            now = now,
            saved = saved,
        )
    }

    /**
     * The sheet opened on its own field, with [text] written in it and read, as the view model
     * builds it (PLANNING.md §11 step 12.2).
     *
     * @param day the date the month had chosen, from the month's door.
     * @param pasted the text came by «Paste».
     * @param saved the drafts found saved, for «Done».
     */
    fun written(
        text: String = DINNER_WRITTEN,
        events: List<EventInstance> = emptyList(),
        day: LocalDate? = null,
        pasted: Boolean = false,
        which: Int = 0,
        settings: UserSettings = this.settings,
        canOpen: Boolean = true,
        saved: Map<Int, SavedEvent> = emptyMap(),
        correct: (DraftEdit) -> DraftEdit = { it },
    ): FromTextUiState {
        val drafts = if (text.isEmpty()) listOf(DraftEdit()) else drafts(text)
        val shown = drafts.mapIndexed { n, draft -> if (n == which) correct(draft) else draft }
        return fromTextState(
            text = text,
            drafts = shown,
            which = which,
            settings = settings,
            read = if (shown[which].date == null) null else CalendarRead.Read(calendars, events),
            canOpen = canOpen,
            now = now,
            saved = saved,
            written = Written(day, WrittenText.isMessage(text, pasted)),
        )
    }

    /** [text] in the field, not read yet: the state the sheet shows during the pause in the typing. */
    fun unread(text: String): FromTextUiState = fromTextState(
        text = text,
        drafts = listOf(DraftEdit()),
        which = 0,
        settings = settings,
        read = null,
        canOpen = true,
        now = now,
        written = Written(null, attachable = false),
    )

    fun proposal(
        text: String = BOOKING,
        events: List<EventInstance> = emptyList(),
        which: Int = 0,
        settings: UserSettings = this.settings,
        permission: Boolean = true,
        canOpen: Boolean = true,
        correct: (DraftEdit) -> DraftEdit = { it },
    ): FromTextUiState.Proposal =
        state(text, events, which, settings, permission, canOpen, correct = correct) as FromTextUiState.Proposal

    /**
     * The sheet back from the calendar app, with [event] found saved for the appointment shown.
     *
     * @param others the text's other appointments already in the calendar, by their place in it.
     * @param canView false where no app on the phone opens an event's page.
     */
    fun done(
        text: String = BOOKING,
        event: EventInstance = savedVisit,
        which: Int = 0,
        others: Set<Int> = emptySet(),
        settings: UserSettings = this.settings,
        canView: Boolean = true,
    ): FromTextUiState.Done = state(
        text = text,
        which = which,
        settings = settings,
        saved = (others + which).associateWith { SavedEvent(event, canView) },
    ) as FromTextUiState.Done

    private fun calendar(id: Long, name: String, color: Int) = CalendarInfo(
        id = id,
        name = name,
        accountName = "lucia@example.com",
        accountType = "com.google",
        color = color,
        visibleInProvider = true,
        isPrimary = id == 1L,
    )

    fun timed(id: Long, from: String, to: String, title: String?, calendar: CalendarInfo = personal) = EventInstance(
        eventId = id,
        calendarId = calendar.id,
        title = title,
        location = null,
        begin = at(from).toInstant(),
        end = at(to).toInstant(),
        allDay = false,
        color = null,
    )

    fun allDay(id: Long, first: String, dates: Long, title: String, calendar: CalendarInfo = personal) = EventInstance(
        eventId = id,
        calendarId = calendar.id,
        title = title,
        location = null,
        begin = LocalDate.parse(first).atStartOfDay(ZoneOffset.UTC).toInstant(),
        end = LocalDate.parse(first).plusDays(dates).atStartOfDay(ZoneOffset.UTC).toInstant(),
        allDay = true,
        color = null,
        availability = Availability.FREE,
    )
}
