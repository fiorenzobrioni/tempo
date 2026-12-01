package com.callbackdev.tempo.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.designsystem.theme.WidgetCardColor
import com.callbackdev.tempo.core.designsystem.theme.WidgetDress
import com.callbackdev.tempo.core.designsystem.theme.WidgetFinish
import com.callbackdev.tempo.core.designsystem.theme.WidgetGround
import com.callbackdev.tempo.core.designsystem.theme.contrastRatio
import com.callbackdev.tempo.core.designsystem.theme.oklabDistance
import com.callbackdev.tempo.core.designsystem.theme.widgetDress
import com.callbackdev.tempo.core.model.AppPalette
import com.callbackdev.tempo.widget.words.WordsWidgetContent
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A finished ground as it is painted (`docs/adr/0003-widgets.md`, decision 16): what the whole
 * card shows, which the palette's own test cannot say. A finish's farthest colour may stand at
 * full strength in one corner only: the first aurora on a green card reached 0.066 from the
 * flat card there and 0.034 over the card, the faintest of the three (review of 1 Dec 2026).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GroundPainterTest {
    private val finishes = WidgetFinish.entries - WidgetFinish.FLAT

    private class Card(val name: String, val look: WidgetLook, val dress: WidgetDress) {
        fun ground(finish: WidgetFinish, opacityPct: Int = 100): WidgetGround? =
            widgetFinishedGround(look.copy(finish = finish, opacityPct = opacityPct), dress, night = false)

        val flat: Color get() = widgetCardFill(look.copy(opacityPct = 100), dress, night = false)
    }

    private val colours = WidgetCardColor.entries.map { color ->
        Card("$color", WidgetLook(cardColor = color), widgetDress(AppPalette.entries.first()))
    }

    private val surfaces = AppPalette.entries.flatMap { palette ->
        listOf(WidgetBackground.LIGHT, WidgetBackground.DARK).map { background ->
            Card("$palette $background", WidgetLook(background = background), widgetDress(palette))
        }
    }

    /** A four-by-one and a two-by-two, in the pixels of a 2.6 density phone. */
    private val sizes = listOf(890 to 222, 416 to 494)

    private fun pixels(bitmap: Bitmap): IntArray = IntArray(bitmap.width * bitmap.height).also {
        bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    }

    private fun painted(card: Card, finish: WidgetFinish, width: Int, height: Int): IntArray =
        pixels(GroundPainter.paintGround(checkNotNull(card.ground(finish)), width, height, alpha = 1f))

    @Test
    fun `every finish changes the whole card, not a corner of it`() {
        for (card in colours + surfaces) {
            for ((width, height) in sizes) {
                for (finish in finishes) {
                    val mean = painted(card, finish, width, height).map {
                        oklabDistance(Color(it), card.flat)
                    }.average()
                    assertWithMessage("$finish on ${card.name}, $width by $height, moves the card by").that(mean)
                        .isAtLeast(SEEN)
                }
            }
        }
    }

    @Test
    fun `the three finishes are three pictures, on every ground`() {
        for (card in colours + surfaces) {
            for ((width, height) in sizes) {
                val pictures = finishes.associateWith { painted(card, it, width, height) }
                for (first in finishes) {
                    for (second in finishes.filter { it.ordinal > first.ordinal }) {
                        val one = pictures.getValue(first)
                        val other = pictures.getValue(second)
                        val mean = one.indices.map { oklabDistance(Color(one[it]), Color(other[it])) }.average()
                        assertWithMessage("$first and $second on ${card.name}, $width by $height, are apart by")
                            .that(mean).isAtLeast(SEEN)
                    }
                }
            }
        }
    }

    @Test
    fun `on a colour the aurora is told from the glow at a glance`() {
        // The two that were mistaken for each other: Glow is depth, a light over a ground that
        // deepens; an aurora deepens nothing. On green, terracotta and ochre they stood 0.05
        // apart, card for card, when the aurora's second corner was the colour made deeper.
        for (card in colours) {
            for ((width, height) in sizes) {
                val glow = painted(card, WidgetFinish.GLOW, width, height)
                val aurora = painted(card, WidgetFinish.AURORA, width, height)
                val mean = glow.indices.map { oklabDistance(Color(glow[it]), Color(aurora[it])) }.average()
                assertWithMessage("Glow and Aurora on ${card.name}, $width by $height, are apart by").that(mean)
                    .isAtLeast(2 * SEEN)
            }
        }
    }

    @Test
    fun `a finish is one picture at every opacity, and the opacity only thins it`() {
        for (card in colours + surfaces) {
            for (finish in finishes) {
                val solid = card.ground(finish)
                // Either side of the opacity where the card stops being its inks' ground.
                assertThat(card.ground(finish, INK_TRUST_FLOOR_PCT)).isEqualTo(solid)
                assertThat(card.ground(finish, INK_TRUST_FLOOR_PCT - 1)).isEqualTo(solid)
                assertThat(card.ground(finish, 1)).isEqualTo(solid)
            }
        }
        val card = colours.first()
        val ground = checkNotNull(card.ground(WidgetFinish.AURORA))
        val whole = pixels(GroundPainter.paintGround(ground, 400, 200, alpha = 1f))
        val thin = pixels(GroundPainter.paintGround(ground, 400, 200, alpha = 0.4f))
        for (i in whole.indices step 7) {
            val full = Color(whole[i])
            val thinned = Color(thin[i])
            assertThat(thinned.alpha).isWithin(0.01f).of(0.4f)
            // The same colour under the alpha: 8 bits premultiplied by 0.4 leave it a few levels' play.
            assertThat(abs(thinned.red - full.red)).isLessThan(0.02f)
            assertThat(abs(thinned.green - full.green)).isLessThan(0.02f)
            assertThat(abs(thinned.blue - full.blue)).isLessThan(0.02f)
        }
    }

    @Test
    fun `a flat card and a card with no ground left have nothing to paint`() {
        val card = colours.first()
        assertThat(card.ground(WidgetFinish.FLAT)).isNull()
        for (finish in finishes) assertThat(card.ground(finish, opacityPct = 0)).isNull()
    }

    /**
     * A calendar's colour is data: any colour a calendar app offers, black and white included. On
     * a finished card it is read wherever its event falls, so it keeps 3:1 against every colour
     * the finish paints. Black is the one that asked for both ends: it reads 3:1 against the lit
     * corner of a dark card as it is, from the dark side, and was left black on the rest of it.
     */
    @Test
    fun `a calendar's mark keeps its contrast on every colour a finish paints`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val calendars = listOf(
            0xFF000000, 0xFFFFFFFF, 0xFF0B8043, 0xFFD50000, 0xFFF6BF26, 0xFF3F51B5, 0xFF616161, 0xFF039BE5, 0xFF1A237E,
        ).map { it.toInt() }
        for (card in colours + surfaces) {
            for (finish in finishes) {
                val look = card.look.copy(finish = finish)
                val ground = checkNotNull(card.ground(finish))
                val palette = widgetPalette(context, look, card.dress).onGround(ground, look)
                for (argb in calendars) {
                    val mark = palette.mark(argb)
                    for (colour in ground.colors) {
                        assertWithMessage(
                            "$finish on ${card.name}: the mark of ${Integer.toHexString(argb)} on $colour",
                        )
                            .that(contrastRatio(mark, colour)).isAtLeast(2.95f)
                    }
                }
            }
        }
    }

    @Test
    fun `the thread's three pieces are the strip's own ends and run`() {
        val width = 890
        val radius = 28 * 2.625f
        val stroke = 2.625f
        for (top in listOf(true, false)) {
            val edge = WidgetGround.Edge(Color.White.copy(alpha = 0.26f), top)
            val strip = GroundPainter.paintEdge(edge, width, radius, stroke, alpha = 1f)
            val thread = GroundPainter.paintThread(edge, width, radius, stroke, alpha = 1f)
            val corner = thread.start.width
            assertThat(thread.end.width).isEqualTo(corner)
            assertThat(listOf(thread.start.height, thread.run.height, thread.end.height).toSet())
                .containsExactly(strip.height)

            fun slice(from: Int, columns: Int) = pixels(Bitmap.createBitmap(strip, from, 0, columns, strip.height))
            assertSamePicture(pixels(thread.start), slice(0, corner))
            assertSamePicture(pixels(thread.end), slice(width - corner, corner))
            // Every column of the run is the one the launcher stretches.
            val run = pixels(thread.run)
            for (x in corner until width - corner step 37) {
                val column = slice(x, 1)
                assertSamePicture(IntArray(column.size) { run[it * thread.run.width] }, column)
            }
            assertThat(run.any { Color(it).alpha > 0f }).isTrue()
        }
    }

    @Test
    fun `the thread weighs less than the ground it lies on`() {
        // A four-by-two card on a 2.6 density phone whose launcher rounds its cards by 28 dp.
        val width = (340 * 2.625f).roundToInt()
        val height = (189 * 2.625f).roundToInt()
        val card = colours.first()
        val ground = GroundPainter.paintGround(checkNotNull(card.ground(WidgetFinish.GLASS)), width, height, alpha = 1f)
        val edge = checkNotNull(card.ground(WidgetFinish.GLASS)?.edge)
        val strip = GroundPainter.paintEdge(edge, width, 28 * 2.625f, 2.625f, alpha = 1f)
        val thread = GroundPainter.paintThread(edge, width, 28 * 2.625f, 2.625f, alpha = 1f)
        val pieces = thread.start.byteCount + thread.run.byteCount + thread.end.byteCount
        // The whole strip is why the thread is carried in pieces: it outweighs the ground.
        assertThat(strip.byteCount).isGreaterThan(ground.byteCount)
        assertThat(pieces).isLessThan(ground.byteCount / 2)
        assertThat(pieces).isLessThan(strip.byteCount / 5)
    }

    @Test
    fun `a card narrower than two corners still gets a thread that fits it`() {
        val edge = WidgetGround.Edge(Color.White.copy(alpha = 0.26f), top = true)
        val thread = GroundPainter.paintThread(edge, widthPx = 40, radiusPx = 56f, strokePx = 2f, alpha = 1f)
        assertThat(thread.start.width + thread.end.width).isAtMost(40)
    }

    /** The card drawn as a launcher that reads in [direction] draws it, and the direction it took. */
    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun drawn(context: Context, look: WidgetLook, direction: Int): Pair<Bitmap, Int> = runBlocking {
        val size = Grants.FourByOne
        val density = context.resources.displayMetrics.density
        val views = GlanceRemoteViews().compose(context, size) {
            WordsWidgetContent(WidgetSamples.model(look))
        }.remoteViews
        val host = FrameLayout(context).apply { layoutDirection = direction }
        val card = views.apply(context, host)
        host.addView(card)
        val w = (size.width.value * density).roundToInt()
        val h = (size.height.value * density).roundToInt()
        host.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        host.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        host.draw(Canvas(bitmap))
        bitmap to card.layoutDirection
    }

    /**
     * How much lighter the card is where the thread crosses the diagonal of its corner than
     * beside it on the same row, where the other corner's piece would cross if the two were
     * set the wrong way round. [left] or right corner, top edge.
     */
    private fun threadOverGround(context: Context, card: Bitmap, left: Boolean): Float {
        val radius = context.resources.getDimension(WidgetCornerRes)
        val on = (radius * 0.293f).roundToInt()
        val beside = (radius * 0.707f).roundToInt()
        fun at(x: Int) = Color(card.getPixel(if (left) x else card.width - 1 - x, on)).luminance()
        return at(on) - at(beside)
    }

    /**
     * A card composed from the right sets a row's first piece on the right: the thread's two
     * ends, each in the other's corner, turned the wrong way (seen so, 1 Dec 2026, before the
     * whole strip was carried there: the thread stood 0.07 darker than the ground beside it,
     * where it stands 0.009 lighter).
     */
    @Test
    @Config(qualifiers = "ar-w411dp-h891dp-xhdpi")
    fun `where a card reads right to left the thread still follows both corners`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertThat(cardReadsRightToLeft(context)).isTrue()
        val (card, direction) = drawn(context, WidgetLook(finish = WidgetFinish.GLASS), View.LAYOUT_DIRECTION_RTL)
        // The launcher did lay the card out from the right, as on such a phone.
        assertThat(direction).isEqualTo(View.LAYOUT_DIRECTION_RTL)
        assertThat(threadOverGround(context, card, left = true)).isGreaterThan(THREAD_SEEN)
        assertThat(threadOverGround(context, card, left = false)).isGreaterThan(THREAD_SEEN)
    }

    @Test
    @Config(qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
    fun `the thread in three pieces follows both corners`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertThat(cardReadsRightToLeft(context)).isFalse()
        val (card, _) = drawn(context, WidgetLook(finish = WidgetFinish.GLASS), View.LAYOUT_DIRECTION_LTR)
        assertThat(threadOverGround(context, card, left = true)).isGreaterThan(THREAD_SEEN)
        assertThat(threadOverGround(context, card, left = false)).isGreaterThan(THREAD_SEEN)
    }

    /**
     * The same pixels, to a level of alpha or two: the antialiasing of the same curve rounds a
     * coverage differently in a strip of another width (32 against 33 of 255, at one pixel).
     */
    private fun assertSamePicture(actual: IntArray, expected: IntArray) {
        assertThat(actual.size).isEqualTo(expected.size)
        for (i in actual.indices) {
            val one = actual[i]
            val other = expected[i]
            if (abs((one ushr 24) - (other ushr 24)) > 2 ||
                (one ushr 24 > 0 && one and 0xFFFFFF != other and 0xFFFFFF)
            ) {
                assertWithMessage("pixel $i").that(Integer.toHexString(one)).isEqualTo(Integer.toHexString(other))
            }
        }
    }

    private companion object {
        /**
         * The least a card must change on average, pixel by pixel, to be another card: one and a
         * half times the 0.02 an eye tells apart side by side, over the whole card.
         */
        const val SEEN = 0.03

        /** The thread over the ground beside it, in luminance: about half of what it gives. */
        const val THREAD_SEEN = 0.004f
    }
}
