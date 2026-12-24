package com.callbackdev.tempo.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.callbackdev.tempo.core.designsystem.theme.TempoMotion
import com.callbackdev.tempo.core.designsystem.theme.reducedMotion
import com.callbackdev.tempo.core.domain.calendar.markAlpha
import com.callbackdev.tempo.core.domain.calendar.markColor
import com.callbackdev.tempo.core.domain.widget.DialArc
import com.callbackdev.tempo.core.domain.widget.DialArcs
import com.callbackdev.tempo.core.domain.widget.DialFade
import com.callbackdev.tempo.core.domain.widget.DialGeometry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The «At a glance» card's dial, on Today (PLANNING.md §15, 9 Oct 2026): a clock face in the launcher
 * icon's ring, with what is left of today as arcs on it ([DialArcs]) and the hands at [faceMinutes]
 * (minutes from twelve o'clock, 0 until 720). The card's face ([DialGeometry]: the same ring, the
 * same hands' lengths), drawn finer: on a home screen the card is the only clock and is read
 * from afar; here it stands beside the time in figures, and at the card's weight it was a second
 * clock as loud as the first (the owner's review, PLANNING.md §15, 10 Nov 2026).
 *
 * The face is a disc of the page's surface, whatever the dial stands on: on the hero's ground
 * (PLANNING.md §15, 26 Nov 2026) it is the one place the page shows through, and the clock reads
 * as a thing on that ground and not a drawing in it. On the page itself the disc is the page.
 *
 * Every arc is its event's calendar colour as a mark (stepped to 3:1 against [ground],
 * [markColor]), so the ring says which calendar an event is, as the list's bars do under it; an
 * arc with no colour known is the page's ink. What is next is that colour in full; what comes
 * after it is quiet, faded only as far as the ratio allows ([markAlpha]: [dialMark]). The event
 * under way alone is in the accent, which on the page means now and nothing else: given to what
 * was next too, one event had two colours, blue on the ring and its calendar's in the list
 * (PLANNING.md §15, 24 Dec 2026). The focus, under way or next, is drawn last. The cards keep their
 * own inks. An arc the window cut fades out at that end ([DialFade]): the event goes on. With no
 * arc the face is drawn all the same, its ring empty, while the page has a reason for it.
 *
 * When the face appears the hands wind forward from twelve to now and the arcs draw themselves,
 * together, in one short movement; after that the hands move with the page's minute ticker, on
 * a spring, always forward (never back round the face at the hour). Under reduced motion every
 * movement is a plain jump. A picture to a screen reader: [description] says what it shows.
 *
 * @param ground what the dial stands on: the page's surface, or the hero's ground on Today.
 */
@Composable
fun DayDial(
    faceMinutes: Float,
    arcs: List<DialArc>,
    description: String,
    modifier: Modifier = Modifier,
    ground: Color = MaterialTheme.colorScheme.surface,
) {
    val reduced = reducedMotion()
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) sweep.snapTo(1f) else sweep.animateTo(1f, tween(ENTRANCE_MILLIS, easing = FastOutSlowInEasing))
    }
    val hour = rememberHand(faceMinutes / DialArcs.FACE_MINUTES, reduced)
    val minute = rememberHand((faceMinutes % MINUTES_PER_HOUR) / MINUTES_PER_HOUR, reduced)
    val scheme = MaterialTheme.colorScheme
    val face = scheme.surface
    val around = ground.toArgb()
    val marks =
        remember(arcs, around, face, scheme.onSurface) {
            arcs.map { arc ->
                val color = arc.color ?: scheme.onSurface.toArgb()
                if (arc.focus) Color(markColor(color, around)) else dialMark(color, around, face.toArgb())
            }
        }
    val inks = DialInks(
        face = face,
        track = scheme.onSurface.copy(alpha = TRACK_ALPHA),
        now = scheme.primary,
        dots = scheme.onSurface.copy(alpha = DOTS_ALPHA),
        hands = scheme.onSurface,
    )
    Canvas(modifier.aspectRatio(1f).clearAndSetSemantics { contentDescription = description }) {
        drawFace(arcs, marks, sweep.value, inks)
        drawHands(hour.value, minute.value, inks.hands)
    }
}

/**
 * A quiet arc's ink: the colour [argb] (a calendar's, or the page's ink for an event with none)
 * stepped to 3:1 against [ground] and drawn over [face] as faint as that ratio allows. The ring
 * is at the face's rim, so an arc has the face on one side and the ground on the other: of the
 * two the ground is the nearer to any mark (darker than the page in the light, lighter in the
 * dark), and an arc that reads against it reads against the face.
 */
internal fun dialMark(argb: Int, ground: Int, face: Int): Color {
    val mark = markColor(argb, ground)
    return Color(mark).copy(alpha = markAlpha(mark, ground, OTHER_ALPHA, over = face))
}

/**
 * A hand's position in turns, animated and never unwound: a target that passed twelve is reached
 * by going on round, so the minute hand at the hour turns through twelve rather than back.
 * The first target is reached from twelve, with the arcs' entrance.
 */
