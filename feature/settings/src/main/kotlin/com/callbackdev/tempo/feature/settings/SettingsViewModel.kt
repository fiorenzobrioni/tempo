package com.callbackdev.tempo.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.tempo.core.calendar.CalendarChanges
import com.callbackdev.tempo.core.calendar.CalendarSource
import com.callbackdev.tempo.core.calendar.ClockApp
import com.callbackdev.tempo.core.data.settings.SettingsRepository
import com.callbackdev.tempo.core.data.widget.HomeScreenWidgets
import com.callbackdev.tempo.core.data.widget.TempoWidget
import com.callbackdev.tempo.core.domain.calendar.AccountCalendars
import com.callbackdev.tempo.core.domain.calendar.CalendarChoices
import com.callbackdev.tempo.core.domain.calendar.CalendarGroups
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The calendars section: the phone's calendars by account, or why there is no list. */
sealed interface CalendarsState {
    /**
     * @property all every calendar the phone lists, those it does not sync too: what the reader's
     *   choices are matched against, here as on the agenda (`CalendarChoices.matched`).
     */
    data class Listed(
        val accounts: List<AccountCalendars>,
        val all: List<CalendarInfo> = accounts.flatMap { it.calendars },
    ) : CalendarsState

    data object NoPermission : CalendarsState
}

/**
 * What Settings shows. [calendars] is null until the first read: the section waits for it.
 *
 * @property hasClockApp whether the phone has a clock app for Today's time to open: without one
 *   the switch for that touch would switch nothing, and is not drawn.
 */
data class SettingsUiState(
    val settings: UserSettings,
    val calendars: CalendarsState?,
    val version: String,
    val widgets: WidgetsInfo = WidgetsInfo(),
    val hasClockApp: Boolean = true,
)

/** Whether the launcher places a widget on request (Android's pin request). */
data class WidgetsInfo(val canPin: Boolean = false)

/**
 * Settings (PLANNING.md §11 Phase 2). The settings come from DataStore, the calendars from the
 * provider, read again when the calendar changes while the page is open, and when the reader
 * comes back to it (the permission may have changed in the system's settings meanwhile).
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: SettingsRepository,
    private val source: CalendarSource,
    changes: CalendarChanges,
    private val widgets: HomeScreenWidgets,
) : ViewModel() {
    private val version: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    private val rereads = MutableStateFlow(0)

    private val calendars: Flow<CalendarsState?> = merge(rereads.map { }, changes.flow(restarts = rereads)).map {
        source.readCalendars()?.let { CalendarsState.Listed(CalendarGroups.of(it), all = it) }
            ?: CalendarsState.NoPermission
    }

    val state: StateFlow<SettingsUiState?> =
        combine(repository.settings, merge(flowOf(null), calendars)) { settings, calendars ->
            SettingsUiState(
                settings = settings,
                calendars = calendars,
                version = version,
                widgets = WidgetsInfo(canPin = widgets.canPin()),
                hasClockApp = ClockApp.packageName(context) != null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    fun setCalendarShown(calendar: CalendarInfo, shown: Boolean) {
        val calendars = (state.value?.calendars as? CalendarsState.Listed)?.all ?: listOf(calendar)
        update { CalendarChoices.choose(it, calendar, shown, calendars) }
    }

    /** The launcher shows its own dialog; the reader decides there. */
    fun pinWidget(widget: TempoWidget) {
        widgets.pin(widget)
    }

    /** Reads the calendars again: back on the page, or after the permission's question. */
    fun rereadCalendars() {
        rereads.value++
    }

    /** The permission was asked: remembered, so a later refusal can be told apart (§15), and the list read again. */
    fun onPermissionAnswered() {
        viewModelScope.launch {
            repository.update { it.copy(askedCalendarPermission = true) }
            rereadCalendars()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
