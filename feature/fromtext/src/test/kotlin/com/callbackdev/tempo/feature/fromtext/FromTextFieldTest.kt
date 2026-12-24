package com.callbackdev.tempo.feature.fromtext

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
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

/**
 * The sheet opened on its own field (PLANNING.md §11 step 12.2): drawn from states, as Phase 11's
 * sheet is, with the field's text its own.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class FromTextFieldTest {
    @get:Rule val compose = createComposeRule()

    private val s = FromTextSample
    private var secondary = Color.Unspecified

    private fun draw(state: FromTextUiState, actions: FromTextActions = FromTextActions(), dark: Boolean = false) {
        compose.setContent {
            TempoTheme(darkTheme = dark) {
                secondary = MaterialTheme.colorScheme.secondary
                SheetFrame { FromTextContent(state, actions) }
            }
        }
    }

    private fun tag(tag: String) = compose.onNodeWithTag(tag)

    private fun description(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(text))

    /** The field's text as laid out, with the styles drawn over it. */
    private fun laidOut(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = tag(FromTextTags.FIELD).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single()
    }

    /** The words the field underlines as read, in the scheme's second colour. */
    private fun underlined(): List<String> {
        val text = laidOut().layoutInput.text
        return text.spanStyles
            .filter {
                it.item.textDecoration == TextDecoration.Underline &&
                    it.item.fontWeight == FontWeight.Medium &&
                    it.item.color == secondary
            }
            .map { text.substring(it.start, it.end) }
    }

    private fun bottom(tag: String) = tag(tag).fetchSemanticsNode().boundsInRoot.bottom

    private fun top(tag: String) = tag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun clipboard() = ApplicationProvider.getApplicationContext<android.content.Context>().getSystemService(
        ClipboardManager::class.java,
    )

    // The empty field

    @Test
    fun `the empty field is focused, with its example and what Tempo does with the words`() {
        draw(s.written(""))
        compose.onNodeWithText("Write an event").assertIsDisplayed()
        tag(FromTextTags.FIELD).assertIsFocused()
        compose.onNodeWithText("The event, in your words").assertIsDisplayed()
        compose.onNodeWithText("Dinner with Marco Friday at 8pm").assertIsDisplayed()
        compose.onNodeWithText("Tempo reads the day, the time and the place. Nothing is kept.").assertIsDisplayed()
        // Nothing copied: nothing offered. Nothing written: nothing to open, and no message.
        tag(FromTextTags.PASTE).assertDoesNotExist()
        tag(FromTextTags.WHEN).assertDoesNotExist()
        tag(FromTextTags.OPEN).assertDoesNotExist()
        tag(FromTextTags.MESSAGE).assertDoesNotExist()
        tag(FromTextTags.CLOSE).assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("write-empty")
    }

    @Test
    fun `under the empty field stands the calendar app's own form, gone with the first letter`() {
        var blank = 0
        draw(s.written(""), FromTextActions(blank = { blank++ }))
        tag(FromTextTags.BLANK).assert(hasText("Use your calendar’s form")).performClick()
        assertThat(blank).isEqualTo(1)
        // At once, not with the next reading: a touch on it would lose what is written.
        tag(FromTextTags.FIELD).performTextInput("D")
        tag(FromTextTags.BLANK).assertDoesNotExist()
        tag(FromTextTags.CLOSE).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "it-rIT-w360dp-h740dp-xxhdpi")
    fun `the calendar app's form in Italian, on a narrow phone`() {
        draw(s.written(""))
        tag(FromTextTags.BLANK).assert(hasText("Usa il modulo del calendario")).assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("write-empty-it")
    }

    @Test
    fun `with no calendar app there is no form to offer`() {
        draw(s.written("", canOpen = false))
        tag(FromTextTags.BLANK).assertDoesNotExist()
    }

    @Test
    fun `a text copied is offered, and a touch pastes it`() {
        clipboard().setPrimaryClip(ClipData.newPlainText("message", s.TWO_VISITS))
        val pasted = mutableListOf<String>()
        draw(s.written(""), FromTextActions(paste = { pasted += it }))
        tag(FromTextTags.PASTE).assert(hasText("Paste")).performClick()
        assertThat(pasted).containsExactly(s.TWO_VISITS)
        tag(FromTextTags.FIELD).assert(hasText(s.TWO_VISITS))
        compose.writeScreenshot("write-paste")
    }

    @Test
    fun `the chip is there only while the field is empty`() {
        clipboard().setPrimaryClip(ClipData.newPlainText("message", s.TWO_VISITS))
        draw(s.written(""))
        tag(FromTextTags.PASTE).assertExists()
        tag(FromTextTags.FIELD).performTextInput("Dinner")
        tag(FromTextTags.PASTE).assertDoesNotExist()
    }

    @Test
    fun `a password copied is never offered`() {
        val clip = ClipData.newPlainText("password", "hunter2").apply {
            description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        clipboard().setPrimaryClip(clip)
        draw(s.written(""))
        tag(FromTextTags.PASTE).assertDoesNotExist()
    }

    @Test
    fun `nothing but a picture copied is not a text`() {
        clipboard().setPrimaryClip(
            ClipData(
                ClipDescription("picture", arrayOf("image/png")),
                ClipData.Item(android.net.Uri.parse("content://x/1")),
            ),
        )
        draw(s.written(""))
        tag(FromTextTags.PASTE).assertDoesNotExist()
    }

    @Test
    fun `a clip longer than the field holds is pasted as its beginning, and the field takes no more`() {
        val page = "Cena domani alle 20 da Luca. ".repeat(FIELD_LENGTH / 20)
        clipboard().setPrimaryClip(ClipData.newPlainText("page", page))
        val pasted = mutableListOf<String>()
        draw(s.written(""), FromTextActions(paste = { pasted += it }))
        tag(FromTextTags.PASTE).performClick()
        assertThat(pasted.single()).isEqualTo(page.take(FIELD_LENGTH))
        tag(FromTextTags.FIELD).assert(hasText(page.take(FIELD_LENGTH)))
        tag(FromTextTags.FIELD).performTextInput("!")
        tag(FromTextTags.FIELD).assert(hasText(page.take(FIELD_LENGTH)))
    }

    @Test
    fun `a page put in by the keyboard is cut to what the field holds, its beginning kept, not refused`() {
        val page = "Cena domani alle 20 da Luca. ".repeat(FIELD_LENGTH / 20)
        draw(s.written(""))
        tag(FromTextTags.FIELD).performTextInput(page)
        tag(FromTextTags.FIELD).assert(hasText(page.take(FIELD_LENGTH)))
    }

    @Test
    fun `the field is saved as its text and its cursor, without its history`() {
        val field = TextFieldState("Cena domani", TextRange(4))
        field.edit { append(" alle 20") }
        val saved = checkNotNull(with(FieldSaver) { SaverScope { true }.save(field) })
        assertThat(saved).isEqualTo(listOf("Cena domani alle 20", 4, 4))
        val back = FieldSaver.restore(saved)
        assertThat(back?.text.toString()).isEqualTo("Cena domani alle 20")
        assertThat(back?.selection).isEqualTo(TextRange(4))
    }

    @Test
    fun `a file copied is no text to paste`() {
        clipboard().setPrimaryClip(
            ClipData(
                ClipDescription("notes.pdf", arrayOf("application/pdf", ClipDescription.MIMETYPE_TEXT_URILIST)),
                ClipData.Item(android.net.Uri.parse("content://files/notes.pdf")),
            ),
        )
        draw(s.written(""))
        tag(FromTextTags.PASTE).assertDoesNotExist()
    }

    @Test
    fun `a styled text copied is pasted as its words`() {
        clipboard().setPrimaryClip(ClipData.newHtmlText("message", s.TWO_VISITS, "<p>${s.TWO_VISITS}</p>"))
        val pasted = mutableListOf<String>()
        draw(s.written(""), FromTextActions(paste = { pasted += it }))
        tag(FromTextTags.PASTE).performClick()
        assertThat(pasted).containsExactly(s.TWO_VISITS)
    }

    // The words, underlined in place

    @Test
    fun `what was read is underlined in the field`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)))
        tag(FromTextTags.FIELD).assert(hasText(s.DINNER_WRITTEN))
        assertThat(underlined()).containsExactly("Dinner with Marco", "Friday", "8pm")
        compose.assertAccessible()
    }

    @Test
    fun `typing on at the end keeps the marks, and an edit before them hides them until the next reading`() {
        draw(s.written(s.DINNER_WRITTEN))
        tag(FromTextTags.FIELD).performTextInput(" at Luca's")
        assertThat(underlined()).containsExactly("Dinner with Marco", "Friday", "8pm")
        tag(FromTextTags.FIELD).performTextReplacement("Lunch with Marco Friday at 8pm")
        assertThat(underlined()).isEmpty()
    }

    @Test
    fun `a reading that changes the marks under the same text draws them again`() {
        // The pause ends after the last keystroke: the text in the field is the same, its marks new.
        var state by mutableStateOf(s.unread(s.DINNER_WRITTEN))
        compose.setContent {
            TempoTheme {
                secondary = MaterialTheme.colorScheme.secondary
                SheetFrame { FromTextContent(state, FromTextActions()) }
            }
        }
        assertThat(underlined()).isEmpty()
        state = s.written(s.DINNER_WRITTEN)
        compose.waitForIdle()
        assertThat(underlined()).containsExactly("Dinner with Marco", "Friday", "8pm")
    }

    @Test
    fun `a value the reader corrected is no longer underlined`() {
        draw(s.written(s.DINNER_WRITTEN) { it.withStart(java.time.LocalTime.of(20, 30)) })
        assertThat(underlined()).containsExactly("Dinner with Marco", "Friday")
        tag(FromTextTags.START).assert(hasText("20:30"))
    }

    @Test
    fun `the field's text goes to the view model as it changes`() {
        val typed = mutableListOf<String>()
        draw(s.written(""), FromTextActions(type = { typed += it }))
        tag(FromTextTags.FIELD).performTextInput("Dinner")
        compose.waitForIdle()
        assertThat(typed.last()).isEqualTo("Dinner")
    }

    // No date yet

    @Test
    fun `words with no date ask when, with today and tomorrow a touch away`() {
        val dates = mutableListOf<LocalDate>()
        draw(s.written("Dinner with Marco"), FromTextActions(date = { dates += it }))
        tag(FromTextTags.TITLE_READ).assertTextEquals("Dinner with Marco")
        tag(FromTextTags.WHEN).assertTextEquals("When? Write it, or choose:")
        // Not finished: nothing says a date could not be found.
        compose.onNodeWithText("I couldn’t find a date in this text.").assertDoesNotExist()
        tag(FromTextTags.MONTH_DAY).assertDoesNotExist()
        tag(FromTextTags.TOMORROW).performClick()
        assertThat(dates).containsExactly(s.now.toLocalDate().plusDays(1))
        tag(FromTextTags.CHOOSE_DATE).assertIsDisplayed()
        tag(FromTextTags.OPEN).assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("write-when")
    }

    @Test
    fun `a time with no date says the time it read`() {
        draw(s.written("Dinner with Marco at 8pm"))
        tag(FromTextTags.WHEN).assertTextEquals("At 20:00: which day? Write it, or choose:")
    }

    @Test
    fun `from the month, its day is offered too, said in full`() {
        val dates = mutableListOf<LocalDate>()
        val day = LocalDate.of(2026, 12, 10)
        draw(s.written("Dinner with Marco at 8pm", day = day), FromTextActions(date = { dates += it }))
        tag(FromTextTags.MONTH_DAY).assert(hasText("Thu 10 Dec")).assert(description("Thursday 10 December"))
        // Before today: the reader had chosen it.
        assertThat(tag(FromTextTags.MONTH_DAY).fetchSemanticsNode().boundsInRoot.left)
            .isLessThan(tag(FromTextTags.TODAY).fetchSemanticsNode().boundsInRoot.left)
        tag(FromTextTags.MONTH_DAY).performClick()
        assertThat(dates).containsExactly(day)
        compose.assertAccessible()
        compose.writeScreenshot("write-when-month")
    }

    @Test
    fun `the month's day that is tomorrow is not offered twice`() {
        draw(s.written("Dinner with Marco", day = s.now.toLocalDate().plusDays(1)))
        tag(FromTextTags.MONTH_DAY).assertDoesNotExist()
        tag(FromTextTags.TOMORROW).assertExists()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `words with no date, in Italian`() {
        draw(s.written("Cena con Marco alle 20"))
        tag(FromTextTags.WHEN).assertTextEquals("Alle 20:00: che giorno? Scrivilo, o scegli:")
        tag(FromTextTags.TODAY).assert(hasText("Oggi"))
    }

    // The proposal, in the order the keyboard leaves room for

    @Test
    fun `the proposal written is the date and the times, the day, then the rest`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)))
        tag(FromTextTags.DATE).assert(hasText("Fri 4 Dec"))
        tag(FromTextTags.START).assert(hasText("20:00"))
        tag(FromTextTags.END).assert(hasText("until 21:00"))
        tag(FromTextTags.DAY).assertTextEquals("You’re free from 19:30.")
        // Said again when the date is understood, after the reader's own typing.
        tag(FromTextTags.DAY)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        tag(FromTextTags.TITLE).assert(hasText("Dinner with Marco"))
        assertThat(bottom(FromTextTags.FIELD)).isAtMost(top(FromTextTags.DATE))
        assertThat(bottom(FromTextTags.DATE)).isAtMost(top(FromTextTags.DAY))
        assertThat(bottom(FromTextTags.DAY)).isAtMost(top(FromTextTags.TITLE))
        assertThat(bottom(FromTextTags.TITLE)).isAtMost(top(FromTextTags.ALL_DAY))
        assertThat(bottom(FromTextTags.ALL_DAY)).isAtMost(top(FromTextTags.PLACE))
        // A sentence typed is the event already: nothing to attach. The field is the message.
        tag(FromTextTags.ATTACH).assertDoesNotExist()
        tag(FromTextTags.MESSAGE).assertDoesNotExist()
        tag(FromTextTags.ADD_PLACE).assertDoesNotExist()
        tag(FromTextTags.OPEN).assert(hasText("Open in calendar"))
        compose.assertAccessible()
        compose.writeScreenshot("write")
    }

    @Test
    fun `a message pasted may go with the event`() {
        draw(s.written(s.BOOKING, pasted = true))
        tag(FromTextTags.ATTACH).assertExists()
        compose.assertAccessible()
    }

    @Test
    fun `a long text typed is a message too`() {
        val opened = mutableListOf<com.callbackdev.tempo.core.model.FilledEvent>()
        draw(s.written(s.BOOKING), FromTextActions(open = { opened += it }))
        tag(FromTextTags.ATTACH).assertExists()
        tag(FromTextTags.OPEN).performClick()
        assertThat(opened.single().description).isEqualTo(s.BOOKING)
    }

    @Test
    fun `a sentence typed hands over no notes`() {
        val opened = mutableListOf<com.callbackdev.tempo.core.model.FilledEvent>()
        draw(s.written(s.DINNER_WRITTEN), FromTextActions(open = { opened += it }))
        tag(FromTextTags.OPEN).performClick()
        assertThat(opened.single().title).isEqualTo("Dinner with Marco")
        assertThat(opened.single().description).isNull()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the proposal written, in Italian`() {
        draw(s.written(s.DINNER_WRITTEN_IT, events = listOf(s.drinks)))
        compose.onNodeWithText("Scrivi un evento").assertIsDisplayed()
        assertThat(underlined()).containsExactly("Cena con Marco", "venerdì", "20")
        tag(FromTextTags.DATE).assert(hasText("Ven 4 dic"))
        tag(FromTextTags.START).assert(hasText("20:00"))
        tag(FromTextTags.DAY).assertTextEquals("Sei libero dalle 19:30.")
        compose.assertAccessible()
        compose.writeScreenshot("write-it")
    }

    @Test
    fun `the proposal written, in the dark`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)), dark = true)
        compose.assertAccessible()
        compose.writeScreenshot("write-dark")
    }

    // Done, and the next one

    @Test
    fun `done, with the way to write another`() {
        var another = 0
        var state by mutableStateOf(s.written(s.DINNER_WRITTEN, saved = mapOf(0 to SavedEvent(s.savedVisit, true))))
        compose.setContent {
            TempoTheme { SheetFrame { FromTextContent(state, FromTextActions(another = { another++ })) } }
        }
        tag(FromTextTags.DONE).assertIsDisplayed()
        tag(FromTextTags.FINISH).assertIsDisplayed()
        tag(FromTextTags.WRITE_ANOTHER).assert(hasText("Write another"))
        compose.assertAccessible()
        compose.writeScreenshot("write-done")
        tag(FromTextTags.WRITE_ANOTHER).performClick()
        assertThat(another).isEqualTo(1)
        // The view model's empty field comes: the sheet's own is empty, and the keyboard up.
        state = s.written("")
        compose.waitForIdle()
        tag(FromTextTags.FIELD).assertIsFocused()
        assertThat(laidOut().layoutInput.text.text).isEmpty()
    }

    @Test
    fun `a text handed over has no button to write another`() {
        draw(s.done())
        tag(FromTextTags.WRITE_ANOTHER).assertDoesNotExist()
    }

    // Sizes

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the field reads at twice the text size`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "write-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w829dp-h690dp-xxhdpi")
    fun `on an open foldable the field keeps a page's column`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)))
        compose.walkPage(hasTestTag(FromTextTags.LIST), "write-foldable")
    }

    @Test
    @Config(qualifiers = "en-rGB-w891dp-h411dp-xxhdpi")
    fun `on a phone on its side the field scrolls with the proposal, and the buttons stay`() {
        draw(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)))
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.walkPage(hasTestTag(FromTextTags.LIST), "write-phone-sideways")
    }

    // The room the keyboard leaves

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h400dp-xxhdpi")
    fun `with the keyboard up, the field, the chips, the day and the button are in view`() {
        roomUnderTheKeyboard("write-keyboard")
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h400dp-xxhdpi")
    fun `on a narrow phone with the keyboard up, the same`() {
        roomUnderTheKeyboard("write-keyboard-narrow")
    }

    /**
     * The real sheet in a window as high as a phone's less its keyboard (Robolectric draws no
     * keyboard, so the window stands for it), with nothing scrolled.
     */
    private fun roomUnderTheKeyboard(screenshot: String) {
        compose.setContent {
            TempoTheme { FromTextSheet(s.written(s.DINNER_WRITTEN, events = listOf(s.drinks)), FromTextActions()) }
        }
        tag(FromTextTags.FIELD).assertIsDisplayed()
        tag(FromTextTags.DATE).assertIsDisplayed()
        tag(FromTextTags.START).assertIsDisplayed()
        tag(FromTextTags.DAY).assertIsDisplayed()
        tag(FromTextTags.OPEN).assertIsDisplayed()
        compose.writeScreenshot(screenshot)
    }
}
