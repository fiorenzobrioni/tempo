package com.callbackdev.tempo.feature.guide

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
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

/** The guide (PLANNING.md §11 Phase 5): every chapter, its example, both languages, every reader. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GuideScreenTest {
    @get:Rule val compose = createComposeRule()

    /** The guide with every chapter open, for what the chapters say; [opened] for how it opens. */
    private fun show(
        dark: Boolean = false,
        opened: Set<GuideChapter> = GuideChapter.entries.toSet(),
        onBack: () -> Unit = {},
    ) {
        compose.setContent { TempoTheme(darkTheme = dark) { GuideScreen(onBack = onBack, opened = opened) } }
    }

    private fun scrollTo(text: String) {
        compose.onNodeWithTag(GuideTags.CONTENT).performScrollToNode(hasText(text, substring = true))
    }

    @Test
    fun `the guide opens on what Tempo does, and goes back`() {
        var back = false
        show(opened = emptySet(), onBack = { back = true })

        compose.onNodeWithText("The guide").assertIsDisplayed()
        compose.onNodeWithText("Tempo shows the time", substring = true).assertIsDisplayed()
        // Every chapter's title on the first screen, each closed.
        for (chapter in CHAPTERS) {
            compose.onNodeWithText(chapter).assertIsDisplayed()
                .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
        }
        compose.onNodeWithText("Work calendars").assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("guide")
        compose.onNodeWithContentDescription("Back").performClick()
        assertThat(back).isTrue()
    }

    @Test
    fun `a touch opens a chapter and another closes it, the others as they were`() {
        show(opened = emptySet())
        compose.onNodeWithText("Battery").performClick()
        compose.onNodeWithText("nothing on a timer", substring = true).assertExists()
        // Battery, open, has pushed it down the page.
        scrollTo("Your data")
        compose.onNodeWithText("Your data").performClick()
        scrollTo("it sends nothing, to anyone")
        compose.onNodeWithText("nothing on a timer", substring = true).assertExists()
        compose.onNodeWithText("Battery").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
            .performSemanticsAction(SemanticsActions.Collapse)
        compose.onNodeWithText("nothing on a timer", substring = true).assertDoesNotExist()
        compose.onNodeWithText("it sends nothing, to anyone", substring = true).assertExists()
        compose.assertAccessible()
    }

    @Test
    fun `from Today's tip the guide opens on Today's chapter, in sight`() {
        compose.setContent { TempoTheme { GuideRoute(onBack = {}, onToday = true) } }
        compose.onNodeWithText("Today").assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        compose.onNodeWithTag(GuideTags.DIAL).assertIsDisplayed()
        compose.onNodeWithText("Work calendars").assertDoesNotExist()
        compose.writeScreenshot("guide-from-tip")
    }

    @Test
    @Config(qualifiers = "it-rIT-w360dp-h740dp-xxhdpi", fontScale = 2f)
    fun `the chapters closed read at twice the text size, in Italian`() {
        show(opened = emptySet())
        compose.walkPage(hasTestTag(GuideTags.CONTENT), "guide-closed-large-text", maxScreens = 6)
    }

    @Test
    fun `every chapter is there, each with what it answers`() {
        show()
        // One line each chapter alone has.
        listOf(
            "Work calendars",
            "Free time",
            "Marks, not titles",
            "Your calendar app does the writing",
            "Alarms and reminders",
            "The message stays yours",
            "Never a list to scroll",
            "Clock times, not countdowns",
            "nothing on a timer",
            "it sends nothing, to anyone",
        ).forEachIndexed { index, line ->
            scrollTo(line)
            compose.onNodeWithText(line, substring = true).assertIsDisplayed()
            compose.writeScreenshot("guide-${index + 1}")
        }
    }

    @Test
    fun `each chapter's title is a heading`() {
        show()
        for (chapter in CHAPTERS) {
            compose.onNodeWithText(chapter).assert(isHeading())
        }
    }

    @Test
    fun `the example is Today's own dial, said to be one`() {
        show()
        compose.onNodeWithTag(GuideTags.CONTENT).performScrollToNode(hasTestTag(GuideTags.DIAL))
        compose.onNodeWithContentDescription("An example clock face", substring = true).assertIsDisplayed()
        scrollTo("An example: twenty past ten")
        compose.onNodeWithText("An example: twenty past ten", substring = true).assertIsDisplayed()
        compose.writeScreenshot("guide-dial")
    }

    @Test
    fun `the guide reads in the dark`() {
        show(dark = true)
        compose.onNodeWithTag(GuideTags.CONTENT).performScrollToNode(hasTestTag(GuideTags.DIAL))
        compose.writeScreenshot("guide-dark")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the guide speaks Italian`() {
        show()
        compose.onNodeWithText("La guida").assertIsDisplayed()
        scrollTo("Da dove vengono i tuoi impegni")
        compose.onNodeWithText("Da dove vengono i tuoi impegni").assertIsDisplayed()
        scrollTo("A scrivere è la tua app calendario")
        compose.onNodeWithText("A scrivere è la tua app calendario").assertIsDisplayed()
        compose.writeScreenshot("guide-it")
    }

    @Test
    fun `a message's chapter says what is read, who saves, and that nothing is kept`() {
        show()
        scrollTo("From a message, or in your words")
        compose.onNodeWithText("From a message, or in your words").assertIsDisplayed()
        listOf(
            "Two ways in",
            "What it proposes",
            "Your calendar app has the last word",
            "it has no access to your messages",
        ).forEach { line ->
            scrollTo(line)
            compose.onNodeWithText(line, substring = true).assertIsDisplayed()
        }
        compose.assertAccessible()
        compose.writeScreenshot("guide-message")
    }

    @Test
    fun `its second half is the field, where the event is written in words`() {
        show()
        listOf(
            "Dinner with Marco Friday at 8pm",
            "Where to write it",
            "a long touch on the +",
            "As you write",
            "holds while you go on writing",
            "Paste, or speak",
            "only when you touch “Paste”",
            "Tempo asks for no microphone",
            "it has no access to your messages",
        ).forEachIndexed { index, line ->
            scrollTo(line)
            compose.onNodeWithText(line, substring = true).assertIsDisplayed()
            if (index == 1) compose.writeScreenshot("guide-written")
        }
        compose.assertAccessible()
        compose.writeScreenshot("guide-written-2")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the field's half speaks Italian`() {
        show()
        listOf(
            "Cena con Marco venerdì alle 20",
            "Dove scriverlo",
            "Dal + in fondo a Oggi",
            "Mentre scrivi",
            "Incolla, o detta",
            "Tempo non chiede il microfono",
        ).forEach { line ->
            scrollTo(line)
            compose.onNodeWithText(line, substring = true).assertIsDisplayed()
        }
        compose.writeScreenshot("guide-written-it")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a message's chapter speaks Italian`() {
        show()
        scrollTo("Da un messaggio, o a parole tue")
        compose.onNodeWithText("Da un messaggio, o a parole tue").assertIsDisplayed()
        scrollTo("Il messaggio resta tuo")
        compose.onNodeWithText("Il messaggio resta tuo").assertIsDisplayed()
        scrollTo("non ha accesso ai messaggi")
        compose.onNodeWithText("non ha accesso ai messaggi", substring = true).assertIsDisplayed()
        compose.writeScreenshot("guide-message-it")
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h740dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size on a small phone, the guide still reads`() {
        show()
        compose.walkPage(hasTestTag(GuideTags.CONTENT), "guide-large-text", maxScreens = 50)
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xhdpi")
    fun `on an open foldable the guide is a column in the middle`() {
        show()
        compose.walkPage(hasTestTag(GuideTags.CONTENT), "guide-foldable", maxScreens = 2)
        compose.onNode(hasContentDescription("Back")).assertIsDisplayed()
    }

    private companion object {
        val CHAPTERS = listOf(
            "Where your events come from",
            "Today",
            "The month",
            "Your calendar app does the writing",
            "From a message, or in your words",
            "On the home screen",
            "Battery",
            "Your data",
        )
    }
}
