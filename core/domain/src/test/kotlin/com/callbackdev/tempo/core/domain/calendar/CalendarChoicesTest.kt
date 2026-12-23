package com.callbackdev.tempo.core.domain.calendar

import com.callbackdev.tempo.core.domain.agenda.agenda
import com.callbackdev.tempo.core.domain.agenda.at
import com.callbackdev.tempo.core.domain.agenda.calendar
import com.callbackdev.tempo.core.domain.agenda.day
import com.callbackdev.tempo.core.domain.agenda.timed
import com.callbackdev.tempo.core.model.CalendarChoice
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.UserSettings
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CalendarChoicesTest {
    /** Whether [calendar], alone on the phone unless [among] says otherwise, is shown. */
    private fun isShown(
        calendar: CalendarInfo,
        choices: List<CalendarChoice>,
        among: List<CalendarInfo> = listOf(calendar),
    ) = calendar.id in CalendarChoices.shown(among, choices)

    private fun choose(
        settings: UserSettings,
        calendar: CalendarInfo,
        shown: Boolean,
        among: List<CalendarInfo> = listOf(calendar),
    ) = CalendarChoices.choose(settings, calendar, shown, among)

    @Test
    fun `with no word from the reader, the calendar app decides`() {
        assertThat(isShown(calendar(1, visible = true), emptyList())).isTrue()
        assertThat(isShown(calendar(2, visible = false), emptyList())).isFalse()
    }

    @Test
    fun `the reader's word wins over the calendar app's`() {
        val hiddenInApp = calendar(2, visible = false)
        val settings = choose(UserSettings(), hiddenInApp, shown = true)
        assertThat(isShown(hiddenInApp, settings.calendarChoices)).isTrue()
    }

    @Test
    fun `choosing again replaces the choice, never doubles it`() {
        val family = calendar(1)
        val once = choose(UserSettings(), family, shown = false)
        val twice = choose(once, family, shown = true)
        assertThat(twice.calendarChoices).hasSize(1)
        assertThat(twice.calendarChoices.single().shown).isTrue()
    }

    @Test
    fun `a calendar renamed in its app keeps the reader's choice`() {
        val settings = choose(UserSettings(), calendar(1), shown = false)
        val renamed = calendar(1).copy(name = "Family, renamed")
        assertThat(isShown(renamed, settings.calendarChoices)).isFalse()
    }

    @Test
    fun `a restored phone finds the choice by account and name, under a new id`() {
        val settings = choose(UserSettings(), calendar(1), shown = false)
        val restored = calendar(1).copy(id = 57)
        assertThat(isShown(restored, settings.calendarChoices)).isFalse()
    }

    @Test
    fun `a restored phone that gave an old id to another calendar hides the one chosen, not that one`() {
        val work = calendar(2).copy(name = "Work")
        val settings = choose(UserSettings(), work, shown = false)
        val personalNow = calendar(1).copy(id = 2, name = "Personal")
        val workNow = work.copy(id = 3)
        val restored = listOf(personalNow, workNow, calendar(1).copy(name = "Holidays"))
        assertThat(CalendarChoices.shown(restored, settings.calendarChoices)).containsExactly(1L, 2L)
        val filter = CalendarChoices.agendaFilter(settings, restored)
        assertThat(filter.hiddenCalendars).containsExactly(3L)
        // Chosen now, the calendar with the old id has a choice of its own, and Work keeps its.
        val both = choose(settings, personalNow, shown = false, restored)
        assertThat(CalendarChoices.shown(restored, both.calendarChoices)).containsExactly(1L)
        val back = choose(both, workNow, shown = true, restored)
        assertThat(CalendarChoices.shown(restored, back.calendarChoices)).containsExactly(1L, 3L)
        assertThat(back.calendarChoices).hasSize(2)
    }

    @Test
    fun `two calendars of one name in one account are chosen apart`() {
        val twins = listOf(calendar(1).copy(name = "Family"), calendar(2).copy(name = "Family"))
        val oneHidden = choose(UserSettings(), twins[0], shown = false, twins)
        assertThat(CalendarChoices.shown(twins, oneHidden.calendarChoices)).containsExactly(2L)
        val bothChosen = choose(oneHidden, twins[1], shown = true, twins)
        assertThat(CalendarChoices.shown(twins, bothChosen.calendarChoices)).containsExactly(2L)
        assertThat(bothChosen.calendarChoices).hasSize(2)
    }

    @Test
    fun `the same id in another account is another calendar`() {
        val choice = CalendarChoice(1, "com.google", "work@example.com", "Calendar 1", shown = false)
        assertThat(CalendarChoices.matched(listOf(calendar(1)), listOf(choice))).isEmpty()
    }

    @Test
    fun `a calendar the phone does not sync is never shown, even chosen before`() {
        val listedOnly = calendar(2, synced = false)
        val settings = choose(UserSettings(), listedOnly.copy(syncsEvents = true), shown = true)
        assertThat(isShown(listedOnly, settings.calendarChoices)).isFalse()
    }

    @Test
    fun `the calendars' standing counts only the ones the phone syncs`() {
        assertThat(CalendarChoices.standing(emptyList(), emptyList())).isEqualTo(CalendarStanding.NONE)
        assertThat(CalendarChoices.standing(listOf(calendar(1, synced = false)), emptyList()))
            .isEqualTo(CalendarStanding.NONE)
        val hidden = choose(UserSettings(), calendar(1), shown = false).calendarChoices
        // A colleague's calendar, listed by the account and visible, does not make the agenda "shown".
        assertThat(CalendarChoices.standing(listOf(calendar(1), calendar(2, synced = false)), hidden))
            .isEqualTo(CalendarStanding.ALL_HIDDEN)
        assertThat(CalendarChoices.standing(listOf(calendar(1), calendar(2)), hidden))
            .isEqualTo(CalendarStanding.SOME_SHOWN)
    }

    @Test
    fun `the agenda's filter follows the choices of the calendars the phone has`() {
        val calendars = listOf(calendar(1), calendar(2, visible = false), calendar(3))
        var settings = UserSettings(showDeclined = true, showAllDay = false)
        settings = choose(settings, calendars[0], shown = false)
        settings = choose(settings, calendars[1], shown = true)
        val filter = CalendarChoices.agendaFilter(settings, calendars)
        assertThat(filter.hiddenCalendars).containsExactly(1L)
        assertThat(filter.shownCalendars).containsExactly(2L)
        assertThat(filter.showDeclined).isTrue()
        assertThat(filter.showAllDay).isFalse()
    }

    @Test
    fun `hiding a calendar takes its events off the agenda at once`() {
        val calendars = listOf(calendar(1), calendar(2))
        val events = arrayOf(
            timed(1, "2026-10-07T10:00", "2026-10-07T11:00", calendarId = 1),
            timed(2, "2026-10-07T12:00", "2026-10-07T13:00", calendarId = 2),
        )
        val settings = choose(UserSettings(), calendars[1], shown = false)
        val result = agenda(
            *events,
            now = at("2026-10-07T09:00"),
            calendars = calendars,
            filter = CalendarChoices.agendaFilter(settings, calendars),
        )
        assertThat(result.day("2026-10-07").timed.map { it.event.calendarId }).containsExactly(1L)
    }
}
