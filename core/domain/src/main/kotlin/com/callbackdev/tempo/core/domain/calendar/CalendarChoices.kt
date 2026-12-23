package com.callbackdev.tempo.core.domain.calendar

import com.callbackdev.tempo.core.domain.agenda.AgendaFilter
import com.callbackdev.tempo.core.model.CalendarChoice
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.UserSettings

/**
 * The reader's choices of calendars, matched to the calendars the phone has now (PLANNING.md §5).
 *
 * A choice finds its calendar within the same account, by three signs from the surest: its id and
 * its name; its name alone (a restored phone, where the ids are given out again and an old one may
 * now be another calendar's); its id alone (the same phone: a calendar renamed in its app is still
 * the same calendar). Each choice is one calendar's and each calendar has one at most, which is why
 * they are matched all together: two calendars of one name are chosen apart, and an id that moved
 * to another calendar takes no choice with it while the one it was made for is there. A choice
 * whose calendar is gone is kept: the account may come back.
 */
object CalendarChoices {
    /** The choice of each of [calendars], by its id; [calendars] are all the phone lists, synced or not. */
    fun matched(calendars: List<CalendarInfo>, choices: List<CalendarChoice>): Map<Long, CalendarChoice> {
        val matched = mutableMapOf<Long, CalendarChoice>()
        val left = choices.toMutableList()
        for (isTheChoiceOf in Signs) {
            for (calendar in calendars) {
                if (calendar.id in matched) continue
                val choice = left.firstOrNull { it.sameAccount(calendar) && it.isTheChoiceOf(calendar) } ?: continue
                matched[calendar.id] = choice
                left -= choice
            }
        }
        return matched
    }

    /** What tells a choice's calendar within its account, the surest first. */
    private val Signs: List<CalendarChoice.(CalendarInfo) -> Boolean> = listOf(
        { it.id == calendarId && it.name == name },
        { it.name == name },
        { it.id == calendarId },
    )

    /**
     * The calendars the phone keeps events of (`SYNC_EVENTS`). An account lists all its calendars
     * in the provider, the ones not synced here too (a colleague's, a country's holidays ticked
     * off in the account's sync settings); the calendar apps list only these, and so does Tempo.
     */
    fun onPhone(calendars: List<CalendarInfo>): List<CalendarInfo> = calendars.filter { it.syncsEvents }

    /**
     * What the agenda's place says about the calendars before any event: none on the phone, all
     * of them hidden, or some shown. One rule for Today, the month and the widgets.
     */
    fun standing(calendars: List<CalendarInfo>, choices: List<CalendarChoice>): CalendarStanding = when {
        onPhone(calendars).isEmpty() -> CalendarStanding.NONE
        shown(calendars, choices).isEmpty() -> CalendarStanding.ALL_HIDDEN
        else -> CalendarStanding.SOME_SHOWN
    }

    /**
     * The ids of the calendars shown, of all the phone lists: by the reader's word, or by the
     * calendar app's when the reader said nothing; never one the phone does not sync.
     */
    fun shown(calendars: List<CalendarInfo>, choices: List<CalendarChoice>): Set<Long> {
        val matched = matched(calendars, choices)
        return onPhone(calendars).filter { matched[it.id]?.shown ?: it.visibleInProvider }.map { it.id }.toSet()
    }

    /** [settings] with [calendar], one of [calendars], shown or hidden: its old choice replaced, never doubled. */
    fun choose(
        settings: UserSettings,
        calendar: CalendarInfo,
        shown: Boolean,
        calendars: List<CalendarInfo>,
    ): UserSettings {
        val old = matched(calendars, settings.calendarChoices)[calendar.id]
        val new = CalendarChoice(calendar.id, calendar.accountType, calendar.accountName, calendar.name, shown)
        return settings.copy(calendarChoices = settings.calendarChoices.filterNot { it == old } + new)
    }

    /** What the agenda shows, from the settings and the calendars the phone has now. */
    fun agendaFilter(settings: UserSettings, calendars: List<CalendarInfo>): AgendaFilter {
        val (shown, hidden) = matched(calendars, settings.calendarChoices).entries.partition { it.value.shown }
        return AgendaFilter(
            shownCalendars = shown.map { it.key }.toSet(),
            hiddenCalendars = hidden.map { it.key }.toSet(),
            showDeclined = settings.showDeclined,
            showAllDay = settings.showAllDay,
        )
    }

    private fun CalendarChoice.sameAccount(calendar: CalendarInfo) =
        accountType == calendar.accountType && accountName == calendar.accountName
}

/** Whether the phone has calendars for the agenda, and whether the reader shows any of them. */
enum class CalendarStanding {
    NONE,
    ALL_HIDDEN,
    SOME_SHOWN,
}
