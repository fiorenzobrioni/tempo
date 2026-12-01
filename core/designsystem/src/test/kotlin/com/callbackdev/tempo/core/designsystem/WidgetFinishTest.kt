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
import com.callbackdev.tempo.core.designsystem.theme.oklchLightness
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
    fun `every finish reaches a colour told from the flat card, on every ground`() {
        // The first Glow and Aurora moved a colour by 0.03 to 0.05 and could not be told from the
        // flat card on the owner's phone (1 Dec 2026); a finish now reaches 0.06 at least, three
        // times what an eye tells apart side by side. This is the palette's reach, a colour that
        // may stand at full strength in one corner only: what the whole card shows is measured
        // on the painted bitmap (`GroundPainterTest`, in `:widget`).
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
    fun `the aurora turns no colour to yellow-olive, whatever its hue`() {
        // The seven are a table today; the rule is for any colour. A base that is olive itself
        // keeps its own hue in one corner, so only the others are asked.
        for (degrees in 0 until 360 step 3) {
            val base = Color.hsv(degrees.toFloat(), 0.75f, 0.42f)
            if (oklchChroma(base) < 0.05f || oklchHue(base) in 96f..134f) continue
            val washes = requireNotNull(widgetGround(WidgetFinish.AURORA, base, whiteInks, 260f)).washes
            for (wash in washes) {
                val hue = oklchHue(wash.color)
                assertTrue("the aurora on a colour at ${oklchHue(base)}° turns to $hue°", hue !in 100f..130f)
            }
        }
    }

    @Test
    fun `the aurora lights a card colour, it never deepens it`() {
        // Depth is Glow's. On green, terracotta and ochre one corner was the card's own colour,
        // deeper: the aurora was the faintest of the three finishes on a green card, and
        // the nearest to Glow (review of 1 Dec 2026, measured on the gallery's pictures). That
        // corner is now the colour's own light, fuller than the card.
        for (ground in colourGrounds) {
            val washes = requireNotNull(
                widgetGround(WidgetFinish.AURORA, ground.base, ground.inks, ground.appHue),
            ).washes
            for (wash in washes) {
                val deeper = oklchLightness(ground.base) - oklchLightness(wash.color)
                assertTrue("the aurora on ${ground.name} deepens it by $deeper", deeper <= 0.03f)
            }
            assertTrue(
                "the aurora's own light on ${ground.name} is no fuller",
                washes.maxOf { oklchChroma(it.color) } > oklchChroma(ground.base) * 1.05f,
            )
        }
    }

    @Test
    fun `an ink the flat card carries under the bar is owed what the flat card gives it`() {
        // No dress has such a card; a wallpaper's scheme may. The inks that read are still kept,
        // and the one that does not is never made worse: a finish used to give up on all three.
        val base = widgetCardContainer(WidgetCardColor.AZURE)
        val faint = Color.White.copy(alpha = 0.45f)
        val flat = contrastRatio(faint.compositeOver(base), base)
        assertTrue("the faint ink is under the bar on the flat card: $flat", flat < 4.5f)
        for (finish in finishes) {
            val painted = requireNotNull(widgetGround(finish, base, whiteInks + faint, 260f))
            for (color in painted.colors) {
                val faintThere = contrastRatio(faint.compositeOver(color), color)
                assertTrue("$finish costs the faint ink: $faintThere under $flat", faintThere >= flat - 0.02f)
                for (ink in whiteInks) {
                    val ratio = contrastRatio(ink.compositeOver(color), color)
                    assertTrue("$finish: $ink on $color is $ratio:1", ratio >= 4.5f)
                }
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

    @Test
    fun `a white pane of glass deepens toward the app's hue, never grey`() {
        // Its foot was the surface's own near-grey a tenth darker (#DADEE3 under a white card):
        // a shadow, where Glow's deep corner on the same card was already the app's blue.
        for (ground in surfaceGrounds.filter { it.base.luminance() > 0.5f }) {
            val glass =
                requireNotNull(widgetGround(WidgetFinish.GLASS, ground.base, ground.inks, ground.appHue)?.linear)
            val foot = glass.stops.last().second
            assertTrue("the glass on ${ground.name} deepens to grey: $foot", oklchChroma(foot) >= 0.02f)
            assertEquals(ground.name, ground.appHue, oklchHue(foot), 8f)
        }
    }
}
