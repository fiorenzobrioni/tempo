package com.callbackdev.tempo.widget.config

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.designsystem.theme.WidgetCardColor
import com.callbackdev.tempo.core.designsystem.theme.WidgetFinish
import com.callbackdev.tempo.core.model.ClockFormat
import com.callbackdev.tempo.core.model.UserSettings
import com.callbackdev.tempo.core.testing.assertAccessible
import com.callbackdev.tempo.core.testing.walkPage
import com.callbackdev.tempo.widget.HeaderTap
import com.callbackdev.tempo.widget.WidgetBackground
import com.callbackdev.tempo.widget.WidgetDoors
import com.callbackdev.tempo.widget.WidgetKind
import com.callbackdev.tempo.widget.WidgetLook
import com.callbackdev.tempo.widget.WidgetSamples
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h1600dp-xhdpi")
class WidgetConfigScreenTest {
    @get:Rule val compose = createComposeRule()

    private var look by mutableStateOf(WidgetLook())

    private val withClock = WidgetDoors(canOpenEvent = true, canOpenDay = true, clockPackage = "com.example.clock")

    private fun show(
        kind: WidgetKind,
        doors: WidgetDoors = withClock,
        settings: UserSettings = UserSettings(onboardingCompleted = true),
    ) {
        compose.setContent {
            TempoTheme {
                WidgetConfigScreen(
                    kind = kind,
                    look = look,
                    model = WidgetSamples.model(doors = doors, settings = settings),
                    placed = null,
                    onLook = { look = it },
                    onOpacityDrag = { look = look.copy(opacityPct = it) },
                    onOpacityDone = {},
                    onDone = {},
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `the time's touch can open the phone's clock app`() {
        show(WidgetKind.AGENDA)
        scrollToTag(WidgetConfigTags.HEADER_TAP)
        compose.onNodeWithTag(WidgetConfigTags.HEADER_TAP).performClick()
        compose.onNodeWithText("Your alarms, timers and stopwatch", substring = true).assertExists()
        compose.onNodeWithText("Opens your clock app").performClick()
        assertThat(look.headerTap).isEqualTo(HeaderTap.CLOCK)
        compose.onNodeWithText("Opens your clock app").assertExists()
        save("widget-config-agenda")
    }

    @Test
    fun `the second clock's switch is there once Tempo has a city, and off until turned on`() {
        show(WidgetKind.WORDS, settings = UserSettings(onboardingCompleted = true, secondZone = "Asia/Tokyo"))
        scrollToTag(WidgetConfigTags.SECOND_ZONE)
        compose.onNodeWithText("The time in Tokyo", substring = true).assertExists()
        compose.onNodeWithTag(WidgetConfigTags.SECOND_ZONE).performClick()
        assertThat(look.showSecondZone).isTrue()
        compose.assertAccessible()
    }

    @Test
    fun `at a glance has the day's note's switch, on until turned off`() {
        show(WidgetKind.WORDS)
        scrollToTag(WidgetConfigTags.NOTE)
        compose.onNodeWithText("The day’s note").assertExists()
        assertThat(look.showNote).isTrue()
        compose.onNodeWithTag(WidgetConfigTags.NOTE).performClick()
        assertThat(look.showNote).isFalse()
        compose.assertAccessible()
    }

    @Test
    fun `agenda has no day's note's switch`() {
        show(WidgetKind.AGENDA)
        compose.onNodeWithTag(WidgetConfigTags.NOTE).assertDoesNotExist()
    }

    @Test
    fun `with no city in Tempo's settings there is no second clock's switch`() {
        show(WidgetKind.AGENDA)
        compose.onNodeWithTag(WidgetConfigTags.SECOND_ZONE).assertDoesNotExist()
    }

    @Test
    fun `with no clock app and no calendar app, only Tempo is offered for the time`() {
        show(WidgetKind.AGENDA, doors = WidgetDoors.None)
        scrollToTag(WidgetConfigTags.HEADER_TAP)
        compose.onNodeWithTag(WidgetConfigTags.HEADER_TAP).performClick()
        compose.onNodeWithText("Opens your clock app").assertDoesNotExist()
        compose.onNodeWithText("Opens your calendar at today").assertDoesNotExist()
    }

    @Test
    fun `a card's own clock format is kept, and Tempo's is the default`() {
        show(WidgetKind.WORDS)
        compose.onAllNodesWithText("As in Tempo’s settings").onFirst().assertExists()
        compose.onNodeWithText("Time format").performScrollTo().performClick()
        compose.onNodeWithText("12-hour").performClick()
        assertThat(look.clockFormat).isEqualTo(ClockFormat.H12)
    }

    @Test
    fun `with the time hidden its format is not offered, and with both hidden the header's touch neither`() {
        look = WidgetLook(showClock = false, showDate = false)
        show(WidgetKind.AGENDA)
        compose.onNodeWithText("Time format").assertDoesNotExist()
        compose.onNodeWithTag(WidgetConfigTags.HEADER_TAP).assertDoesNotExist()
    }

    @Test
    fun `with today alone on Tempo's horizon there is no days-ahead switch`() {
        show(WidgetKind.AGENDA, settings = UserSettings(horizonDays = 1))
        compose.onNodeWithTag(WidgetConfigTags.LIST).performScrollToNode(hasText("All-day events"))
        compose.onNodeWithText("The days ahead").assertDoesNotExist()
    }

    @Test
    fun `the colours appear once a colour is the ground, and a pick is kept`() {
        look = WidgetLook(background = WidgetBackground.LIGHT)
        show(WidgetKind.WORDS)
        compose.onNodeWithTag(WidgetConfigTags.LIST).performScrollToNode(hasText("A colour"))
        compose.onNodeWithContentDescription("Ochre").assertDoesNotExist()
        compose.onNodeWithText("A colour").performClick()
        compose.onNodeWithContentDescription("Ochre").performClick()
        assertThat(look.background).isEqualTo(WidgetBackground.COLOR)
        assertThat(look.cardColor).isEqualTo(WidgetCardColor.OCHRE)
        save("widget-config-words")
    }

    /**
     * The seventh colour (owner, 15 Nov 2026): from a 384dp phone the seven swatches stand in one
     * row; on a 360dp phone, the narrowest in use, they break into four over three, never one alone.
     */
    @Test
    @Config(qualifiers = "en-rGB-w384dp-h1600dp-xhdpi")
    fun `the seven colours stand in one row from a 384dp phone`() {
        show(WidgetKind.WORDS)
        compose.onNodeWithTag(WidgetConfigTags.LIST).performScrollToNode(hasText("A colour"))
        val names = listOf("Blue", "Light blue", "Green", "Sea green", "Violet", "Terracotta", "Ochre")
        val tops = names.map { compose.onNodeWithContentDescription(it).getUnclippedBoundsInRoot().top }
        assertThat(tops.toSet()).hasSize(1)
        save("widget-config-colours-384")
    }

    @Test
    fun `a strip too narrow for seven is balanced, never one colour alone`() {
        // The strip on a 384dp and a 360dp phone: the screen less the group's margins and its own.
        assertThat(swatchesPerRow(7, 384.dp - 32.dp - 12.dp)).isEqualTo(7)
        assertThat(swatchesPerRow(7, 360.dp - 32.dp - 12.dp)).isEqualTo(4)
        assertThat(swatchesPerRow(7, 150.dp)).isEqualTo(3)
        assertThat(swatchesPerRow(7, 10.dp)).isEqualTo(1)
    }

    @Test
    fun `every ground, every colour and every finish has its row`() {
        assertThat(WidgetBackgroundChoices.map { it.first }).containsExactlyElementsIn(WidgetBackground.entries)
        assertThat(WidgetCardColorChoices.map { it.first }).containsExactlyElementsIn(WidgetCardColor.entries)
        assertThat(WidgetFinishChoices.map { it.first }).containsExactlyElementsIn(WidgetFinish.entries).inOrder()
    }

    @Test
    fun `a finish is picked from its tile, on whichever ground, and kept`() {
        look = WidgetLook(background = WidgetBackground.DARK, opacityPct = 40)
        show(WidgetKind.WORDS)
        scrollToText("Aurora")
        compose.onNodeWithText("Flat").assertIsSelected()
        compose.onNodeWithText("Aurora").performClick()
        assertThat(look.finish).isEqualTo(WidgetFinish.AURORA)
        compose.onNodeWithText("Aurora").assertIsSelected()
        compose.onNodeWithText("Flat").assertIsNotSelected()
        // The finish is the ground's, not the background's: another ground keeps it.
        assertThat(look.background).isEqualTo(WidgetBackground.DARK)
        assertThat(look.opacityPct).isEqualTo(40)
        compose.onNodeWithText("Glass").performClick()
        assertThat(look.finish).isEqualTo(WidgetFinish.GLASS)
        save("widget-config-finish")
    }

    /** The four tiles side by side, from the narrowest phone in use up. */
    @Test
    @Config(qualifiers = "en-rGB-w360dp-h1600dp-xhdpi")
    fun `the four finishes stand in one row on a 360dp phone`() {
        show(WidgetKind.WORDS)
        scrollToText("Aurora")
        val tops = finishNames.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertThat(tops.toSet()).hasSize(1)
        save("widget-config-finish-360")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h1600dp-xhdpi", fontScale = 2f)
    fun `at twice the text size the four finishes are two over two, never three and one`() {
        show(WidgetKind.WORDS)
        scrollToText("Aurora")
        val tops = finishNames.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertThat(tops[0]).isEqualTo(tops[1])
        assertThat(tops[2]).isEqualTo(tops[3])
        assertThat(tops[2]).isGreaterThan(tops[0])
        save("widget-config-finish-large-text")
    }

    @Test
    fun `the finishes keep one row while each tile keeps its width at the text size`() {
        // The group on a 411dp and a 360dp phone: the screen less the group's margins and its own.
        assertThat(finishTilesPerRow(4, 411.dp - 32.dp - 24.dp, fontScale = 1f)).isEqualTo(4)
        assertThat(finishTilesPerRow(4, 360.dp - 32.dp - 24.dp, fontScale = 1f)).isEqualTo(4)
        assertThat(finishTilesPerRow(4, 411.dp - 32.dp - 24.dp, fontScale = 1.3f)).isEqualTo(2)
        assertThat(finishTilesPerRow(4, 360.dp - 32.dp - 24.dp, fontScale = 1.15f)).isEqualTo(2)
        assertThat(finishTilesPerRow(4, 100.dp, fontScale = 1f)).isEqualTo(2)
    }

    private val finishNames = listOf("Flat", "Glow", "Glass", "Aurora")

    private fun scrollToText(text: String) {
        compose.onNodeWithTag(WidgetConfigTags.LIST).performScrollToNode(hasText(text))
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xhdpi", fontScale = 2f)
    fun `the page reads at twice the text size`() {
        show(WidgetKind.AGENDA)
        compose.walkPage(hasTestTag(WidgetConfigTags.LIST), "widget-config-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xhdpi")
    fun `the page on an open foldable`() {
        show(WidgetKind.WORDS)
        compose.walkPage(hasTestTag(WidgetConfigTags.LIST), "widget-config-foldable")
    }

    private fun scrollToTag(tag: String) {
        compose.onNodeWithTag(WidgetConfigTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun save(name: String) {
        compose.assertAccessible()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h1600dp-xhdpi")
    fun `the chosen size is in view when the page opens, the default four-by-two past the edge no more`() {
        show(WidgetKind.AGENDA)
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val chip = compose.onNodeWithText("4×2").assertIsSelected().fetchSemanticsNode().boundsInRoot
        assertThat(chip.left).isAtLeast(screen.left)
        assertThat(chip.right).isAtMost(screen.right)
        save("widget-config-sizes")
    }

    @Test
    fun `a new at a glance opens on four by one, a new agenda on four by two`() {
        show(WidgetKind.WORDS)
        compose.onNodeWithText("4×1").assertIsSelected()
        assertThat(defaultPreviewSize(WidgetKind.AGENDA)).isEqualTo(PreviewSize.FOUR_BY_TWO)
    }

    /** The first run's two pictures (owner, 15 Nov 2026), from a sample day: each card at its default size. */
    @Test
    fun `the first run's previews, at a glance and agenda`() {
        val model = WidgetSamples.model()
        compose.setContent {
            TempoTheme {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeWidgetPreviewOf(WidgetKind.WORDS, model)
                    HomeWidgetPreviewOf(WidgetKind.AGENDA, model)
                }
            }
        }
        compose.waitForIdle()
        save("first-run-previews")
    }

    @Test
    fun `a chip in view leaves the row where it is, one past an edge comes in with the row's margin`() {
        assertThat(chipInView(start = 100, width = 50, edge = 16, scroll = 0, viewport = 300)).isNull()
        assertThat(chipInView(start = 400, width = 50, edge = 16, scroll = 0, viewport = 300)).isEqualTo(166)
        assertThat(chipInView(start = 20, width = 50, edge = 16, scroll = 100, viewport = 300)).isEqualTo(4)
        assertThat(chipInView(start = 20, width = 50, edge = 16, scroll = 0, viewport = 0)).isNull()
    }
}
