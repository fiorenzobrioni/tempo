package com.callbackdev.tempo.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.callbackdev.tempo.core.designsystem.theme.WidgetCardColor
import com.callbackdev.tempo.core.designsystem.theme.WidgetFinish
import com.callbackdev.tempo.core.designsystem.theme.contrastRatio
import com.callbackdev.tempo.core.designsystem.theme.oklabDistance
import com.callbackdev.tempo.core.designsystem.theme.oklchChroma
import com.callbackdev.tempo.core.designsystem.theme.oklchHue
import com.callbackdev.tempo.core.designsystem.theme.paletteFor
import com.callbackdev.tempo.core.designsystem.theme.widgetCardContainer
import com.callbackdev.tempo.core.designsystem.theme.widgetGround
import com.callbackdev.tempo.core.model.AppPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The widget card's finishes (`docs/adr/0003-widgets.md`, 30 Nov 2026): a light drawn from the
 * card's own colour may move it anywhere except under its inks' contrast, it must be seen (the
 * first draft of the light, 30 Nov 2026, could not be told from the flat card), and its turns of
 * hue stay off yellow-olive, which goes muddy when dark.
 */
class WidgetFinishTest {
    private val finishes = WidgetFinish.entries - WidgetFinish.FLAT

    /** The white inks a card colour carries: the count, the quiet lines at 75%, the status at 85%. */
    private val whiteInks = listOf(Color.White, Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.85f))

    private class Ground(val name: String, val base: Color, val inks: List<Color>, val appHue: Float)

    private val colourGrounds = WidgetCardColor.entries.map { color ->
        Ground(
            "$color",
            widgetCardContainer(color),
            whiteInks,
            oklchHue(paletteFor(AppPalette.VIVID).darkScheme.primary),
        )
    }

    private val surfaceGrounds = AppPalette.entries.flatMap { palette ->
        listOf(false, true).map { dark ->
            val dress = paletteFor(palette)
            val scheme = dress.scheme(dark)
            Ground(
                "$palette ${if (dark) "dark" else "light"} surface",
                scheme.surface,
                listOf(scheme.onSurface, scheme.onSurfaceVariant, dress.colors(dark).attention),
                oklchHue(scheme.primary),
            )
        }
    }

    @Test
    fun `a flat card is painted as it always was`() {
        assertNull(widgetGround(WidgetFinish.FLAT, widgetCardContainer(WidgetCardColor.GREEN), whiteInks, 260f))
    }

    @Test
    fun `every ink reads on every colour a finish paints, on every ground`() {
        for (ground in colourGrounds + surfaceGrounds) {
            for (finish in finishes) {
                val painted = requireNotNull(widgetGround(finish, ground.base, ground.inks, ground.appHue))
                for (color in painted.colors) {
                    for (ink in ground.inks) {
                        val ratio = contrastRatio(ink.compositeOver(color), color)
                        assertTrue("$finish on ${ground.name}: $ink on $color is $ratio:1", ratio >= 4.5f)
                    }
                }
            }
        }
    }

    @Test
    fun `every finish is told from the flat card, on every ground`() {
        // The first Glow and Aurora moved a colour by 0.03 to 0.05 and could not be told from the
        // flat card on the owner's phone (1 Dec 2026); a finish now moves it by 0.06 at least,
        // three times what an eye tells apart side by side.
        for (ground in colourGrounds + surfaceGrounds) {
            for (finish in finishes) {
                val painted = requireNotNull(widgetGround(finish, ground.base, ground.inks, ground.appHue))
                val farthest = painted.colors.maxOf { oklabDistance(it, ground.base) }
                assertTrue("$finish on ${ground.name} moves the card by $farthest only", farthest >= 0.06f)
            }
        }
    }

    @Test
    fun `the light is a source, fuller in colour than the card`() {
        // Fuller as far as sRGB lets it: the azure is already near its edge at the light's lightness.
        for (ground in colourGrounds) {
            val lit = requireNotNull(
                widgetGround(WidgetFinish.GLOW, ground.base, ground.inks, ground.appHue),
            ).washes.single()
            assertTrue(
                "the light on ${ground.name} is no fuller",
                oklchChroma(lit.color) > oklchChroma(ground.base) * 1.05f,
            )
        }
    }

    @Test
    fun `the aurora's hues stay off yellow-olive`() {
        for (ground in colourGrounds) {
            val washes = requireNotNull(
                widgetGround(WidgetFinish.AURORA, ground.base, ground.inks, ground.appHue),
            ).washes
            for (wash in washes) {
                val hue = oklchHue(wash.color)
                assertTrue("the aurora on ${ground.name} turns to $hue°", hue !in 100f..130f)
            }
        }
    }

    @Test
    fun `a white or dark surface takes the app's hue, never grey`() {
        for (ground in surfaceGrounds) {
            val first = requireNotNull(
                widgetGround(WidgetFinish.AURORA, ground.base, ground.inks, ground.appHue),
            ).washes.first()
            val turn = if (ground.base.luminance() > 0.5f) 35f else 40f
            assertEquals(ground.name, ground.appHue - turn, oklchHue(first.color), 6f)
            val glow = requireNotNull(widgetGround(WidgetFinish.GLOW, ground.base, ground.inks, ground.appHue)?.linear)
            val deep = glow.stops.last().second
            assertTrue("the light on ${ground.name} deepens to grey: $deep", abs(oklchHue(deep) - ground.appHue) < 8f)
        }
    }
}
