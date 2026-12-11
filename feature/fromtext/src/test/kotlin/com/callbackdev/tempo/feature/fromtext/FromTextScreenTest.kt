package com.callbackdev.tempo.feature.fromtext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.model.ClockFormat
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import com.callbackdev.tempo.core.testing.assertAccessible
import com.callbackdev.tempo.core.testing.walkPage
import com.callbackdev.tempo.core.testing.writeScreenshot
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/** The sheet drawn from states (PLANNING.md §11 step 11.4: UI tests on states, not on a provider). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class FromTextScreenTest {
    @get:Rule val compose = createComposeRule()

    private val s = FromTextSample

    private fun draw(
        state: FromTextUiState = s.state(),
        actions: FromTextActions = FromTextActions(),
        dark: Boolean = false,
    ) {
        compose.setContent { TempoTheme(darkTheme = dark) { SheetFrame { FromTextContent(state, actions) } } }
    }

    private fun tag(tag: String) = compose.onNodeWithTag(tag)

    private fun description(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(text))

    @Test
    fun `the proposal, top to bottom`() {
        draw()
        compose.onNodeWithText("Create event").assertIsDisplayed()
        tag(FromTextTags.TITLE).assert(hasText("Cardiology visit"))
        tag(FromTextTags.DATE).assert(hasText("Sat, 12 Dec")).assert(description("Date: Saturday 12 December"))
        tag(FromTextTags.START).assert(hasText("10:30")).assert(description("Start: 10:30"))
        // No end in the text: the hour the calendar app is handed.
        tag(FromTextTags.END).assert(hasText("until 11:30")).assert(description("End: 11:30"))
        tag(FromTextTags.ALL_DAY).assertIsOff()
        tag(FromTextTags.PLACE).assert(hasText("San Luca Medical Centre, 3 Roma Street"))
        tag(FromTextTags.DAY).assertTextEquals("That day is free.")
        tag(FromTextTags.NOTES).assertDoesNotExist()
        tag(FromTextTags.ATTACH).assertIsOn()
        compose.onNodeWithText("It goes in the event’s notes, and wherever your calendar syncs.", substring = true)
            .assertIsDisplayed()
        tag(FromTextTags.MESSAGE).assert(hasText(s.BOOKING))
        tag(FromTextTags.CANCEL).assertHasClickAction()
        tag(FromTextTags.OPEN).assert(hasText("Open in calendar"))
        // Nothing to add: the text gave a time and a place.
        tag(FromTextTags.ADD_TIME).assertDoesNotExist()
        tag(FromTextTags.ADD_PLACE).assertDoesNotExist()
        tag(FromTextTags.WHICH).assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("from-text")
    }

    @Test
    fun `what was read is underlined where it stands, each part said for what it is`() {
        draw()
        tag(FromTextTags.part(DraftPart.TITLE)).assert(description("Title: CARDIOLOGY VISIT"))
        tag(FromTextTags.part(DraftPart.DATE)).assert(description("Date: 12/12/2026"))
        tag(FromTextTags.part(DraftPart.START)).assert(description("Start: 10:30"))
        tag(FromTextTags.part(DraftPart.PLACE)).assert(description("Place: San Luca Medical Centre, 3 Roma Street"))
        // The phone number and the booking number are in no field: they travel with the text.
        tag(FromTextTags.part(DraftPart.END)).assertDoesNotExist()
        tag(FromTextTags.part(DraftPart.LENGTH)).assertDoesNotExist()
    }

    @Test
    fun `a day with free time around the event says from when to when`() {
        draw(s.state(events = listOf(s.breakfast, s.lunch)))
        tag(FromTextTags.DAY).assertTextEquals("You’re free from 09:30 to 12:00.")
        compose.assertAccessible()
        compose.writeScreenshot("from-text-fits")
    }

    @Test
    fun `free time with nothing before it, or nothing after`() {
        draw(s.state(events = listOf(s.lunch)))
        tag(FromTextTags.DAY).assertTextEquals("You’re free until 12:00.")
    }

    @Test
    fun `free time after the day's last event`() {
        draw(s.state(events = listOf(s.breakfast)))
        tag(FromTextTags.DAY).assertTextEquals("You’re free from 09:30.")
    }

    @Test
    fun `a day whose events take no time is not called free`() {
        val match = s.timed(9, "2026-12-12T10:00", "2026-12-12T12:00", "Match on TV")
            .copy(availability = com.callbackdev.tempo.core.model.Availability.FREE)
        draw(s.state(events = listOf(match)))
        tag(FromTextTags.DAY).assertTextEquals("You’re free at that time.")
    }

    @Test
    fun `an overlap names the event and its times`() {
        draw(s.state(events = listOf(s.breakfast, s.meeting, s.lunch)))
        tag(FromTextTags.DAY).assertTextEquals("It overlaps Meeting, 10:00 – 11:30.")
        compose.assertAccessible()
        compose.writeScreenshot("from-text-overlaps")
    }

    @Test
    fun `an overlap with more than one counts the others`() {
        draw(s.state(events = listOf(s.meeting, s.call)))
        tag(FromTextTags.DAY).assertTextEquals("It overlaps Meeting, 10:00 – 11:30, and one more.")
    }

    @Test
    fun `an overlap with three`() {
        val third = s.timed(9, "2026-12-12T11:20", "2026-12-12T12:00", "Review")
        draw(s.state(events = listOf(s.meeting, s.call, third)))
        tag(FromTextTags.DAY).assertTextEquals("It overlaps Meeting, 10:00 – 11:30, and 2 more.")
    }

    @Test
    fun `the day's all-day events are said beside whatever the hour holds`() {
        draw(s.state(events = listOf(s.holidays)))
        tag(FromTextTags.DAY).assertTextEquals("That day is free. All day: Holidays.")
    }

    @Test
    fun `two all-day events are the first and one more`() {
        draw(s.state(events = listOf(s.holidays, s.birthday, s.meeting)))
        tag(FromTextTags.DAY).assert(hasText("It overlaps Meeting, 10:00 – 11:30. All day: ", substring = true))
        tag(FromTextTags.DAY).assert(hasText(" and one more.", substring = true))
    }

    @Test
    fun `a whole day is told what the day holds`() {
        draw(s.state(s.WHOLE_DAY, events = listOf(s.meeting, s.lunch)))
        tag(FromTextTags.ALL_DAY).assertIsOn()
        tag(FromTextTags.DAY).assertTextEquals("That day has 2 events, the first at 10:00.")
        // No time in the text: said, and a time offered.
        compose.onNodeWithText("I found no time: it’s the whole day.").assertIsDisplayed()
        tag(FromTextTags.ADD_TIME).assertHasClickAction()
        tag(FromTextTags.START).assertDoesNotExist()
        // The text names no place either.
        tag(FromTextTags.PLACE).assertDoesNotExist()
        tag(FromTextTags.ADD_PLACE).assertHasClickAction()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-whole-day")
    }

    @Test
    fun `a whole day with one event`() {
        draw(s.state(s.WHOLE_DAY, events = listOf(s.meeting)))
        tag(FromTextTags.DAY).assertTextEquals("That day has one event, at 10:00.")
    }

    @Test
    fun `without the permission the proposal is there, and the day's place says why it is not`() {
        draw(s.state(permission = false))
        tag(FromTextTags.DAY).assertTextEquals("Tempo can’t read your calendar, so it can’t show this day.")
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-no-permission")
    }

    @Test
    fun `a date that has passed is said, and nothing of what that day held`() {
        draw(s.state(s.GONE, events = listOf(s.meeting)))
        compose.onNodeWithText("This date has passed.").assertIsDisplayed()
        tag(FromTextTags.DAY).assertDoesNotExist()
        compose.writeScreenshot("from-text-past")
    }

    @Test
    fun `a weekday that is not the date's is said, and the other date offered`() {
        draw(s.state(s.WRONG_WEEKDAY))
        compose.onNodeWithText("The date is Saturday 12 December, not a Thursday.").assertIsDisplayed()
        tag(
            FromTextTags.alternative(0),
        ).assert(hasText("Or: Thu, 10 Dec")).assert(description("Or: Thursday 10 December"))
        compose.assertAccessible()
        compose.writeScreenshot("from-text-weekday")
    }

    @Test
    fun `an alternative is a touch`() {
        var chosen = -1
        draw(s.state(s.TWO_READINGS), FromTextActions(alternative = { chosen = it }))
        // Months away, in another year: the year is said.
        tag(FromTextTags.DATE).assert(hasText("Sat, 3 Apr 2027"))
        tag(FromTextTags.alternative(0)).assert(hasText("Or: Thu, 4 Mar 2027")).performClick()
        assertThat(chosen).isEqualTo(0)
    }

    @Test
    fun `a part of the day in place of an hour is said in the text's own words`() {
        draw(s.state(s.AFTERNOON))
        compose.onNodeWithText("“afternoon” is not an hour: it’s the whole day.").assertIsDisplayed()
        tag(FromTextTags.ALL_DAY).assertIsOn()
        compose.writeScreenshot("from-text-vague")
    }

    @Test
    fun `a time the clocks skip is said with the time they show instead`() {
        draw(s.state(s.CLOCKS_FORWARD))
        compose.onNodeWithText("The clocks go forward that night: there is no 02:30, it will be 03:30.")
            .assertIsDisplayed()
    }

    @Test
    fun `a text longer than what is read says so, and shows what was read`() {
        val long = s.BOOKING + " " + "The terms of the service follow. ".repeat(200)
        draw(s.state(long))
        compose.onNodeWithText("The text is long: I read only its start.").assertIsDisplayed()
        val shown = tag(FromTextTags.MESSAGE).fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        assertThat(shown).hasLength(4_000)
        assertThat(long).startsWith(shown)
    }

    @Test
    fun `no calendar app, no button, and the sheet says why`() {
        draw(s.state(canOpen = false))
        tag(FromTextTags.TITLE).assert(hasText("Cardiology visit"))
        tag(FromTextTags.DAY).assertTextEquals("That day is free.")
        tag(FromTextTags.NO_APP).assertTextEquals("No calendar app on this phone can create the event.")
        tag(FromTextTags.OPEN).assertDoesNotExist()
        tag(FromTextTags.CANCEL).assertDoesNotExist()
        // Nothing would carry the message anywhere.
        tag(FromTextTags.ATTACH).assertDoesNotExist()
        tag(FromTextTags.CLOSE).assertHasClickAction()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-no-calendar-app")
    }

    @Test
    fun `no date is said and asked, never guessed`() {
        var closed = false
        draw(s.state(s.NO_DATE), FromTextActions(close = { closed = true }))
        tag(FromTextTags.ASK).assertTextEquals("I couldn’t find a date in this text.")
        tag(FromTextTags.TITLE).assert(hasText("Call me when you can, thanks"))
        tag(FromTextTags.CHOOSE_DATE).assertHasClickAction()
        tag(FromTextTags.TODAY).assertDoesNotExist()
        tag(FromTextTags.DATE).assertDoesNotExist()
        tag(FromTextTags.OPEN).assertDoesNotExist()
        tag(FromTextTags.MESSAGE).assert(hasText(s.NO_DATE))
        compose.assertAccessible()
        compose.writeScreenshot("from-text-no-date")
        tag(FromTextTags.CLOSE).performClick()
        assertThat(closed).isTrue()
    }

    @Test
    fun `a time with no date asks the day, today and tomorrow a touch away`() {
        val picked = mutableListOf<LocalDate>()
        draw(s.state(s.TIME_ONLY), FromTextActions(date = { picked += it }))
        tag(FromTextTags.ASK).assertTextEquals("I found a time, 10:30, and no day.")
        tag(FromTextTags.part(DraftPart.START)).assert(description("Start: 10:30"))
        // The place was read all the same: in its field, and its words in the text lead there.
        tag(FromTextTags.PLACE).assert(hasText("room 4B", ignoreCase = true))
        tag(FromTextTags.part(DraftPart.PLACE)).performClick()
        tag(FromTextTags.CHANGE).performClick()
        tag(FromTextTags.PLACE).assertIsFocused()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-time-no-date")
        tag(FromTextTags.TODAY).performClick()
        tag(FromTextTags.TOMORROW).performClick()
        assertThat(picked).containsExactly(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 4)).inOrder()
    }

    @Test
    fun `choosing a date opens the calendar on today, and gives the date picked`() {
        val picked = mutableListOf<LocalDate>()
        draw(s.state(s.NO_DATE), FromTextActions(date = { picked += it }))
        tag(FromTextTags.CHOOSE_DATE).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        assertThat(picked).containsExactly(LocalDate.of(2026, 12, 3))
        tag(FromTextTags.PICKER_OK).assertDoesNotExist()
    }

    @Test
    fun `several appointments are one at a time, with the way to the others`() {
        val shown = mutableListOf<Int>()
        draw(s.state(s.TWO_VISITS), FromTextActions(show = { shown += it }))
        tag(FromTextTags.WHICH).assertTextEquals("1 of 2")
        tag(FromTextTags.TITLE).assert(hasText("First visit"))
        tag(FromTextTags.DATE).assert(hasText("Fri, 15 Jan 2027"))
        tag(FromTextTags.PREVIOUS).assertIsNotEnabled()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-several")
        tag(FromTextTags.NEXT).performClick()
        assertThat(shown).containsExactly(1)
    }

    @Test
    fun `the second of two has its own title and date, and the fields follow it`() {
        var state by mutableStateOf(s.state(s.TWO_VISITS))
        compose.setContent { TempoTheme { SheetFrame { FromTextContent(state, FromTextActions()) } } }
        tag(FromTextTags.TITLE).assert(hasText("First visit"))
        state = s.state(s.TWO_VISITS, which = 1)
        tag(FromTextTags.WHICH).assertTextEquals("2 of 2")
        tag(FromTextTags.TITLE).assert(hasText("Check-up"))
        tag(FromTextTags.DATE).assert(hasText("Fri, 22 Jan 2027"))
        tag(FromTextTags.NEXT).assertIsNotEnabled()
    }

    @Test
    fun `the date's chip opens the calendar on the date read`() {
        val picked = mutableListOf<LocalDate>()
        draw(actions = FromTextActions(date = { picked += it }))
        tag(FromTextTags.DATE).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        assertThat(picked).containsExactly(LocalDate.of(2026, 12, 12))
    }

    @Test
    fun `the times' chips open the clock on the time shown`() {
        val starts = mutableListOf<LocalTime>()
        val ends = mutableListOf<LocalTime>()
        draw(actions = FromTextActions(start = { starts += it }, end = { ends += it }))
        tag(FromTextTags.START).performClick()
        compose.assertAccessible()
        tag(FromTextTags.PICKER_OK).performClick()
        tag(FromTextTags.END).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        assertThat(starts).containsExactly(LocalTime.of(10, 30))
        assertThat(ends).containsExactly(LocalTime.of(11, 30))
    }

    @Test
    fun `adding a time to a whole day opens the clock, and so does turning the whole day off`() {
        val starts = mutableListOf<LocalTime>()
        val whole = mutableListOf<Boolean>()
        draw(s.state(s.WHOLE_DAY), FromTextActions(start = { starts += it }, wholeDay = { whole += it }))
        tag(FromTextTags.ADD_TIME).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        tag(FromTextTags.ALL_DAY).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        assertThat(starts).hasSize(2)
        // The picker's answer is the start: nothing to say of the whole day by itself.
        assertThat(whole).isEmpty()
    }

    @Test
    fun `the whole day is a switch, and the time read comes back when it is turned off`() {
        val whole = mutableListOf<Boolean>()
        draw(actions = FromTextActions(wholeDay = { whole += it }))
        tag(FromTextTags.ALL_DAY).performClick()
        assertThat(whole).containsExactly(true)
    }

    @Test
    fun `a whole day by the reader's word keeps its time a touch away`() {
        val whole = mutableListOf<Boolean>()
        draw(s.state { it.withWholeDay(true) }, FromTextActions(wholeDay = { whole += it }))
        tag(FromTextTags.ALL_DAY).assertIsOn()
        tag(FromTextTags.START).assertDoesNotExist()
        // The time is no longer what the event says: not underlined.
        tag(FromTextTags.part(DraftPart.START)).assertDoesNotExist()
        tag(FromTextTags.ADD_TIME).performClick()
        tag(FromTextTags.ALL_DAY).performClick()
        assertThat(whole).containsExactly(false, false)
        tag(FromTextTags.PICKER_OK).assertDoesNotExist()
    }

    @Test
    fun `a touch on an underlined part offers to change it`() {
        val picked = mutableListOf<LocalDate>()
        draw(actions = FromTextActions(date = { picked += it }))
        tag(FromTextTags.part(DraftPart.DATE)).performClick()
        compose.onNodeWithText("Change").assertIsDisplayed()
        compose.onNodeWithText("Not this").assertIsDisplayed()
        compose.assertAccessible()
        tag(FromTextTags.CHANGE).performClick()
        tag(FromTextTags.PICKER_OK).performClick()
        assertThat(picked).containsExactly(LocalDate.of(2026, 12, 12))
    }

    @Test
    fun `not this drops the part, and empties its field`() {
        val dropped = mutableListOf<DraftPart>()
        draw(actions = FromTextActions(drop = { dropped += it }))
        tag(FromTextTags.part(DraftPart.START)).performClick()
        tag(FromTextTags.NOT_THIS).performClick()
        tag(FromTextTags.part(DraftPart.TITLE)).performClick()
        tag(FromTextTags.NOT_THIS).performClick()
        tag(FromTextTags.TITLE).assert(hasText("Title"))
        tag(FromTextTags.part(DraftPart.PLACE)).performClick()
        tag(FromTextTags.NOT_THIS).performClick()
        tag(FromTextTags.PLACE).assertDoesNotExist()
        tag(FromTextTags.ADD_PLACE).assertHasClickAction()
        assertThat(dropped).containsExactly(DraftPart.START, DraftPart.TITLE, DraftPart.PLACE).inOrder()
    }

    @Test
    fun `the title and the place are written in place`() {
        val titles = mutableListOf<String>()
        val places = mutableListOf<String>()
        draw(actions = FromTextActions(title = { titles += it }, place = { places += it }))
        tag(FromTextTags.TITLE).performTextReplacement("Cardiologist")
        tag(FromTextTags.PLACE).performTextReplacement("Via Verdi 9")
        tag(FromTextTags.TITLE).assert(hasText("Cardiologist"))
        assertThat(titles.last()).isEqualTo("Cardiologist")
        assertThat(places.last()).isEqualTo("Via Verdi 9")
    }

    @Test
    fun `a place can be added where the text names none`() {
        val places = mutableListOf<String>()
        draw(s.state(s.WHOLE_DAY), FromTextActions(place = { places += it }))
        tag(FromTextTags.ADD_PLACE).performClick()
        tag(FromTextTags.ADD_PLACE).assertDoesNotExist()
        tag(FromTextTags.PLACE).performTextReplacement("School")
        assertThat(places.last()).isEqualTo("School")
        compose.assertAccessible()
    }

    @Test
    fun `a place field added and not yet written in is still there when the sheet is drawn again`() {
        val state = s.state(s.WHOLE_DAY)
        val restore = StateRestorationTester(compose)
        restore.setContent { TempoTheme { SheetFrame { FromTextContent(state, FromTextActions()) } } }
        tag(FromTextTags.ADD_PLACE).performClick()
        tag(FromTextTags.PLACE).assertExists()
        // The phone turned: the sheet comes back from what it saved.
        restore.emulateSavedInstanceStateRestore()
        tag(FromTextTags.PLACE).assertExists()
        tag(FromTextTags.ADD_PLACE).assertDoesNotExist()
    }

    @Test
    fun `a text with no words of its own leaves the title to the reader`() {
        draw(s.state("12/12 alle 10"))
        // The field's own label stands where a title would.
        tag(FromTextTags.TITLE).assert(hasText("Title"))
        tag(FromTextTags.part(DraftPart.TITLE)).assertDoesNotExist()
        compose.assertAccessible()
    }

    @Test
    fun `the switch says whether the message goes with the event`() {
        val attach = mutableListOf<Boolean>()
        draw(actions = FromTextActions(attach = { attach += it }))
        tag(FromTextTags.ATTACH).performClick()
        assertThat(attach).containsExactly(false)
    }

    @Test
    fun `open in calendar hands over the event as corrected, with the message`() {
        val opened = mutableListOf<FilledEvent>()
        draw(actions = FromTextActions(open = { opened += it }))
        tag(FromTextTags.OPEN).performClick()
        val event = opened.single()
        assertThat(event.title).isEqualTo("Cardiology visit")
        assertThat(event.place).isEqualTo("San Luca Medical Centre, 3 Roma Street")
        assertThat(event.description).isEqualTo(s.BOOKING)
        assertThat(event.begin).isEqualTo(s.at("2026-12-12T10:30").toInstant())
        assertThat(event.end).isEqualTo(s.at("2026-12-12T11:30").toInstant())
        assertThat(event.allDay).isFalse()
    }

    @Test
    fun `with the switch off the message stays where it was`() {
        val opened = mutableListOf<FilledEvent>()
        draw(
            s.state(settings = s.settings.copy(attachMessage = false)),
            FromTextActions(open = { opened += it }),
        )
        tag(FromTextTags.ATTACH).assertIsOff()
        tag(FromTextTags.OPEN).performClick()
        assertThat(opened.single().description).isNull()
    }

    @Test
    fun `cancel leaves`() {
        var closed = false
        draw(actions = FromTextActions(close = { closed = true }))
        tag(FromTextTags.CANCEL).performClick()
        assertThat(closed).isTrue()
    }

    @Test
    fun `a range read in the text shows its end, and an evening's dinner its evening`() {
        draw(s.state(s.DINNER))
        tag(FromTextTags.TITLE).assert(hasText("Dinner with Marco"))
        tag(FromTextTags.START).assert(hasText("20:00"))
        tag(FromTextTags.END).assert(hasText("until 22:00"))
        tag(FromTextTags.part(DraftPart.END)).assert(description("End: 10"))
        tag(FromTextTags.PLACE).assert(hasText("The Ivy"))
    }

    @Test
    fun `the reader's clock reaches the chips and the day's sentence`() {
        draw(s.state(events = listOf(s.meeting), settings = s.settings.copy(clockFormat = ClockFormat.H12)))
        // Whatever space the locale puts before it, the half of the day is said.
        tag(FromTextTags.START).assert(hasText("10:30", substring = true))
        tag(FromTextTags.START).assert(hasText("am", substring = true, ignoreCase = true))
        tag(FromTextTags.DAY).assert(hasText("11:30", substring = true))
        tag(FromTextTags.DAY).assert(hasText("am.", substring = true, ignoreCase = true))
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the sheet in Italian, on an Italian message`() {
        draw(s.state(s.BOOKING_IT, events = listOf(s.breakfast, s.meeting)))
        compose.onNodeWithText("Crea evento").assertIsDisplayed()
        tag(FromTextTags.TITLE).assert(hasText("Visita cardiologica"))
        tag(FromTextTags.DATE).assert(hasText("Sab 12 dic")).assert(description("Data: Sabato 12 dicembre"))
        tag(FromTextTags.END).assert(hasText("fino alle 11:30"))
        tag(FromTextTags.DAY).assertTextEquals("Si sovrappone a Meeting, 10:00 – 11:30.")
        tag(FromTextTags.ALL_DAY).assert(hasText("Tutto il giorno"))
        tag(FromTextTags.ATTACH).assert(hasText("Allega il messaggio"))
        tag(FromTextTags.OPEN).assert(hasText("Apri nel calendario"))
        compose.assertAccessible()
        compose.writeScreenshot("from-text-it")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the notes in Italian`() {
        draw(s.state("Dentista giovedì 12 dicembre"))
        compose.onNodeWithText("La data è sabato 12 dicembre, non giovedì.").assertIsDisplayed()
        compose.onNodeWithText("Non ho trovato un orario: è tutto il giorno.").assertIsDisplayed()
        tag(FromTextTags.DAY).assertTextEquals("Quel giorno sei libero.")
        compose.writeScreenshot("from-text-it-notes")
    }

    @Test
    fun `the sheet in the dark`() {
        draw(s.state(events = listOf(s.breakfast, s.meeting, s.lunch)), dark = true)
        compose.assertAccessible()
        compose.writeScreenshot("from-text-dark")
    }

    @Test
    fun `in its sheet, over whatever is behind`() {
        var closed = false
        compose.setContent { TempoTheme { FromTextSheet(s.state(), FromTextActions(close = { closed = true })) } }
        tag(FromTextTags.TITLE).assert(hasText("Cardiology visit"))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.assertAccessible()
        // The sheet goes down first, as when it is swiped away, and leaves once it is down.
        tag(FromTextTags.CANCEL).performClick()
        compose.waitForIdle()
        assertThat(closed).isTrue()
    }

    @Test
    fun `back with the event saved, the sheet says so and shows what the calendar holds`() {
        draw(s.done())
        tag(FromTextTags.DONE).assertTextEquals("Done: it’s in your calendar.")
        // Said by a screen reader as the reader returns, with no touch.
        tag(FromTextTags.DONE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        // As saved, not as proposed: the reader changed the title and the end in the editor.
        tag(FromTextTags.SAVED).assert(hasText("Cardiologist")).assert(hasText("Sat, 12 Dec · 10:30 – 11:15"))
        tag(FromTextTags.SEE).assert(hasText("See in calendar")).assertHasClickAction()
        tag(FromTextTags.FINISH).assert(hasText("Done")).assertHasClickAction()
        tag(FromTextTags.ANOTHER).assertDoesNotExist()
        tag(FromTextTags.PROPOSE).assertDoesNotExist()
        // Nothing left to correct, and no way to make the event a second time.
        tag(FromTextTags.TITLE).assertDoesNotExist()
        tag(FromTextTags.OPEN).assertDoesNotExist()
        tag(FromTextTags.MESSAGE).assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("from-text-done")
    }

    @Test
    fun `from done, the event's page in the calendar, or out`() {
        val viewed = mutableListOf<EventInstance>()
        var closed = false
        draw(s.done(), FromTextActions(view = { viewed += it }, close = { closed = true }))
        tag(FromTextTags.SEE).performClick()
        assertThat(viewed).containsExactly(s.savedVisit)
        assertThat(closed).isFalse()
        tag(FromTextTags.FINISH).performClick()
        assertThat(closed).isTrue()
    }

    @Test
    fun `where no app opens an event, done has no button for it`() {
        draw(s.done(canView = false))
        tag(FromTextTags.SEE).assertDoesNotExist()
        tag(FromTextTags.FINISH).assertIsDisplayed()
        compose.assertAccessible()
    }

    @Test
    fun `a whole day saved says its date, and that it is the whole day`() {
        draw(s.done(s.WHOLE_DAY, s.savedTrip))
        tag(FromTextTags.SAVED).assert(hasText("School trip")).assert(hasText("Sat, 12 Dec · All day"))
    }

    @Test
    fun `several whole days saved say from which to which`() {
        draw(s.done(s.WHOLE_DAY, s.allDay(22, "2026-12-12", 3, "School trip")))
        tag(FromTextTags.SAVED).assert(hasText("From Sat, 12 Dec to Mon, 14 Dec"))
    }

    @Test
    fun `an event saved for another year says the year, and one with no title says so`() {
        draw(s.done(event = s.timed(23, "2027-01-15T09:00", "2027-01-15T10:00", null)))
        tag(FromTextTags.SAVED).assert(hasText("(No title)")).assert(hasText("Fri, 15 Jan 2027 · 09:00 – 10:00"))
    }

    @Test
    fun `another appointment in the message is a touch away`() {
        val shown = mutableListOf<Int>()
        draw(s.done(s.TWO_VISITS), FromTextActions(show = { shown += it }))
        tag(FromTextTags.ANOTHER).assertTextEquals("There’s another appointment in the message.")
        tag(FromTextTags.PROPOSE).assert(hasText("Propose it")).performClick()
        assertThat(shown).containsExactly(1)
        compose.assertAccessible()
        compose.writeScreenshot("from-text-done-another")
    }

    @Test
    fun `the last of two saved has nothing more to propose`() {
        draw(s.done(s.TWO_VISITS, which = 1, others = setOf(0)))
        tag(FromTextTags.ANOTHER).assertDoesNotExist()
        tag(FromTextTags.PROPOSE).assertDoesNotExist()
    }

    @Test
    fun `of three with the second saved first, two more are counted and the first is proposed`() {
        val shown = mutableListOf<Int>()
        draw(s.done(s.THREE_VISITS, which = 1), FromTextActions(show = { shown += it }))
        tag(FromTextTags.ANOTHER).assertTextEquals("There are 2 more appointments in the message.")
        tag(FromTextTags.PROPOSE).assert(hasText("Propose the next one")).performClick()
        assertThat(shown).containsExactly(0)
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `done in Italian`() {
        draw(s.done(s.TWO_VISITS))
        tag(FromTextTags.DONE).assertTextEquals("Fatto: è nel tuo calendario.")
        tag(FromTextTags.SAVED).assert(hasText("Sab 12 dic · 10:30 – 11:15"))
        tag(FromTextTags.ANOTHER).assertTextEquals("C’è un altro appuntamento nel messaggio.")
        tag(FromTextTags.PROPOSE).assert(hasText("Proponilo"))
        tag(FromTextTags.SEE).assert(hasText("Vedi nel calendario"))
        tag(FromTextTags.FINISH).assert(hasText("Fine"))
        compose.assertAccessible()
        compose.writeScreenshot("from-text-done-it")
    }

    @Test
    fun `done in the dark`() {
        draw(s.done(s.TWO_VISITS), dark = true)
        compose.assertAccessible()
        compose.writeScreenshot("from-text-done-dark")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `done reads at twice the text size`() {
        draw(s.done(s.TWO_VISITS))
        tag(FromTextTags.FINISH).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "from-text-done-large-text")
    }

    @Test
    fun `done in its sheet goes down, then leaves`() {
        var closed = false
        compose.setContent { TempoTheme { FromTextSheet(s.done(), FromTextActions(close = { closed = true })) } }
        tag(FromTextTags.DONE).assertIsDisplayed()
        compose.assertAccessible()
        tag(FromTextTags.FINISH).performClick()
        compose.waitForIdle()
        assertThat(closed).isTrue()
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the whole sheet reads at twice the text size`() {
        draw(s.state(s.WRONG_WEEKDAY, events = listOf(s.breakfast, s.meeting, s.holidays)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "from-text-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the booking reads at twice the text size`() {
        draw(s.state(events = listOf(s.breakfast, s.lunch)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "from-text-booking-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w829dp-h690dp-xxhdpi")
    fun `on an open foldable the sheet keeps a page's column`() {
        draw(s.state(events = listOf(s.breakfast, s.meeting)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "from-text-foldable")
    }

    @Test
    @Config(qualifiers = "en-rGB-w891dp-h411dp-xxhdpi")
    fun `on a phone on its side the sheet scrolls and its buttons stay`() {
        draw(s.state(events = listOf(s.breakfast, s.meeting)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "from-text-phone-sideways")
    }
}

/**
 * The sheet's content as its sheet holds it: at the window's foot, on the sheet's ground, no wider
 * than a page's column, over a dimmed page. Drawn here without the sheet's own window, so a
 * picture can be taken of it.
 */
@Composable
internal fun SheetFrame(content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.inverseSurface),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier.widthIn(max = 640.dp),
        ) { content() }
    }
}
