package com.callbackdev.tempo.core.calendar

import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** The intents handed to the calendar app (PLANNING.md §4.7). */
@RunWith(AndroidJUnit4::class)
class CalendarIntentsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private val occurrence = EventInstance(
        eventId = 42,
        calendarId = 1,
        title = "Standup",
        location = null,
        begin = Instant.parse("2026-10-07T07:00:00Z"),
        end = Instant.parse("2026-10-07T07:30:00Z"),
        allDay = false,
        color = null,
    )

    @Test
    fun `an event opens at its own occurrence`() {
        val intent = CalendarIntents.view(occurrence)
        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.data.toString()).isEqualTo("content://com.android.calendar/events/42")
        assertThat(
            intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0),
        ).isEqualTo(occurrence.begin.toEpochMilli())
        assertThat(
            intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0),
        ).isEqualTo(occurrence.end.toEpochMilli())
    }

    @Test
    fun `a new event starts where asked and lasts an hour`() {
        val begin = Instant.parse("2026-10-07T08:30:00Z")
        val intent = CalendarIntents.insert(begin)
        assertThat(intent.action).isEqualTo(Intent.ACTION_INSERT)
        assertThat(intent.data).isEqualTo(CalendarContract.Events.CONTENT_URI)
        assertThat(intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0)).isEqualTo(begin.toEpochMilli())
        assertThat(intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0))
            .isEqualTo(Instant.parse("2026-10-07T09:30:00Z").toEpochMilli())
    }

    private val visit = FilledEvent(
        title = "Cardiology visit",
        place = "San Luca Clinic, Via Roma 3",
        description = "Your booking is confirmed for 12/12/2026 at 10:30.",
        begin = Instant.parse("2026-12-12T09:30:00Z"),
        end = Instant.parse("2026-12-12T10:00:00Z"),
    )

    /** A whole day as the provider stores it: midnight UTC of [first] to midnight UTC after its last date. */
    private fun wholeDays(first: String, dates: Long = 1) = FilledEvent(
        title = "Holiday",
        begin = LocalDate.parse(first).atStartOfDay(ZoneOffset.UTC).toInstant(),
        end = LocalDate.parse(first).plusDays(dates).atStartOfDay(ZoneOffset.UTC).toInstant(),
        allDay = true,
    )

    private fun Intent.begin(): Instant = Instant.ofEpochMilli(getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0))

    private fun Intent.end(): Instant = Instant.ofEpochMilli(getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0))

    @Test
    fun `a filled event arrives with its title, its place, its notes and its times`() {
        val intent = CalendarIntents.insert(visit)

        assertThat(intent.action).isEqualTo(Intent.ACTION_INSERT)
        assertThat(intent.data).isEqualTo(CalendarContract.Events.CONTENT_URI)
        assertThat(intent.getStringExtra(CalendarContract.Events.TITLE)).isEqualTo("Cardiology visit")
        assertThat(intent.getStringExtra(CalendarContract.Events.EVENT_LOCATION))
            .isEqualTo("San Luca Clinic, Via Roma 3")
        assertThat(intent.getStringExtra(CalendarContract.Events.DESCRIPTION))
            .isEqualTo("Your booking is confirmed for 12/12/2026 at 10:30.")
        assertThat(intent.begin()).isEqualTo(visit.begin)
        assertThat(intent.end()).isEqualTo(visit.end)
        assertThat(intent.hasExtra(CalendarContract.EXTRA_EVENT_ALL_DAY)).isFalse()
    }

    @Test
    fun `a field with nothing to say is not sent`() {
        val bare = CalendarIntents.insert(visit.copy(title = null, place = null, description = null))
        val blank = CalendarIntents.insert(visit.copy(title = "", place = "  ", description = "\n"))

        for (intent in listOf(bare, blank)) {
            assertThat(intent.hasExtra(CalendarContract.Events.TITLE)).isFalse()
            assertThat(intent.hasExtra(CalendarContract.Events.EVENT_LOCATION)).isFalse()
            assertThat(intent.hasExtra(CalendarContract.Events.DESCRIPTION)).isFalse()
            assertThat(intent.begin()).isEqualTo(visit.begin)
        }
    }

    @Test
    fun `a description of four thousand characters travels whole`() {
        val message = "Gentile assistito, si conferma la prenotazione. ".repeat(100).take(4_000)
        assertThat(message).hasLength(4_000)

        val intent = CalendarIntents.insert(visit.copy(description = message))

        assertThat(intent.getStringExtra(CalendarContract.Events.DESCRIPTION)).isEqualTo(message)
    }

    @Test
    fun `notes as long as the door takes travel whole, and longer ones are cut and say so`() {
        val whole = "x".repeat(CalendarIntents.NOTES_LENGTH)
        assertThat(sent(whole)).isEqualTo(whole)

        val page = "A page shared whole. ".repeat(5_000)
        assertThat(sent(page)).isEqualTo(page.take(CalendarIntents.NOTES_LENGTH) + "…")
    }

    @Test
    fun `notes are never cut in the middle of a character of two halves`() {
        // The cut would fall between the two halves of the last face.
        val faces = "x".repeat(CalendarIntents.NOTES_LENGTH - 1) + "😀".repeat(10)

        assertThat(sent(faces)).isEqualTo("x".repeat(CalendarIntents.NOTES_LENGTH - 1) + "…")
    }

    /** The notes the calendar app is handed for an event whose notes are [description]. */
    private fun sent(description: String): String? = CalendarIntents.insert(
        visit.copy(description = description),
    ).getStringExtra(CalendarContract.Events.DESCRIPTION)

    @Test
    fun `a filled event with an end that is not after its start lasts an hour`() {
        val intent = CalendarIntents.insert(visit.copy(end = visit.begin))
        assertThat(intent.end()).isEqualTo(visit.begin.plus(CalendarIntents.NEW_EVENT_LENGTH))
    }

    /**
     * The platform's editor reads the two times of a new all-day event by the phone's clock, takes
     * the date each falls on, and counts an end at midnight as the day before (PLANNING.md §4.7).
     * So a whole day is given as its dates' midnights in the phone's zone, west of Greenwich, east
     * of it and on it: read that way, it is the date asked and no other.
     */
    @Test
    fun `a whole day is its date's midnights by the phone's clock, wherever the phone is`() {
        val zones = listOf("America/New_York", "Europe/Rome", "Asia/Tokyo", "UTC", "Pacific/Kiritimati")
        for (zone in zones.map(ZoneId::of)) {
            val intent = CalendarIntents.insert(wholeDays("2026-12-12"), zone)

            assertThat(intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)).isTrue()
            assertThat(intent.begin()).isEqualTo(LocalDate.parse("2026-12-12").atStartOfDay(zone).toInstant())
            assertThat(intent.end()).isEqualTo(LocalDate.parse("2026-12-13").atStartOfDay(zone).toInstant())
            assertThat(datesAnEditorReads(intent, zone))
                .isEqualTo(LocalDate.parse("2026-12-12") to LocalDate.parse("2026-12-12"))
        }
    }

    @Test
    fun `midnight UTC would be another day, or two, away from Greenwich`() {
        // Why the door does not pass a whole day as the provider stores it.
        val stored = wholeDays("2026-12-12")
        val asStored = CalendarIntents.insert(stored.begin, stored.end)

        assertThat(datesAnEditorReads(asStored, ZoneId.of("America/New_York")).first)
            .isEqualTo(LocalDate.parse("2026-12-11"))
        assertThat(datesAnEditorReads(asStored, ZoneId.of("Europe/Rome")))
            .isEqualTo(LocalDate.parse("2026-12-12") to LocalDate.parse("2026-12-13"))
    }

    @Test
    fun `whole days from the first to the last`() {
        val rome = ZoneId.of("Europe/Rome")
        val intent = CalendarIntents.insert(wholeDays("2026-12-24", dates = 3), rome)

        assertThat(intent.begin()).isEqualTo(Instant.parse("2026-12-23T23:00:00Z"))
        assertThat(intent.end()).isEqualTo(Instant.parse("2026-12-26T23:00:00Z"))
        assertThat(datesAnEditorReads(intent, rome))
            .isEqualTo(LocalDate.parse("2026-12-24") to LocalDate.parse("2026-12-26"))
    }

    @Test
    fun `a whole day on the night the clocks change is still its date`() {
        val rome = ZoneId.of("Europe/Rome")
        val intent = CalendarIntents.insert(wholeDays("2027-03-28"), rome)

        // The date is twenty-three hours long there: its midnights, not a day of millis.
        assertThat(intent.begin()).isEqualTo(Instant.parse("2027-03-27T23:00:00Z"))
        assertThat(intent.end()).isEqualTo(Instant.parse("2027-03-28T22:00:00Z"))
        assertThat(datesAnEditorReads(intent, rome))
            .isEqualTo(LocalDate.parse("2027-03-28") to LocalDate.parse("2027-03-28"))
    }

    @Test
    fun `a whole day whose end is not after its start is the one date`() {
        val day = wholeDays("2026-12-12")
        val intent = CalendarIntents.insert(day.copy(end = day.begin), ZoneId.of("Europe/Rome"))

        assertThat(intent.begin()).isEqualTo(Instant.parse("2026-12-11T23:00:00Z"))
        assertThat(intent.end()).isEqualTo(Instant.parse("2026-12-12T23:00:00Z"))
    }

    @Test
    fun `the app that takes a new event takes a filled one`() {
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        assertThat(CalendarIntents.canOpen(app, CalendarIntents.insert(visit))).isFalse()
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.insert(visit.begin), calendarApp)
        assertThat(CalendarIntents.canOpen(app, CalendarIntents.insert(visit))).isTrue()
        assertThat(CalendarIntents.canOpen(app, CalendarIntents.insert(wholeDays("2026-12-12")))).isTrue()
    }

    /**
     * The first and the last date the platform's editor shows for a new all-day event, as its
     * source reads them (AOSP `EditEventView.setModel` and `setAllDayViewsVisibility`): each time
     * by the phone's clock, and an end at midnight one day back.
     */
    private fun datesAnEditorReads(intent: Intent, zone: ZoneId): Pair<LocalDate, LocalDate> {
        val begin = intent.begin().atZone(zone)
        val end = intent.end().atZone(zone)
        val last = if (end.hour == 0 && end.minute == 0) end.toLocalDate().minusDays(1) else end.toLocalDate()
        return begin.toLocalDate() to maxOf(last, begin.toLocalDate())
    }

    @Test
    fun `a day opens through the provider's time URI`() {
        val moment = Instant.parse("2026-10-07T10:00:00Z")
        val intent = CalendarIntents.openDay(moment)
        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.data.toString()).isEqualTo("content://com.android.calendar/time/${moment.toEpochMilli()}")
    }

    @Test
    fun `a button is drawn only if an app takes its intent`() {
        val intent = CalendarIntents.insert(Instant.parse("2026-10-07T08:30:00Z"))
        assertThat(CalendarIntents.canOpen(app, intent)).isFalse()
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(intent, calendarApp)
        assertThat(CalendarIntents.canOpen(app, intent)).isTrue()
    }
}