@Composable
private fun rememberHand(turns: Float, reduced: Boolean): Animatable<Float, *> {
    val hand = remember { Animatable(0f) }
    var unwound by remember { mutableFloatStateOf(0f) }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(turns, reduced) {
        val forward = ((turns - unwound % 1f) + 1f) % 1f
        unwound += forward
        when {
            reduced -> hand.snapTo(unwound)
            !entered -> hand.animateTo(unwound, tween(ENTRANCE_MILLIS, easing = FastOutSlowInEasing))
            else -> hand.animateTo(unwound, TempoMotion.spatial())
        }
        entered = true
    }
    return hand
}

private class DialInks(val face: Color, val track: Color, val now: Color, val dots: Color, val hands: Color)

private fun DrawScope.drawFace(arcs: List<DialArc>, marks: List<Color>, progress: Float, inks: DialInks) {
    val side = size.minDimension
    val stroke = side * STROKE
    val inset = stroke / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val topLeft = Offset(center.x - side / 2f + inset, center.y - side / 2f + inset)
    val oval = Size(side - stroke, side - stroke)
    drawCircle(inks.face, radius = side / 2f, center = center)
    drawArc(inks.track, 0f, FULL_TURN, useCenter = false, topLeft = topLeft, size = oval, style = Stroke(stroke))
    // A round cap reaches half the stroke past each end: the arc is shortened by as much, so it
    // begins and ends where the event does, down to a dot for a moment.
    val capDegrees = (inset / (side / 2f - inset)) * DEGREES_PER_RADIAN
    val round = Stroke(stroke, cap = StrokeCap.Round)
    arcs.forEachIndexed { index, arc ->
        val start = arc.from / DialArcs.FACE_MINUTES * FULL_TURN - QUARTER_TURN + capDegrees
        val sweep = (arc.sweep * progress / DialArcs.FACE_MINUTES * FULL_TURN - capDegrees * 2).coerceAtLeast(MIN_SWEEP)
        val color = if (arc.underWay) inks.now else marks[index]
        if (arc.cutAtStart || arc.cutAtEnd) {
            drawFading(arc, color, start, sweep, capDegrees, center, topLeft, oval, round)
        } else {
            drawArc(color, start, sweep, useCenter = false, topLeft = topLeft, size = oval, style = round)
        }
    }
    repeat(QUARTERS) { quarter ->
        val angle = quarter * QUARTER_TURN * RADIANS_PER_DEGREE
        drawCircle(
            color = inks.dots,
            radius = maxOf(side * DialGeometry.DOT_SIZE, density),
            center = Offset(
                center.x + side * DialGeometry.DOT_RADIUS * sin(angle),
                center.y - side * DialGeometry.DOT_RADIUS * cos(angle),
            ),
        )
    }
}

/**
 * A cut arc, its ink fading along it ([DialFade]). A sweep gradient starts at three o'clock, so the
 * face is turned to put the arc's first cap just past it: the gradient then runs along the arc in
 * one piece, wherever on the face the arc is.
 */
private fun DrawScope.drawFading(
    arc: DialArc,
    color: Color,
    start: Float,
    sweep: Float,
    capDegrees: Float,
    center: Offset,
    topLeft: Offset,
    oval: Size,
    style: Stroke,
) {
    val extent = sweep + capDegrees * 2
    val stops = DialFade.stops(extent, arc.cutAtStart, arc.cutAtEnd).map { (share, alpha) ->
        (FADE_LEAD + share * extent) / FULL_TURN to color.copy(alpha = color.alpha * alpha)
    }
    rotate(start - capDegrees - FADE_LEAD, pivot = center) {
        drawArc(
            brush = Brush.sweepGradient(*stops.toTypedArray(), center = center),
            startAngle = FADE_LEAD + capDegrees,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = oval,
            style = style,
        )
    }
}

private fun DrawScope.drawHands(hourTurns: Float, minuteTurns: Float, ink: Color) {
    val side = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    fun hand(turns: Float, length: Float, width: Float) {
        val angle = turns * FULL_TURN * RADIANS_PER_DEGREE
        // The rounded end sits inside the length, as the card's drawables: the line stops a half width short.
        val reach = side * length - side * width / 2f
        drawLine(
            color = ink,
            start = center,
            end = Offset(center.x + reach * sin(angle), center.y - reach * cos(angle)),
            strokeWidth = side * width,
            cap = StrokeCap.Round,
        )
    }
    hand(hourTurns, DialGeometry.HOUR_LENGTH, HOUR_WIDTH)
    hand(minuteTurns, DialGeometry.MINUTE_LENGTH, MINUTE_WIDTH)
    drawCircle(ink, radius = side * CAP, center = center)
}

/** The page's face, as shares of its side: about two thirds of the card's ring and half its hands. */
private const val STROKE = 0.058f
private const val HOUR_WIDTH = 0.036f
private const val MINUTE_WIDTH = 0.026f
private const val CAP = 0.03f

private const val ENTRANCE_MILLIS = 700
private const val MINUTES_PER_HOUR = 60f
private const val TRACK_ALPHA = 0.14f
private const val OTHER_ALPHA = 0.45f
private const val DOTS_ALPHA = 0.45f
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val QUARTERS = 4
private const val MIN_SWEEP = 0.1f

/** Where a fading arc's first cap starts once the face is turned: clear of the gradient's seam. */
private const val FADE_LEAD = 1f
private const val DEGREES_PER_RADIAN = (180 / PI).toFloat()
private const val RADIANS_PER_DEGREE = (PI / 180).toFloat()
