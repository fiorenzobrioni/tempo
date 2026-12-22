package com.callbackdev.tempo.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.util.SizeF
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
import com.callbackdev.tempo.core.designsystem.theme.oklchChroma
import com.callbackdev.tempo.core.designsystem.theme.oklchLightness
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
        pixels(GroundPainter.paintGround(checkNotNull(card.ground(finish)), width, height, alpha = 1f, scale = PIXELS))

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
    fun `the thread's pieces weigh a fraction of the strip they are cut from`() {
        // A four-by-two card on a 2.6 density phone whose launcher rounds its cards by 28 dp.
        val width = (340 * 2.625f).roundToInt()
        val edge = checkNotNull(colours.first().ground(WidgetFinish.GLASS)?.edge)
        val strip = GroundPainter.paintEdge(edge, width, 28 * 2.625f, 2.625f, alpha = 1f)
        val thread = GroundPainter.paintThread(edge, width, 28 * 2.625f, 2.625f, alpha = 1f)
        val pieces = thread.start.byteCount + thread.run.byteCount + thread.end.byteCount
        assertThat(pieces).isLessThan(strip.byteCount / 5)
    }

    /**
     * What the owner saw on the phone (22 Dec 2026): a greyish stripe a third of the way down a
     * pane, and an edge at it. Down a pane nothing may turn back, not its lightness nor its colour,
     * and no stretch may meet the next at a corner.
     */
    @Test
    fun `a pane of glass runs from its head to its foot without a stripe`() {
        for (card in colours) {
            val stops = checkNotNull(card.ground(WidgetFinish.GLASS)?.linear).stops.map { it.second }
            val steps = stops.map { oklchLightness(it) }.zipWithNext { above, below -> above - below }
            assertWithMessage("${card.name} turns back: $steps").that(steps.all { it > 0f }).isTrue()
            // The colour goes with the light, one way, a rounding of eight bits aside.
            val pales = stops.map { oklchChroma(it) }.zipWithNext { above, below -> above - below }
            assertWithMessage("${card.name} pales and comes back: $pales").that(pales.all { it > -0.002f }).isTrue()
            val corner = steps.zipWithNext { one, next -> abs(one - next) }.max()
            assertWithMessage("${card.name} has a corner of $corner").that(corner < 0.004f).isTrue()
        }
    }

    /**
     * Rounded to eight bits a pane is some forty flat strips; painted with grain, the average of a
     * row is the colour that row should have, so no strip has an edge to see. At any opacity: a
     * thinned card is rounded once too. All three channels, on a card whose red and blue are far
     * apart: exchanged, they would move a card as far from its flat self as a finish does.
     */
    @Test
    fun `the grain keeps every row at its own colour, not at the nearest of forty`() {
        val card = colours.maxBy { abs(it.flat.red - it.flat.blue) }
        val stops = checkNotNull(card.ground(WidgetFinish.GLASS)?.linear).stops
        val width = 893
        val height = 437
        for (alpha in listOf(1f, 0.6f)) {
            val ground = checkNotNull(card.ground(WidgetFinish.GLASS))
            val painted = pixels(GroundPainter.paintGround(ground, width, height, alpha))
            // Back to the level the bitmap keeps, already times the alpha: read as a colour it is
            // rounded once more, by the reading and not by the painter.
            val kept = IntArray(256) { (it * alpha).roundToInt() }
            for ((shift, channel) in listOf<Pair<Int, (Color) -> Float>>(
                16 to { it.red },
                8 to { it.green },
                0 to { it.blue },
            )) {
                var worst = 0.0
                for (y in 0 until height) {
                    val at = (y + 0.5f) / height
                    val next = stops.indexOfFirst { it.first >= at }.coerceAtLeast(1)
                    val (from, above) = stops[next - 1]
                    val (to, below) = stops[next]
                    val due = channel(above) + (channel(below) - channel(above)) * (at - from) / (to - from)
                    val row =
                        (0 until width).sumOf { kept[(painted[y * width + it] shr shift) and 0xFF] } / width.toDouble()
                    worst = maxOf(worst, abs(row - due * 255 * alpha))
                }
                // Rounded to the nearest level, a row is up to half a level off all along it.
                assertWithMessage("at $alpha channel $shift is $worst levels off a row").that(worst < 0.1).isTrue()
            }
        }
    }

    @Test
    fun `the same card is painted the same twice`() {
        val ground = checkNotNull(colours.first().ground(WidgetFinish.AURORA))
        fun painted() = pixels(GroundPainter.paintGround(ground, 200, 100, alpha = 0.8f)).toList()
        assertThat(painted()).isEqualTo(painted())
    }

    @Test
    fun `the grounds of one update share their weight, the upright one first`() {
        val upright = 893 to 496
        val onItsSide = 1640 to 340
        val both = listOf(onItsSide, upright)
        // A phone's four-by-two is painted at its own pixels, in whatever order the sizes come.
        assertThat(groundScale(upright.first, upright.second, both)).isEqualTo(1)
        assertThat(groundScale(onItsSide.first, onItsSide.second, both)).isEqualTo(2)
        assertThat(groundScale(onItsSide.first, onItsSide.second, listOf(onItsSide))).isEqualTo(1)
        // Outside a home screen no size is named, and the card is the whole update.
        assertThat(groundScale(upright.first, upright.second, emptyList())).isEqualTo(1)
        // Whatever a launcher may ask for, together they stay near the budget.
        val many = listOf(upright, onItsSide, 1080 to 1200, 2000 to 1100)
        val weight = many.sumOf { (w, h) -> groundScale(w, h, many).let { (w / it) * (h / it) * 4 } }
        assertThat(weight).isLessThan(GROUND_BYTES * 16 / 10)
    }

    @Test
    fun `an update's sizes are the launcher's, or the card upright and on its side`() {
        val named = Bundle().apply {
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(340f, 189f), SizeF(600f, 130f)),
            )
        }
        assertThat(cardSizesPx(named, 2f)).isEqualTo(listOf(680 to 378, 1200 to 260))
        val sides = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 600)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 189)
        }
        assertThat(cardSizesPx(sides, 2f)).isEqualTo(listOf(680 to 378, 1200 to 260))
        assertThat(cardSizesPx(Bundle(), 2f)).isEqualTo(emptyList<Pair<Int, Int>>())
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

        /** The scale the whole-card measures are taken at: an average needs no more pixels than that. */
        const val PIXELS = 4

        /** The thread over the ground beside it, in luminance: about half of what it gives. */
        const val THREAD_SEEN = 0.004f
    }
}
