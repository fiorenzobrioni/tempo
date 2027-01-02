package com.callbackdev.tempo

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.feature.fromtext.FromTextTags
import com.callbackdev.tempo.feature.fromtext.FromTextUiState
import com.callbackdev.tempo.feature.fromtext.FromTextViewModel
import com.callbackdev.tempo.feature.fromtext.Written
import com.callbackdev.tempo.shell.Door
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId

/**
 * The doors a text comes in by, and the sheet's own field's, through the real Application and its graph: what the manifest
 * offers the phone, what each door gives the sheet, and what happens when there is no text.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class FromTextActivityTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val door = ComponentName(app, FromTextActivity::class.java)

    private val message = "Ci vediamo il 12/12 alle 10 in sede."

    private fun selected(text: CharSequence?) = Intent(Intent.ACTION_PROCESS_TEXT)
        .setComponent(door)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
        .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)

    private fun shared(text: CharSequence?, subject: String? = null) = Intent(Intent.ACTION_SEND)
        .setComponent(door)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
        .putExtra(Intent.EXTRA_SUBJECT, subject)

    /** The sheet's state once the text is read, as the sheet on screen is given it. */
    private fun ActivityScenario<FromTextActivity>.read(): FromTextUiState {
        lateinit var model: FromTextViewModel
        onActivity { model = ViewModelProvider(it)[FromTextViewModel::class.java] }
        // The read ends on the main thread, which the test stands on: it is let run.
        compose.waitUntil(TIMEOUT) {
            compose.waitForIdle()
            model.state.value != null
        }
        return checkNotNull(model.state.value)
    }

    private fun ActivityScenario<FromTextActivity>.finishing(): Boolean {
        var finishing = false
        onActivity { finishing = it.isFinishing }
        return finishing
    }

    /** As the manifest declares the door. */
    @Suppress("DEPRECATION") // The one with flags of its own type is not there under Robolectric.
    private fun declared(): ActivityInfo = app.packageManager.getActivityInfo(door, 0)

    private fun waitFor(tag: String) = compose.waitUntil(TIMEOUT) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun allowCalendarApp() {
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.insert(Instant.EPOCH), calendarApp)
    }

    private fun offered(intent: Intent): List<String> = app.packageManager
        .queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        .map { it.activityInfo.name }

    // What the manifest offers

    @Test
    fun `a selection of text and a share of text are both offered Tempo`() {
        val selection = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").setPackage(app.packageName)
        val share = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(app.packageName)
        assertThat(offered(selection)).containsExactly(FromTextActivity::class.java.name)
        assertThat(offered(share)).containsExactly(FromTextActivity::class.java.name)
    }

    @Test
    fun `a picture shared is not`() {
        val picture = Intent(Intent.ACTION_SEND).setType("image/png").setPackage(app.packageName)
        assertThat(offered(picture)).isEmpty()
    }

    @Test
    fun `the door is open to other apps, apart from Tempo's pages, and out of the recents`() {
        val info = declared()
        assertThat(info.exported).isTrue()
        assertThat(info.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS).isNotEqualTo(0)
        // An empty affinity in the manifest is none at all: never the task of Tempo's own pages.
        assertThat(info.taskAffinity).isNull()
        assertThat(info.theme).isEqualTo(R.style.Theme_Tempo_Sheet)
    }

    @Test
    fun `the menu says Create event`() {
        assertThat(app.getString(declared().labelRes)).isEqualTo("Create event")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the menu says Crea evento`() {
        assertThat(app.getString(declared().labelRes)).isEqualTo("Crea evento")
    }

    // What each door gives the sheet

    @Test
    fun `a selection gives the sheet its text`() {
        ActivityScenario.launch<FromTextActivity>(selected(message)).use { scenario ->
            val state = scenario.read()
            assertThat(state.text).isEqualTo(message)
            assertThat(state.draft.date?.value?.month).isEqualTo(Month.DECEMBER)
            assertThat(state.draft.date?.value?.dayOfMonth).isEqualTo(12)
            assertThat(state.draft.start?.value).isEqualTo(LocalTime.of(10, 0))
            // No subject comes with a selection: the title is the text's own.
            assertThat(state.draft.title?.value).isEqualTo("Ci vediamo in sede")
            waitFor(FromTextTags.TITLE)
            compose.onNodeWithTag(FromTextTags.MESSAGE).assert(hasText(message))
        }
    }

    @Test
    fun `a share gives the sheet its text, and the email's subject`() {
        ActivityScenario.launch<FromTextActivity>(shared(message, "Bilancio di fine anno")).use { scenario ->
            val state = scenario.read()
            assertThat(state.text).isEqualTo(message)
            assertThat(state.draft.title?.value).isEqualTo("Bilancio di fine anno")
            assertThat(state.draft.date?.value?.dayOfMonth).isEqualTo(12)
        }
    }

    @Test
    fun `a share with no subject is read as a selection is`() {
        ActivityScenario.launch<FromTextActivity>(shared(message)).use { scenario ->
            assertThat(scenario.read().draft.title?.value).isEqualTo("Ci vediamo in sede")
        }
    }

    @Test
    fun `the phone's region says which figure of a date is the day`() {
        ActivityScenario.launch<FromTextActivity>(selected("Dentist 3/4 at 5pm")).use { scenario ->
            val date = scenario.read().draft.date?.value
            assertThat(date?.month).isEqualTo(Month.APRIL)
            assertThat(date?.dayOfMonth).isEqualTo(3)
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
    fun `in the United States the month comes first`() {
        ActivityScenario.launch<FromTextActivity>(selected("Dentist 3/4 at 5pm")).use { scenario ->
            val date = scenario.read().draft.date?.value
            assertThat(date?.month).isEqualTo(Month.MARCH)
            assertThat(date?.dayOfMonth).isEqualTo(4)
        }
    }

    // The field's door (PLANNING.md §11 step 12.2)

    private fun written() = Intent(Door.ACTION_WRITE_EVENT).setComponent(door)

    @Test
    fun `Tempo's own action opens the sheet on its field, empty and focused`() {
        ActivityScenario.launch<FromTextActivity>(written()).use { scenario ->
            val state = scenario.read()
            assertThat(state.text).isEmpty()
            assertThat(state.written).isEqualTo(Written(day = null, attachable = false))
            waitFor(FromTextTags.FIELD)
            compose.onNodeWithTag(FromTextTags.FIELD).assertIsFocused()
            compose.onNodeWithTag(FromTextTags.MESSAGE).assertDoesNotExist()
        }
    }

    @Test
    fun `what is written in the field is read, and proposed under it`() {
        allowCalendarApp()
        ActivityScenario.launch<FromTextActivity>(written()).use {
            waitFor(FromTextTags.FIELD)
            compose.onNodeWithTag(FromTextTags.FIELD).performTextInput("Dinner with Marco on 12/12 at 8pm")
            waitFor(FromTextTags.START)
            compose.onNodeWithTag(FromTextTags.START).assert(hasText("20:00"))
            // The day of the week is the year's, and the clock here is the real one: the date alone is told.
            compose.onNodeWithTag(FromTextTags.DATE).assert(hasText("12 Dec", substring = true))
            compose.onNodeWithTag(FromTextTags.TITLE).assert(hasText("Dinner with Marco"))
            compose.onNodeWithTag(FromTextTags.OPEN).assertExists()
        }
    }

    @Test
    fun `from the month, the field opens with the month's day at hand`() {
        ActivityScenario.launch<FromTextActivity>(Door.writing(app, LocalDate.of(2027, 1, 15))).use { scenario ->
            assertThat(scenario.read().written).isEqualTo(Written(day = LocalDate.of(2027, 1, 15), attachable = false))
        }
    }

    @Test
    fun `a day that is no date opens the field with none`() {
        ActivityScenario.launch<FromTextActivity>(written().putExtra(Door.EXTRA_DAY, "15/01/2027")).use { scenario ->
            assertThat(scenario.read().written).isEqualTo(Written(day = null, attachable = false))
        }
    }

    @Test
    fun `no other app is offered the field's action`() {
        val write = Intent(Door.ACTION_WRITE_EVENT).setPackage(app.packageName)
        assertThat(offered(write)).isEmpty()
    }

    // No text

    @Test
    fun `a selection of nothing finishes at once, with nothing given back`() {
        ActivityScenario.launchActivityForResult<FromTextActivity>(selected("  ")).use { scenario ->
            assertThat(scenario.state).isEqualTo(Lifecycle.State.DESTROYED)
            assertThat(scenario.result.resultCode).isEqualTo(Activity.RESULT_CANCELED)
            assertThat(scenario.result.resultData).isNull()
        }
    }

    @Test
    fun `a share with no text finishes at once`() {
        ActivityScenario.launchActivityForResult<FromTextActivity>(shared(null)).use { scenario ->
            assertThat(scenario.state).isEqualTo(Lifecycle.State.DESTROYED)
            assertThat(scenario.result.resultCode).isEqualTo(Activity.RESULT_CANCELED)
        }
    }

    // The way out

    @Test
    fun `Open in calendar hands the event to the calendar app, and gives nothing back`() {
        allowCalendarApp()
        ActivityScenario.launchActivityForResult<FromTextActivity>(shared(message, "Bilancio di fine anno")).use {
            waitFor(FromTextTags.OPEN)
            compose.onNodeWithTag(FromTextTags.OPEN).performClick()
            // The dates around the event are read first, then the calendar app's page opens.
            compose.waitUntil(TIMEOUT) {
                compose.waitForIdle()
                shadowOf(app).peekNextStartedActivity() != null
            }
            val started = shadowOf(app).nextStartedActivity
            assertThat(started.action).isEqualTo(Intent.ACTION_INSERT)
            assertThat(started.data).isEqualTo(Events.CONTENT_URI)
            assertThat(started.getStringExtra(Events.TITLE)).isEqualTo("Bilancio di fine anno")
            // The message goes in the event's notes unless the reader says otherwise.
            assertThat(started.getStringExtra(Events.DESCRIPTION)).isEqualTo(message)
            assertThat(started.hasExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME)).isTrue()
            // The sheet stays under the calendar app, for the way back.
            assertThat(it.finishing()).isFalse()
        }
    }

    @Test
    fun `the calendar app's own form opens from the empty field, and the sheet goes`() {
        allowCalendarApp()
        ActivityScenario.launch<FromTextActivity>(Door.writing(app, LocalDate.of(2027, 1, 15))).use { scenario ->
            waitFor(FromTextTags.BLANK)
            compose.onNodeWithTag(FromTextTags.BLANK).performClick()
            compose.waitForIdle()
            val started = shadowOf(app).nextStartedActivity
            assertThat(started.action).isEqualTo(Intent.ACTION_INSERT)
            assertThat(started.hasExtra(Events.TITLE)).isFalse()
            val begin = Instant.ofEpochMilli(started.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0))
            assertThat(LocalDate.ofInstant(begin, ZoneId.systemDefault())).isEqualTo(LocalDate.of(2027, 1, 15))
            assertThat(scenario.finishing()).isTrue()
        }
    }

    @Test
    fun `a calendar app gone since the sheet looked is said, in place of a button that does nothing`() {
        allowCalendarApp()
        ActivityScenario.launch<FromTextActivity>(selected(message)).use {
            waitFor(FromTextTags.OPEN)
            // Removed while the sheet was up: starting its page now fails, as it does on a phone.
            shadowOf(app.packageManager)
                .removeResolveInfosForIntent(CalendarIntents.insert(Instant.EPOCH), "org.example.calendar")
            shadowOf(app).checkActivities(true)
            compose.onNodeWithTag(FromTextTags.OPEN).performClick()
            waitFor(FromTextTags.NO_APP)
            compose.onNodeWithTag(FromTextTags.OPEN).assertDoesNotExist()
            compose.onNodeWithTag(FromTextTags.CLOSE).assertExists()
            assertThat(it.finishing()).isFalse()
        }
    }

    @Test
    fun `Cancel closes the sheet and the activity with it`() {
        allowCalendarApp()
        ActivityScenario.launchActivityForResult<FromTextActivity>(selected(message)).use { scenario ->
            waitFor(FromTextTags.CANCEL)
            compose.onNodeWithTag(FromTextTags.CANCEL).performClick()
            // The sheet goes down first, then the activity under it.
            compose.waitUntil(TIMEOUT) {
                compose.waitForIdle()
                scenario.finishing()
            }
            assertThat(scenario.result.resultCode).isEqualTo(Activity.RESULT_CANCELED)
        }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
