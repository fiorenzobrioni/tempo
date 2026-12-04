package com.callbackdev.tempo.feature.fromtext

import android.Manifest
import android.app.Application
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.CalendarContract
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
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
import com.callbackdev.tempo.core.domain.text.DraftDay
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.model.CalendarChoice
import com.callbackdev.tempo.core.model.DraftNote
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.feature.fromtext.FromTextUiState.Done
import com.callbackdev.tempo.feature.fromtext.FromTextUiState.NoDate
import com.callbackdev.tempo.feature.fromtext.FromTextUiState.Proposal
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

/**
 * The sheet's view model with everything real under it but the phone: the domain's reader, the
 * calendar's source and observer over a provider of the test's own, the settings in their file.
 * Time is real here (the reads run on their own threads, the observer's burst is waited for), and
 * each test waits for the state it expects.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class FromTextViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val s = FromTextSample
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
    private val store = ViewModelStore()
    private lateinit var settings: SettingsRepository
    private var made = 0

    @Before
    fun setUp() {
        // The view model's scope is the main thread's, and the test stands on it waiting.
        Dispatchers.setMain(Dispatchers.Unconfined)
        Robolectric.setupContentProvider(FakeCalendarProvider::class.java, CalendarContract.AUTHORITY)
        FakeCalendarProvider.reset()
        FakeCalendarProvider.calendars = s.calendars
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        val file = folder.newFile("settings.preferences_pb").also { it.delete() }
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
    }

    @After
    fun tearDown() {
        store.clear()
        scope.cancel()
        Dispatchers.resetMain()
    }

    /** A view model at the sample's moment, its state collected as a sheet on screen collects it. */
    private fun viewModel(saved: SavedStateHandle = SavedStateHandle()): FromTextViewModel {
        val factory = viewModelFactory {
            initializer { FromTextViewModel(app, settings, CalendarSource(app), CalendarChanges(app), saved) }
        }
        return ViewModelProvider(store, factory)["sheet ${made++}", FromTextViewModel::class.java].also { model ->
            model.clock = Clock.fixed(s.now.toInstant(), s.zone)
            scope.launch { model.state.collect { } }
        }
    }

    private fun started(text: String = s.BOOKING, subject: String? = null): FromTextViewModel =
        viewModel().also { it.start(text, subject, NumericDateOrder.DAY_MONTH) }

    private fun FromTextViewModel.proposal(what: (Proposal) -> Boolean = { it.day != null }): Proposal =
        runBlocking { withTimeout(WAIT_MILLIS) { state.filterIsInstance<Proposal>().first(what) } }

    private fun FromTextViewModel.noDate(what: (NoDate) -> Boolean = { true }): NoDate =
        runBlocking { withTimeout(WAIT_MILLIS) { state.filterIsInstance<NoDate>().first(what) } }

    private fun allowCalendarApp() {
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.insert(s.now.toInstant()), calendarApp)
    }

    @Test
    fun `nothing is drawn until the text is read, then the proposal with its day`() {
        val model = viewModel()
        assertThat(model.state.value).isNull()
        model.start(s.BOOKING, null, NumericDateOrder.DAY_MONTH)
        val state = model.proposal()
        assertThat(state.text).isEqualTo(s.BOOKING)
        assertThat(state.draft.title?.value).isEqualTo("Cardiology visit")
        assertThat(state.date).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(state.draft.start?.value).isEqualTo(LocalTime.of(10, 30))
        assertThat(state.today).isEqualTo(LocalDate.of(2026, 12, 3))
        assertThat(state.zone).isEqualTo(s.zone)
        assertThat(state.day).isEqualTo(DraftDay.Free())
        assertThat(state.dayUnknown).isFalse()
        assertThat(state.attach).isTrue()
        // One read, of the window the agenda asks for that one date: the day before and the day
        // after with it, where an all-day event of the date is stored in another zone's day.
        assertThat(FakeCalendarProvider.windows).containsExactly(
            s.at("2026-12-11T00:00").toInstant().toEpochMilli() to s.at("2026-12-14T00:00").toInstant().toEpochMilli(),
        )
    }

    @Test
    fun `the day is weighed against what the calendar holds`() {
        FakeCalendarProvider.instances = listOf(s.breakfast, s.meeting, s.lunch)
        val day = started().proposal().day
        assertThat(day).isInstanceOf(DraftDay.Overlaps::class.java)
        assertThat((day as DraftDay.Overlaps).first.title).isEqualTo("Meeting")
    }

    @Test
    fun `a calendar the reader hid is not counted`() {
        runBlocking {
            settings.update {
                it.copy(
                    calendarChoices = listOf(
                        CalendarChoice(s.work.id, s.work.accountType, s.work.accountName, s.work.name, shown = false),
                    ),
                )
            }
        }
        FakeCalendarProvider.instances = listOf(s.meeting)
        assertThat(started().proposal().day).isEqualTo(DraftDay.Free())
    }

    @Test
    fun `a corrected time weighs the same read again, with no new query`() {
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        assertThat(model.proposal().day).isInstanceOf(DraftDay.Overlaps::class.java)
        model.setStart(LocalTime.of(15, 0))
        val state = model.proposal { it.draft.start?.value == LocalTime.of(15, 0) }
        assertThat(state.day).isInstanceOf(DraftDay.Fits::class.java)
        model.setEnd(LocalTime.of(16, 30))
        model.setWholeDay(true)
        assertThat(model.proposal { it.draft.allDay }.day).isInstanceOf(DraftDay.Holds::class.java)
        assertThat(FakeCalendarProvider.windows).hasSize(1)
    }

    @Test
    fun `a corrected date is read from the calendar, and the other day's read is not shown for it`() {
        FakeCalendarProvider.instances = listOf(s.meeting, s.timed(9, "2026-12-14T10:00", "2026-12-14T11:00", "Review"))
        val model = started()
        model.proposal()
        model.setDate(LocalDate.of(2026, 12, 14))
        val moved = model.proposal { it.date == LocalDate.of(2026, 12, 14) && it.day != null }
        assertThat((moved.day as DraftDay.Overlaps).first.title).isEqualTo("Review")
        assertThat(FakeCalendarProvider.windows).hasSize(2)
        // The date read stays a touch away.
        assertThat(moved.draft.alternatives.map { it.value }).containsExactly(LocalDate.of(2026, 12, 12))
        model.chooseAlternative(0)
        val back = model.proposal { it.date == LocalDate.of(2026, 12, 12) && it.day != null }
        assertThat((back.day as DraftDay.Overlaps).first.title).isEqualTo("Meeting")
    }

    @Test
    fun `the calendar changing while the sheet is up changes the day`() {
        val model = started()
        assertThat(model.proposal().day).isEqualTo(DraftDay.Free())
        FakeCalendarProvider.instances = listOf(s.meeting)
        app.contentResolver.notifyChange(CalendarContract.Events.CONTENT_URI, null)
        assertThat(model.proposal { it.day is DraftDay.Overlaps }.day).isNotNull()
    }

    @Test
    fun `the calendar is watched while the sheet is up, and not once it is gone`() {
        started().proposal()
        assertThat(observers()).hasSize(1)
        store.clear()
        assertThat(observers()).isEmpty()
    }

    @Test
    fun `without the permission the proposal stands, and the day is unknown until it is granted`() {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        val state = model.proposal { it.dayUnknown }
        assertThat(state.day).isNull()
        assertThat(state.draft.title?.value).isEqualTo("Cardiology visit")
        assertThat(FakeCalendarProvider.windows).isEmpty()
        assertThat(observers()).isEmpty()
        // Granted in the system's settings, and back on the sheet.
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        model.reread()
        assertThat(model.proposal().dayUnknown).isFalse()
        assertThat(observers()).hasSize(1)
    }

    @Test
    fun `the door is there when an app takes a new event, looked for again at each return`() {
        val model = started()
        assertThat(model.proposal().canOpen).isFalse()
        allowCalendarApp()
        model.reread()
        val state = model.proposal { it.canOpen }
        assertThat(state.filled?.title).isEqualTo("Cardiology visit")
        assertThat(state.filled?.description).isEqualTo(s.BOOKING)
    }

    @Test
    fun `the switch is remembered, and the message stays out of the event`() {
        val model = started()
        model.proposal()
        model.setAttach(false)
        val state = model.proposal { !it.attach }
        assertThat(state.filled?.description).isNull()
        assertThat(runBlocking { settings.settings.first() }.attachMessage).isFalse()
        // The next text finds it as it was left.
        assertThat(started(s.DINNER).proposal().attach).isFalse()
    }

    @Test
    fun `no date is a state of its own, with no read of any day, until the reader says one`() {
        val model = started(s.TIME_ONLY)
        val asked = model.noDate()
        assertThat(asked.draft.start?.value).isEqualTo(LocalTime.of(10, 30))
        assertThat(asked.draft.date).isNull()
        assertThat(FakeCalendarProvider.windows).isEmpty()
        model.setDate(LocalDate.of(2026, 12, 4))
        val state = model.proposal()
        assertThat(state.date).isEqualTo(LocalDate.of(2026, 12, 4))
        assertThat(state.day).isEqualTo(DraftDay.Free())
        // «Not this» on the date: asked again, never guessed.
        model.drop(DraftPart.DATE)
        assertThat(model.noDate().draft.date).isNull()
    }

    @Test
    fun `a text with nothing in it still has a sheet`() {
        val state = started("   ").noDate()
        assertThat(state.count).isEqualTo(1)
        assertThat(state.draft.title).isNull()
        assertThat(state.cut).isFalse()
    }

    @Test
    fun `the reader's corrections are kept as they are made`() {
        val model = started()
        model.proposal()
        model.setTitle("Cardiologist")
        model.setPlace("Via Verdi 9")
        model.drop(DraftPart.START)
        val state = model.proposal { it.draft.allDay }
        assertThat(state.draft.title?.value).isEqualTo("Cardiologist")
        assertThat(state.draft.place?.value).isEqualTo("Via Verdi 9")
        assertThat(state.filled?.allDay).isTrue()
        assertThat(state.filled?.title).isEqualTo("Cardiologist")
    }

    @Test
    fun `each appointment of a text keeps its own corrections`() {
        val model = started(s.TWO_VISITS)
        val first = model.proposal()
        assertThat(first.count).isEqualTo(2)
        assertThat(first.which).isEqualTo(0)
        model.show(1)
        val second = model.proposal { it.which == 1 && it.day != null }
        assertThat(second.date).isEqualTo(LocalDate.of(2027, 1, 22))
        assertThat(second.draft.title?.value).isEqualTo("Check-up")
        model.setTitle("Second visit")
        // Past the last there is nothing: the last stays.
        model.show(7)
        assertThat(model.proposal { it.draft.title?.value == "Second visit" }.which).isEqualTo(1)
        model.show(0)
        assertThat(model.proposal { it.which == 0 }.draft.title?.value).isEqualTo("First visit")
        model.show(1)
        assertThat(model.proposal { it.which == 1 }.draft.title?.value).isEqualTo("Second visit")
    }

    @Test
    fun `a sheet drawn again is given its text again, and keeps what it has`() {
        val model = started()
        model.proposal()
        model.setTitle("Mine")
        model.start(s.BOOKING, null, NumericDateOrder.DAY_MONTH)
        model.start(s.DINNER, null, NumericDateOrder.DAY_MONTH)
        val state = model.proposal { it.draft.title?.value == "Mine" }
        assertThat(state.text).isEqualTo(s.BOOKING)
    }

    @Test
    fun `another text read in its place takes the corrections with it`() {
        val model = started()
        model.proposal()
        model.setTitle("Mine")
        model.read(s.DINNER, null, NumericDateOrder.DAY_MONTH)
        val state = model.proposal { it.text == s.DINNER }
        assertThat(state.draft.title?.value).isEqualTo("Dinner with Marco")
        assertThat(state.which).isEqualTo(0)
    }

    @Test
    fun `figures alone are read in the order the reader's language writes them`() {
        val model = viewModel()
        model.start(s.TWO_READINGS, null, NumericDateOrder.MONTH_DAY)
        assertThat(model.proposal().date).isEqualTo(LocalDate.of(2027, 3, 4))
    }

    @Test
    fun `back after the process was put away, the text is read again as it was`() {
        val saved = SavedStateHandle()
        viewModel(saved).apply {
            start(s.TWO_READINGS, "Planning", NumericDateOrder.MONTH_DAY)
            proposal()
        }
        assertThat(saved.get<String>("text")).isEqualTo(s.TWO_READINGS)
        assertThat(saved.get<String>("subject")).isEqualTo("Planning")
        assertThat(saved.get<String>("order")).isEqualTo("MONTH_DAY")

        val restored = SavedStateHandle(mapOf("text" to s.BOOKING, "subject" to null, "order" to "DAY_MONTH"))
        val model = viewModel(restored)
        // The door that brought the text gives it again: the sheet has it already.
        model.start(s.DINNER, null, NumericDateOrder.DAY_MONTH)
        val state = model.proposal()
        assertThat(state.text).isEqualTo(s.BOOKING)
        assertThat(state.draft.title?.value).isEqualTo("Cardiology visit")
        assertThat(state.date).isEqualTo(LocalDate.of(2026, 12, 12))
    }

    @Test
    fun `a text too long for the saved state is not kept there`() {
        val saved = SavedStateHandle()
        val long = s.BOOKING + " " + "x".repeat(50_000)
        val model = viewModel(saved).apply { start(long, null, NumericDateOrder.DAY_MONTH) }
        assertThat(model.proposal().text).isEqualTo(long)
        assertThat(saved.get<String>("text")).isNull()
    }

    @Test
    fun `leaving for the calendar app reads the dates around the event, and says nothing yet`() {
        val model = started()
        model.proposal()
        model.leave()
        // From the day before today to a month past the event, widened as every read of dates is.
        assertThat(FakeCalendarProvider.windows.last()).isEqualTo(
            s.at("2026-12-01T00:00").toInstant().toEpochMilli() to s.at("2027-01-14T00:00").toInstant().toEpochMilli(),
        )
        assertThat(model.state.value).isInstanceOf(Proposal::class.java)
    }

    @Test
    fun `a date years ahead is read with its own month and today's, never the years between`() {
        val model = started()
        model.proposal()
        model.setDate(LocalDate.of(2030, 12, 31))
        model.proposal { it.date.year == 2030 && it.day != null }
        val asked = FakeCalendarProvider.windows.size
        model.leave()
        assertThat(FakeCalendarProvider.windows.drop(asked)).containsExactly(
            s.at("2026-12-01T00:00").toInstant().toEpochMilli() to s.at("2027-01-05T00:00").toInstant().toEpochMilli(),
            s.at("2030-12-29T00:00").toInstant().toEpochMilli() to s.at("2031-02-02T00:00").toInstant().toEpochMilli(),
        ).inOrder()
        // Saved on its date, four years from now: found there.
        FakeCalendarProvider.instances = listOf(s.timed(40, "2030-12-31T10:30", "2030-12-31T11:30", "Deadline"))
        model.reread()
        assertThat(model.done().event.eventId).isEqualTo(40)
    }

    @Test
    fun `a date that has passed is said so, and its day is not read from the calendar`() {
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        model.proposal()
        val asked = FakeCalendarProvider.windows.size
        model.setDate(LocalDate.of(2026, 11, 20))
        val state = model.proposal { it.date == LocalDate.of(2026, 11, 20) }
        assertThat(state.notes).contains(DraftNote.Past)
        assertThat(state.day).isNull()
        assertThat(state.dayUnknown).isFalse()
        // Back on a date to come, the calendar is asked again: once, for that date alone.
        model.setDate(LocalDate.of(2026, 12, 12))
        assertThat(model.proposal { it.day != null }.day).isInstanceOf(DraftDay.Overlaps::class.java)
        assertThat(FakeCalendarProvider.windows).hasSize(asked + 1)
    }

    @Test
    fun `a calendar app that does not open after all is said, until the reader comes back`() {
        allowCalendarApp()
        val model = started()
        model.proposal { it.canOpen }
        model.leave()
        model.notOpened()
        assertThat(model.proposal { !it.canOpen }.draft.title?.value).isEqualTo("Cardiology visit")
        // Nothing was handed over: an event that appears meanwhile is not taken for it.
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        model.reread()
        val state = model.proposal { it.canOpen && it.day is DraftDay.Overlaps }
        assertThat(state.filled).isNotNull()
    }

    @Test
    fun `back with the event saved, the sheet says done with what the calendar holds`() {
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(s.meeting, s.savedVisit)
        model.reread()
        val done = model.done()
        // As saved: the title and the end are the editor's, not the proposal's.
        assertThat(done.event.eventId).isEqualTo(s.savedVisit.eventId)
        assertThat(done.event.title).isEqualTo("Cardiologist")
        assertThat(done.event.end).isEqualTo(s.at("2026-12-12T11:15").toInstant())
        assertThat(done.which).isEqualTo(0)
        assertThat(done.left).isEqualTo(0)
        assertThat(done.next).isNull()
        // No app here opens an event's page.
        assertThat(done.canView).isFalse()
    }

    @Test
    fun `done says whether an app opens the event's page`() {
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.view(s.savedVisit), calendarApp)
        val model = started()
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        model.reread()
        assertThat(model.done().canView).isTrue()
    }

    @Test
    fun `an event saved in a calendar hidden on Today is found all the same`() {
        runBlocking {
            settings.update {
                it.copy(
                    calendarChoices = listOf(
                        CalendarChoice(s.work.id, s.work.accountType, s.work.accountName, s.work.name, shown = false),
                    ),
                )
            }
        }
        val model = started()
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        model.reread()
        assertThat(model.done().event.calendarId).isEqualTo(s.work.id)
    }

    @Test
    fun `saved a moment after the return, the calendar's change brings done`() {
        val model = started()
        model.proposal()
        model.leave()
        reads(2) { model.reread() }
        assertThat(model.state.value).isInstanceOf(Proposal::class.java)
        // The calendar app writes the provider a moment after its page closes.
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        changed()
        assertThat(model.done().event.title).isEqualTo("Cardiologist")
    }

    @Test
    fun `back with nothing saved, the proposal stands as the reader left it`() {
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        model.proposal()
        model.setTitle("Mine")
        model.leave()
        reads(2) { model.reread() }
        val state = model.state.value as Proposal
        assertThat(state.draft.title?.value).isEqualTo("Mine")
        assertThat(state.day).isInstanceOf(DraftDay.Overlaps::class.java)
    }

    @Test
    fun `an event that was there and moved meanwhile is not taken for the one saved`() {
        FakeCalendarProvider.instances = listOf(s.meeting)
        val model = started()
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(s.timed(2, "2026-12-12T14:00", "2026-12-12T15:30", "Meeting", s.work))
        reads(2) { model.reread() }
        assertThat(model.state.value).isInstanceOf(Proposal::class.java)
    }

    @Test
    fun `a minute after the return the look is over, and an event that comes later is not the one`() {
        val model = started()
        model.proposal()
        model.leave()
        reads(2) { model.reread() }
        model.clock = Clock.fixed(s.now.toInstant().plusSeconds(61), s.zone)
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        val asked = FakeCalendarProvider.windows.size
        changed()
        // The day is read again, as at any change, and the proposal now overlaps that event; the
        // dates around it are not read, and nothing says done.
        assertThat(model.proposal { it.day is DraftDay.Overlaps }.draft.title?.value).isEqualTo("Cardiology visit")
        assertThat(FakeCalendarProvider.windows).hasSize(asked + 1)
    }

    @Test
    fun `a second return with nothing saved ends the look`() {
        val model = started()
        model.proposal()
        model.leave()
        reads(2) { model.reread() }
        reads(1) { model.reread() }
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        reads(1) { changed() }
        assertThat(model.state.value).isInstanceOf(Proposal::class.java)
    }

    @Test
    fun `the phone turned after the return is no second return, and the look goes on`() {
        val model = started()
        model.proposal()
        model.leave()
        reads(2) { model.reread() }
        // The sheet is drawn again, and is back: the same visit, and the dates are read once more.
        model.turning()
        reads(2) { model.reread() }
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        changed()
        assertThat(model.done().event.title).isEqualTo("Cardiologist")
    }

    @Test
    fun `the phone turned while the reader was away, the sheet drawn again is their return`() {
        val model = started()
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        model.turning()
        model.reread()
        assertThat(model.done().event.title).isEqualTo("Cardiologist")
    }

    @Test
    fun `of two appointments, done counts the one left, and each is found when it is saved`() {
        val first = s.timed(30, "2027-01-15T09:00", "2027-01-15T10:00", "First visit")
        val second = s.timed(31, "2027-01-22T09:00", "2027-01-22T09:30", "Check-up")
        val model = started(s.TWO_VISITS)
        model.proposal()
        model.leave()
        FakeCalendarProvider.instances = listOf(first)
        model.reread()
        val done = model.done()
        assertThat(done.event.eventId).isEqualTo(30)
        assertThat(done.count).isEqualTo(2)
        assertThat(done.left).isEqualTo(1)
        assertThat(done.next).isEqualTo(1)
        // «Propose it»: the other appointment, as it was read.
        model.show(1)
        assertThat(model.proposal { it.which == 1 && it.day != null }.draft.title?.value).isEqualTo("Check-up")
        model.leave()
        FakeCalendarProvider.instances = listOf(first, second)
        model.reread()
        val last = model.done { it.which == 1 }
        assertThat(last.event.eventId).isEqualTo(31)
        assertThat(last.left).isEqualTo(0)
        assertThat(last.next).isNull()
        // The first is in the calendar still, and the sheet still says so.
        model.show(0)
        assertThat(model.done { it.which == 0 }.event.eventId).isEqualTo(30)
    }

    @Test
    fun `without the permission nothing is read on the way out, and the proposal stands on the way back`() {
        shadowOf(app).denyPermissions(Manifest.permission.READ_CALENDAR)
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        val model = started()
        model.proposal { it.dayUnknown }
        model.leave()
        model.reread()
        assertThat(FakeCalendarProvider.windows).isEmpty()
        assertThat(model.proposal { it.dayUnknown }.draft.title?.value).isEqualTo("Cardiology visit")
    }

    @Test
    fun `another text read meanwhile forgets what was handed over`() {
        val model = started()
        model.proposal()
        model.leave()
        model.read(s.DINNER, null, NumericDateOrder.DAY_MONTH)
        model.proposal { it.text == s.DINNER && it.day != null }
        FakeCalendarProvider.instances = listOf(s.savedVisit)
        reads(1) { model.reread() }
        assertThat((model.state.value as Proposal).text).isEqualTo(s.DINNER)
    }

    private fun FromTextViewModel.done(what: (Done) -> Boolean = { true }): Done =
        runBlocking { withTimeout(WAIT_MILLIS) { state.filterIsInstance<Done>().first(what) } }

    /** «Open in calendar», up to where the calendar app's page would open. */
    private fun FromTextViewModel.leave() = runBlocking { leaving() }

    /** The calendar changed: the observer's burst is waited for by whoever waits for its read. */
    private fun changed() = app.contentResolver.notifyChange(CalendarContract.Events.CONTENT_URI, null)

    /** Does [what], and waits until the calendar has been asked [more] times more: the reads it leads to. */
    private fun reads(more: Int, what: () -> Unit) {
        val before = FakeCalendarProvider.windows.size
        what()
        runBlocking { withTimeout(WAIT_MILLIS) { while (FakeCalendarProvider.windows.size < before + more) delay(10) } }
    }

    private fun observers() = shadowOf(app.contentResolver).getContentObservers(CalendarContract.CONTENT_URI)

    private companion object {
        /** Long for a read of a few rows, short for a test that would otherwise hang. */
        const val WAIT_MILLIS = 10_000L
    }
}
