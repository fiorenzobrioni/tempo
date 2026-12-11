package com.callbackdev.tempo.feature.month

import android.Manifest
import android.app.Application
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.CalendarContract
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.calendar.CalendarChanges
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.core.calendar.CalendarSource
import com.callbackdev.tempo.core.data.settings.SettingsRepository
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.domain.today.EventKey
import com.callbackdev.tempo.core.domain.today.NewEvent
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.testing.FakeCalendarProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The event written in Tempo's field, opened by the new-event button's long touch on the chosen
 * day, glows on the month when the field's sheet goes (PLANNING.md §11 step 12.3): the page's own
 * route and view model,
 * over a provider of the test's own. The sheet is `:app`'s; its window is see-through, so its
 * coming and going is this page paused and resumed under it, which is what the test does.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class MonthWriteEventTest {
    @get:Rule val folder = TemporaryFolder()

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /** Unconfined: it is told each state as it is set, however soon the next replaces it. */
    private val watching = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val store = ViewModelStore()

    // As the provider keeps it: to the millisecond.
    private val now = Instant.now().truncatedTo(ChronoUnit.MILLIS)

    /** On the page before the reader writes: something an hour ago, which is no news. */
    private val before = event(7001, now.minus(Duration.ofHours(1)))

    /** What the reader saves from the sheet. */
    private val written = event(7002, now.plus(Duration.ofHours(1)))

    @Before
    fun setUp() {
        Robolectric.setupContentProvider(FakeCalendarProvider::class.java, CalendarContract.AUTHORITY)
        FakeCalendarProvider.reset()
        FakeCalendarProvider.calendars = MonthSample.calendars
        FakeCalendarProvider.instances = listOf(before)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        // A calendar app takes a new event: the button is drawn only then.
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.insert(now), calendarApp)
    }

    @After
    fun tearDown() {
        watching.cancel()
        store.clear()
        scope.cancel()
    }

    @Test
    fun `the event written from the long touch glows once the sheet goes`() {
        val file = folder.newFile("settings.preferences_pb").also { it.delete() }
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
        val factory = viewModelFactory {
            initializer { MonthViewModel(app, settings, CalendarSource(app), CalendarChanges(app)) }
        }
        val model = ViewModelProvider(store, factory)[MonthViewModel::class.java]
        // Every reveal the state says, in order, however soon the page takes it back.
        val reveals = CopyOnWriteArrayList<NewEvent>()
        watching.launch { model.state.collect { state -> state?.reveal?.let(reveals::add) } }
        val opened = mutableListOf<LocalDate>()
        compose.setContent {
            TempoTheme {
                MonthRoute(onBack = {}, onOpenSettings = {}, onWriteEvent = { opened += it }, viewModel = model)
            }
        }
        compose.waitUntil(TIMEOUT) { compose.onAllNodesWithTag(MonthTags.NEW_EVENT).fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithTag(MonthTags.NEW_EVENT).performTouchInput { longClick() }
        // The chosen day: today, where the page opens.
        assertThat(opened).containsExactly(LocalDate.now(ZoneId.systemDefault()))
        // The sheet over the page, the event saved from it meanwhile.
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        FakeCalendarProvider.instances = listOf(before, written)
        compose.waitForIdle()
        assertThat(reveals).isEmpty()

        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitUntil(TIMEOUT) {
            compose.waitForIdle()
            reveals.isNotEmpty()
        }
        val zone = ZoneId.systemDefault()
        assertThat(
            reveals.distinct(),
        ).containsExactly(NewEvent(EventKey.of(written), written.begin.atZone(zone).toLocalDate()))
    }

    private fun event(id: Long, begin: Instant) = EventInstance(
        eventId = id,
        calendarId = MonthSample.work.id,
        title = "Event $id",
        location = null,
        begin = begin,
        end = begin.plus(Duration.ofMinutes(30)),
        allDay = false,
        color = null,
    )

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
