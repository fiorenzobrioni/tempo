package com.callbackdev.tempo.widget.agenda

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.callbackdev.tempo.core.domain.widget.AgendaFit
import com.callbackdev.tempo.core.domain.widget.AgendaForm
import com.callbackdev.tempo.core.domain.widget.AgendaPlan
import com.callbackdev.tempo.core.domain.widget.AgendaSpec
import com.callbackdev.tempo.core.domain.widget.CardAgenda
import com.callbackdev.tempo.core.domain.widget.CardFit
import com.callbackdev.tempo.core.domain.widget.CardFooter
import com.callbackdev.tempo.core.domain.widget.CardLine
import com.callbackdev.tempo.core.domain.widget.CardSummary
import com.callbackdev.tempo.core.domain.widget.HeaderPlan
import com.callbackdev.tempo.core.domain.widget.RowStyle
import com.callbackdev.tempo.core.domain.widget.SecondPlace
import com.callbackdev.tempo.core.domain.widget.TimeCell
import com.callbackdev.tempo.core.domain.widget.TimeColumn
import com.callbackdev.tempo.core.domain.widget.clockLineHeight
import com.callbackdev.tempo.core.domain.widget.fitLines
import com.callbackdev.tempo.core.domain.widget.lineHeight
import com.callbackdev.tempo.core.domain.widget.widthOf
import com.callbackdev.tempo.core.model.DateStyle
import com.callbackdev.tempo.core.model.EntryState
import com.callbackdev.tempo.widget.CardDate
import com.callbackdev.tempo.widget.CardMessage
import com.callbackdev.tempo.widget.CardModels
import com.callbackdev.tempo.widget.CardText
import com.callbackdev.tempo.widget.ClockFace
import com.callbackdev.tempo.widget.ClockPatterns
import com.callbackdev.tempo.widget.MessageContent
import com.callbackdev.tempo.widget.R
import com.callbackdev.tempo.widget.SecondClock
import com.callbackdev.tempo.widget.TempoWidgetReceiver
import com.callbackdev.tempo.widget.TextWeight
import com.callbackdev.tempo.widget.WidgetCard
import com.callbackdev.tempo.widget.WidgetCardPadding
import com.callbackdev.tempo.widget.WidgetCardPaddingSnug
import com.callbackdev.tempo.widget.WidgetContent
import com.callbackdev.tempo.widget.WidgetIntents
import com.callbackdev.tempo.widget.WidgetModel
import com.callbackdev.tempo.widget.WidgetPalette
import com.callbackdev.tempo.widget.WidgetSamples
import com.callbackdev.tempo.widget.balancedWidth
import com.callbackdev.tempo.widget.cardMessage
import com.callbackdev.tempo.widget.clockEm
import com.callbackdev.tempo.widget.clockViews
import com.callbackdev.tempo.widget.firstModel
import com.callbackdev.tempo.widget.fontScale
import com.callbackdev.tempo.widget.headerTap
import com.callbackdev.tempo.widget.linesWidth
import com.callbackdev.tempo.widget.measureWidgetLines
import com.callbackdev.tempo.widget.rememberWidgetModel
import com.callbackdev.tempo.widget.secondClock
import com.callbackdev.tempo.widget.textEm
import com.callbackdev.tempo.widget.textViews
import com.callbackdev.tempo.widget.widgetDressFor
import com.callbackdev.tempo.widget.widgetLocale

/**
 * «Agenda» (PLANNING.md §7, VISION.md): the concept's widget on the card. The clock is the
 * system's `TextClock`, the date under it is text; under them, or beside them, the rest of the day,
 * as many events as the card holds whole, then how many more. Never a scrolling list: a Glance `Column`,
 * its rows in groups, because Glance drops a container's eleventh child without a word.
 * `AgendaFit` (`:core:domain`) holds the forms and every number's reason.
 */
class AgendaWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(setOf(WidgetSamples.FourByTwo, WidgetSamples.FourByOne))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(0)
        val models = CardModels(context, appWidgetId)
        val first = firstModel(appWidgetId, models)
        provideContent {
            AgendaWidgetContent(rememberWidgetModel(appWidgetId, first) { models.load() }, appWidgetId)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { AgendaWidgetContent(WidgetSamples.model()) }
    }
}

class AgendaWidgetReceiver : TempoWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgendaWidget()
}

/** The whole card for [model] at [LocalSize], shared with the settings preview and the tests. */
@Composable
internal fun AgendaWidgetContent(model: WidgetModel, appWidgetId: Int = 0) {
    val context = LocalContext.current
    val size = LocalSize.current
    val dress =
        remember(model.settings.palette, model.settings.dynamicColor) { widgetDressFor(context, model.settings) }
    val parts = AgendaParts(context, model, size, appWidgetId)
    WidgetCard(
        model,
        dress,
        paddingHorizontal = parts.plan.sidePadding.dp,
        paddingVertical = if (parts.plan.snug) WidgetCardPaddingSnug else WidgetCardPadding,
    ) { palette ->
        when (parts.plan.form) {
            AgendaForm.CLOCK -> Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header(parts, palette)
            }

            AgendaForm.LINE -> Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = GlanceModifier.width(parts.headerWidth)) { Header(parts, palette) }
                Box(modifier = GlanceModifier.padding(start = AgendaFit.COLUMN_GAP.dp).defaultWeight()) {
                    Listing(parts, palette)
                }
            }

            AgendaForm.SIDE -> Row(modifier = GlanceModifier.fillMaxSize()) {
                Box(modifier = GlanceModifier.width(parts.headerWidth)) { Header(parts, palette) }
                Box(
                    modifier = GlanceModifier.padding(start = AgendaFit.COLUMN_GAP.dp).defaultWeight().fillMaxHeight(),
                ) {
                    Listing(parts, palette)
                }
            }

            AgendaForm.AGENDA -> Column(modifier = GlanceModifier.fillMaxSize()) {
                if (parts.plan.header != null) {
                    Header(parts, palette)
                    Spacer(modifier = GlanceModifier.height(AgendaFit.HEADER_GAP.dp))
                }
                Listing(parts, palette)
            }
        }
    }
}

/** Everything a form needs, measured once: the plan, the lines, what fits, and the words. */
private class AgendaParts(
    val context: Context,
    val model: WidgetModel,
    private val size: DpSize,
    val appWidgetId: Int,
) {
    val text = CardText(context, model)
    val scale = fontScale(context)
    val look = model.look
    val message: CardMessage? = cardMessage(context, model.content)
    val ready = model.content as? WidgetContent.Ready
    private val wholeCard: CardAgenda? = ready?.let { CardAgenda.of(it.agenda, look.showAllDay, look.showDaysAhead) }

    private val locale = context.widgetLocale()
    val timePatterns = ClockPatterns.time(locale, look.clockFormat ?: model.settings.clockFormat)

    /** The reader's date style first, then the shorter ones: a date is shortened before it is shrunk. */
    private val dates: List<CardDate> =
        DateStyle.entries.drop(text.dateStyle.ordinal).map { CardDate.of(model.now, locale, it) }
    private val dateEms = dates.map { textEm(context, it.text, ClockFace.MEDIUM.weight) }

    private val lines: List<CardLine> = wholeCard?.lines.orEmpty()

    /** A row's time as the inline column may print it, measured: its full form and its short one. */
    private fun cell(line: CardLine, startOnly: Boolean) = TimeCell(
        full = textEm(context, if (startOnly) text.start(line) else text.range(line), TextWeight.MEDIUM),
        short = textEm(context, text.short(line, startOnly), TextWeight.MEDIUM),
        allDay = line is CardLine.AllDay,
    )

    /** The inline rows' two time columns (ranges, starts) and the titles beside them, over [measured]. */
    private inner class Columns(measured: List<CardLine>) {
        private val events = measured.filter { it.isEvent }
        val rangeCells: Map<CardLine, TimeCell> = events.associateWith { cell(it, startOnly = false) }
        val startCells: Map<CardLine, TimeCell> = events.associateWith { cell(it, startOnly = true) }
        val range: TimeColumn = AgendaFit.timeColumn(rangeCells.values.toList())
        val start: TimeColumn = AgendaFit.timeColumn(startCells.values.toList())
        private fun across(line: CardLine) = startCells[line]?.let(start::spans) == true

        /** Where the all-day lines over their titles stand among the card's lines. */
        val spanning: Set<Int> = lines.indices.filter { across(lines[it]) }.toSet()

        /** The widest title beside a time: an all-day line across the list has the list's width. */
        val titleEm =
            events.filterNot(::across).maxOfOrNull { textEm(context, shortTitle(it), TextWeight.MEDIUM) } ?: 0f
    }

    /** The rest of today in a few words, line by line, for a side column under the date. */
    val summaryLines: List<String> = ready?.let { CardSummary.of(it.agenda) }?.let(text::summary).orEmpty()
    private val summaryEms = summaryLines.map { textEm(context, it, TextWeight.MEDIUM) }
    private val clockEm = clockEm(context, timePatterns, ClockFace.BOLD, model.now)

    /** The second clock, where this card shows one (step 8.5), and its widest line. */
    val second: SecondClock? = secondClock(context, model, timePatterns)
    private val secondEm = second?.let { clockEm(context, it.patterns, ClockFace.MEDIUM, model.now) } ?: 0f

    /** One layout of the card: its plan for [columns], its lines in order, and how many of them fit. */
    private inner class Pass(val columns: Columns, maxLines: Int) {
        val plan: AgendaPlan = AgendaFit.plan(
            AgendaSpec(
                width = size.width.value,
                height = size.height.value,
                fontScale = scale,
                clock = look.showClock,
                date = look.showDate,
                clockEm = clockEm,
                dateEms = dateEms,
                rangeEm = columns.range.em,
                startEm = columns.start.em,
                titleEm = columns.titleEm,
                lines = lines.size,
                spanning = columns.spanning,
                summaryEms = summaryEms,
                secondEm = secondEm,
            ),
        )

        /** The column the inline rows' times stand in; none where every row is stacked. */
        val column: TimeColumn?
            get() = when (plan.rowStyle) {
                RowStyle.INLINE_RANGE -> columns.range
                RowStyle.INLINE_START -> columns.start
                RowStyle.STACKED -> null
            }

        fun cellOf(line: CardLine): TimeCell? =
            (if (plan.rowStyle == RowStyle.INLINE_RANGE) columns.rangeCells else columns.startCells)[line]

        fun styleOf(line: CardLine): RowStyle {
            val cell = cellOf(line) ?: return plan.rowStyle
            return if (column?.spans(cell) == true) RowStyle.STACKED else plan.rowStyle
        }

        /** The card's lines; on a row, today's timed events before its all-day line ([CardAgenda.timedFirst]). */
        val card: CardAgenda? = if (plan.form == AgendaForm.LINE) wholeCard?.timedFirst() else wholeCard

        val fit: CardFit? = card?.let { agenda ->
            fitLines(
                maxLines = maxLines,
                agenda = agenda,
                heights = { line ->
                    AgendaFit.height(
                        line,
                        styleOf(line),
                        scale,
                        (line as? CardLine.Note)?.let { noteLines(it, plan) } ?: 1,
                    )
                },
                room = plan.listRoom,
                footerHeight = AgendaFit.footerHeight(scale),
            )
        }
    }

    /**
     * The card laid out twice. The first time every line of the week sets the time column; the
     * second only the lines that fitted, and it shows no more of them (a line past them was not
     * measured): a time further down, never drawn ("Day 3 of 4" under tomorrow on a four-by-two),
     * had widened the column for every title the card did show. Stacked rows have no column, and
     * keep the first layout.
     */
    private val pass: Pass = Pass(Columns(lines), MAX_LINES).let { first ->
        val shown = first.fit?.shown
        val card = first.card
        if (shown == null || card == null || first.plan.rowStyle == RowStyle.STACKED) {
            first
        } else {
            Pass(Columns(card.lines.take(shown)), shown)
        }
    }

    val plan: AgendaPlan = pass.plan
    val card: CardAgenda? = pass.card
    val fit: CardFit? = pass.fit

    /**
     * How [line] is set: as the list is, or over its titles across the list where it is an all-day
     * line whose label would widen the time column for every title ("Tutto il giorno").
     */
    fun styleOf(line: CardLine): RowStyle = pass.styleOf(line)

    /** An inline row's time: whole where the column holds it, else in fewer letters ("→ 11:00"). */
    fun inlineTime(line: CardLine): String {
        val startOnly = plan.rowStyle == RowStyle.INLINE_START
        val full = if (startOnly) text.start(line) else text.range(line)
        val cell = pass.cellOf(line) ?: return full
        return if (pass.column?.holdsFull(cell) != false) full else text.short(line, startOnly)
    }

    val headerWidth: Dp get() = (plan.header?.width ?: 0f).dp

    /**
     * The date as drawn and, over two lines, its width. Broken after its first word where both
     * lines fit the column ("Wednesday / 7 October": a day's number stays with its month); else
     * balanced, so the two lines are even and no word stands alone.
     */
    fun date(header: HeaderPlan): Pair<String, Dp?> {
        val date = dates[header.dateChoice]
        if (header.dateLines < 2) return date.text to null
        date.broken?.let { broken ->
            val width = linesWidth(context, broken, header.dateSp, TextWeight.MEDIUM)
            if (width <= header.width.dp) return broken to width
        }
        return date.text to
            balancedWidth(context, date.text, header.dateSp, header.width.dp, TextWeight.MEDIUM, header.dateLines)
    }
    val listWidth: Dp get() = plan.listWidth.dp

    /** The date's width on its one line, as measured: what it leaves the second clock beside it. */
    fun dateWidth(header: HeaderPlan): Dp = widthOf(dateEms[header.dateChoice], header.dateSp, scale).dp

    /** The second clock's width, as measured. */
    val secondWidth: Dp get() = widthOf(secondEm, AgendaFit.SECOND_SP, scale).dp

    /** The note's lines at the list's width, two at most. */
    fun noteLines(line: CardLine.Note, on: AgendaPlan = plan): Int =
        measuredLines(note(line, on), on).coerceIn(1, AgendaFit.NOTE_MAX_LINES)

    /**
     * The note as the list holds it whole: its sentence, or the one word «At a glance» says of the
     * same day where the sentence does not fit (a row, at the largest text sizes).
     */
    fun note(line: CardLine.Note, on: AgendaPlan = plan): String {
        val sentence = text.note(line.note)
        val lines = measuredLines(sentence, on)
        val whole = lines <= AgendaFit.NOTE_MAX_LINES && AgendaFit.noteHeight(lines, scale) <= on.listRoom
        return if (whole) sentence else context.getString(R.string.widget_free)
    }

    private fun measuredLines(note: String, on: AgendaPlan): Int =
        measureWidgetLines(context, note, AgendaFit.NOTE_SP, on.listWidth.dp, TextWeight.REGULAR)

    val timeColumn: Dp
        get() = AgendaFit.timeColumn(plan.rowStyle, pass.columns.range.em, pass.columns.start.em, scale).dp

    /** The title's room in a row: the list's width less the mark, and the time column beside it. */
    private fun titleWidth(style: RowStyle): Dp = if (style == RowStyle.STACKED) {
        listWidth - (AgendaFit.MARK_WIDTH + AgendaFit.MARK_GAP).dp
    } else {
        listWidth - AgendaFit.MARK_WIDTH.dp - timeColumn - AgendaFit.MARK_GAP.dp - AgendaFit.TIME_GAP.dp
    }

    /** A date's several all-day events as the first and a count ("Design Week +1"); any other line's title. */
    private fun shortTitle(line: CardLine): String {
        if (line !is CardLine.AllDay || line.entries.size < 2) return text.title(line)
        return "${text.title(line.entries.first().event)} ${moreCount(line)}"
    }

    private fun moreCount(line: CardLine.AllDay): String =
        context.getString(R.string.widget_more_count, line.entries.size - 1)

    /**
     * A row's title, and the count drawn apart after it. Several all-day events are named one
     * after the other where they all fit; else the first and "+1", the count set apart where the
     * title is cut, so the ellipsis never takes it (owner, 9 Oct 2026).
     */
    fun rowTitle(line: CardLine): Pair<String, String?> {
        val all = text.title(line)
        if (line !is CardLine.AllDay || line.entries.size < 2) return all to null
        val room = titleWidth(styleOf(line))
        if (fits(all, AgendaFit.TITLE_SP, TextWeight.MEDIUM, room)) return all to null
        val short = shortTitle(line)
        if (fits(short, AgendaFit.TITLE_SP, TextWeight.MEDIUM, room)) return short to null
        return text.title(line.entries.first().event) to moreCount(line)
    }

    val headerIntent =
        headerTap(
            context,
            appWidgetId,
            WidgetIntents.header(context, look.headerTap, model.doors, model.now.toInstant()),
        )

    private fun fits(text: String, sizeSp: Float, weight: TextWeight, width: Dp): Boolean =
        widthOf(textEm(context, text, weight), sizeSp, scale) <= width.value

    /**
     * A stacked row's time line: the range where the column holds it, its start where only that
     * fits, "→ 11:00" for "Until 11:00" where not even that does, and none on a column too narrow
     * for any (a headerless one-cell card): the title still says which event it is, and a time cut
     * in half would say a wrong one.
     */
    fun stackedTime(line: CardLine): String? {
        val room = listWidth - (AgendaFit.MARK_WIDTH + AgendaFit.MARK_GAP).dp
        return listOf(text.range(line), text.start(line), text.short(line, startOnly = true)).firstOrNull {
            fits(it, AgendaFit.TIME_SP, TextWeight.MEDIUM, room)
        }
    }

    /** The count of what did not fit, in as many words as the list's width holds: "2 more today", "2 more", "+2". */
    fun footer(footer: CardFooter): String {
        val count = when (footer) {
            is CardFooter.MoreToday -> footer.count
            is CardFooter.MoreLater -> footer.count
        }
        val short = context.resources.getQuantityString(R.plurals.widget_more_short, count, count)
        return listOf(text.footer(footer), short)
            .firstOrNull { fits(it, AgendaFit.FOOTER_SP, TextWeight.MEDIUM, listWidth) }
            ?: context.getString(R.string.widget_more_count, count)
    }
}

// --- The header --------------------------------------------------------------------------------

/**
 * The clock, the system's `TextClock`, over the date, each where the reader keeps it; in a
 * side column, the rest of the day in a few words under them.
 */
@Composable
private fun Header(parts: AgendaParts, palette: WidgetPalette) {
    val header: HeaderPlan = parts.plan.header ?: return
    val context = parts.context
    val frozen = parts.model.now.takeIf { parts.model.frozenClock }
    val centred = parts.plan.form == AgendaForm.CLOCK
    Column(horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start) {
        if (header.clockSp > 0f) {
            AndroidRemoteViews(
                remoteViews = clockViews(
                    context,
                    ClockFace.BOLD,
                    parts.timePatterns,
                    header.clockSp,
                    palette.primary,
                    1,
                    parts.headerIntent,
                    frozen,
                ),
                // Its own height, measured: a container Glance sizes alone may take its column's. Its
                // own width too beside a two-line date, whose balanced width would otherwise be the
                // column's, and the clock's container takes the column's width.
                modifier = GlanceModifier
                    .height(clockLineHeight(header.clockSp, parts.scale).dp)
                    .then(if (header.dateLines > 1) GlanceModifier.width(header.width.dp) else GlanceModifier),
            )
        }
        if (header.dateChoice >= 0) {
            val (text, twoLineWidth) = parts.date(header)
            // Beside the second clock the date's own width, measured: a container Glance sizes
            // alone takes its row's, and pushed the clock past the card's edge.
            val width = twoLineWidth ?: parts.dateWidth(header).takeIf { header.second == SecondPlace.BESIDE }
            val date: @Composable () -> Unit = {
                AndroidRemoteViews(
                    remoteViews = textViews(
                        context,
                        ClockFace.MEDIUM,
                        text,
                        header.dateSp,
                        if (header.clockSp > 0f) palette.secondary else palette.primary,
                        header.dateLines,
                        parts.headerIntent,
                    ),
                    modifier = GlanceModifier
                        .height((clockLineHeight(header.dateSp, parts.scale) * header.dateLines).dp)
                        .then(width?.let { GlanceModifier.width(it) } ?: GlanceModifier),
                )
            }
            if (header.second == SecondPlace.BESIDE) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    date()
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    SecondLine(parts, palette, beside = true)
                }
            } else {
                date()
            }
        }
        if (header.second == SecondPlace.UNDER) SecondLine(parts, palette, beside = false)
        parts.summaryLines.take(header.summaryLines).forEachIndexed { index, line ->
            // As wide as the column, as the clock's and the date's views are: a column whose lines
            // all fill it takes its widest line's width, and one line that only wraps its words
            // would set the column to its own and squeeze the clock (a 12-hour time was cut).
            Text(
                text = line,
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = AgendaFit.SUMMARY_SP.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth()
                    .then(if (index == 0) GlanceModifier.padding(top = AgendaFit.SUMMARY_TOP.dp) else GlanceModifier),
            )
        }
    }
}

/**
 * The second clock (step 8.5): the system's `TextClock` again, set to the city's zone, so it costs
 * nothing as the first does; quiet, at the list's size. Its touch is the header's.
 */
@Composable
private fun SecondLine(parts: AgendaParts, palette: WidgetPalette, beside: Boolean) {
    val second = parts.second ?: return
    // Under the clock or the date, with the air [AgendaFit] counted over it.
    if (!beside) Spacer(modifier = GlanceModifier.height(AgendaFit.SECOND_TOP.dp))
    AndroidRemoteViews(
        remoteViews = clockViews(
            parts.context,
            ClockFace.MEDIUM,
            second.patterns,
            AgendaFit.SECOND_SP,
            palette.secondary,
            1,
            parts.headerIntent,
            parts.model.now.takeIf { parts.model.frozenClock },
            second.zone,
        ),
        // Its own width beside the date, which its row would otherwise give the date; under it, the
        // column's, as the clock's: a width of its own there would set the column's and cut the clock.
        modifier = GlanceModifier
            .then(if (beside) GlanceModifier.width(parts.secondWidth) else GlanceModifier)
            .height(clockLineHeight(AgendaFit.SECOND_SP, parts.scale).dp),
    )
}

// --- The list ----------------------------------------------------------------------------------

/**
 * The lines that fit, in groups of [GROUP] (Glance drops the eleventh child of a container without
 * a word, so no container here holds more than ten), then the count of what did not fit; or, with
 * no day to list, the one message that stands in its place.
 */
@Composable
private fun Listing(parts: AgendaParts, palette: WidgetPalette) {
    val message = parts.message
    if (message != null) {
        MessageContent(message, palette, parts.listWidth, parts.plan.listRoom.dp)
        return
    }
    val card = parts.card ?: return
    val fit = parts.fit ?: return
    val shown = card.lines.take(minOf(fit.shown, MAX_LINES))
    val centred = parts.plan.form == AgendaForm.LINE
    Column(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = if (centred) Alignment.CenterVertically else Alignment.Top,
    ) {
        shown.chunked(GROUP).forEach { group ->
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                group.forEach { line -> Line(parts, palette, line) }
            }
        }
        fit.footer?.let { footer ->
            Text(
                text = parts.footer(footer),
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = AgendaFit.FOOTER_SP.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = AgendaFit.FOOTER_TOP.dp),
            )
        }
    }
}

@Composable
private fun Line(parts: AgendaParts, palette: WidgetPalette, line: CardLine) {
    when (line) {
        is CardLine.Heading -> Text(
            text = parts.text.heading(line.date),
            style = TextStyle(
                color = palette.secondaryInk,
                fontSize = AgendaFit.HEADING_SP.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.padding(top = AgendaFit.HEADING_TOP.dp, bottom = AgendaFit.ROW_GAP.dp),
        )

        is CardLine.Note -> Text(
            text = parts.note(line),
            style = TextStyle(
                color = palette.secondaryInk,
                fontSize = AgendaFit.NOTE_SP.sp,
                fontWeight = FontWeight.Normal,
            ),
            maxLines = parts.noteLines(line),
            modifier = GlanceModifier.padding(bottom = AgendaFit.ROW_GAP.dp),
        )

        is CardLine.AllDay, is CardLine.Timed -> EventRow(parts, palette, line)
    }
}

/**
 * An event: the calendar's colour as a mark (data, never a role: it never paints the words), the
 * time, the title on one line. The one under way says when it ends, in the strong ink; a touch
 * opens what the reader chose for this card, and the row reads as one sentence.
 */
@Composable
private fun EventRow(parts: AgendaParts, palette: WidgetPalette, line: CardLine) {
    val context = parts.context
    // A date's all-day events share the first one's mark; together, a touch opens Tempo's day.
    val event = when (line) {
        is CardLine.AllDay -> line.entries.first().event
        is CardLine.Timed -> line.entry.event
        else -> return
    }
    val single = line !is CardLine.AllDay || line.entries.size == 1
    val underWay = line is CardLine.Timed && line.entry.state == EntryState.UNDER_WAY
    val calendars = (parts.model.content as? WidgetContent.Ready)?.calendars.orEmpty()
    val mark = palette.mark(event.color ?: calendars[event.calendarId]?.color)
    val tap = if (single) {
        WidgetIntents.event(
            context,
            parts.look.eventTap,
            parts.model.doors,
            event,
        )
    } else {
        WidgetIntents.tempo(context)
    }
    val description = parts.text.describe(line, calendars)
    val style = parts.styleOf(line)
    val timeText = when (style) {
        RowStyle.INLINE_START, RowStyle.INLINE_RANGE -> parts.inlineTime(line)
        RowStyle.STACKED -> parts.stackedTime(line)
    }
    val timeStyle = TextStyle(
        color = if (underWay) palette.primaryInk else palette.secondaryInk,
        fontSize = AgendaFit.TIME_SP.sp,
        fontWeight = if (underWay) FontWeight.Medium else FontWeight.Normal,
    )
    val titleStyle =
        TextStyle(color = palette.primaryInk, fontSize = AgendaFit.TITLE_SP.sp, fontWeight = FontWeight.Medium)
    val (title, count) = parts.rowTitle(line)
    val scale = parts.scale
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(bottom = AgendaFit.ROW_GAP.dp)
            .then(if (tap != null) GlanceModifier.clickable(actionStartActivity(tap)) else GlanceModifier)
            .semantics { contentDescription = description },
    ) {
        val markHeight = if (style == RowStyle.STACKED) {
            lineHeight(AgendaFit.TIME_SP, scale) + lineHeight(AgendaFit.TITLE_SP, scale) - MARK_INSET * 2
        } else {
            lineHeight(AgendaFit.TITLE_SP, scale) - MARK_INSET * 2
        }
        Box(
            modifier = GlanceModifier
                .width(AgendaFit.MARK_WIDTH.dp)
                .height(markHeight.dp)
                .cornerRadius(MARK_CORNER)
                .background(ColorProvider(mark)),
        ) {}
        if (style == RowStyle.STACKED) {
            Column(modifier = GlanceModifier.padding(start = AgendaFit.MARK_GAP.dp).defaultWeight()) {
                if (timeText != null) Text(text = timeText, style = timeStyle, maxLines = 1)
                Row(modifier = GlanceModifier.fillMaxWidth()) { RowTitle(title, count, titleStyle) }
            }
        } else {
            Text(
                text = timeText.orEmpty(),
                style = timeStyle,
                maxLines = 1,
                modifier = GlanceModifier.padding(
                    start = AgendaFit.MARK_GAP.dp,
                ).width(parts.timeColumn + AgendaFit.MARK_GAP.dp),
            )
            Row(modifier = GlanceModifier.padding(start = AgendaFit.TIME_GAP.dp).defaultWeight()) {
                RowTitle(title, count, titleStyle)
            }
        }
    }
}

/** A row's title on its one line, and the count of the date's other all-day events after it. */
@Composable
private fun RowScope.RowTitle(title: String, count: String?, style: TextStyle) {
    Text(
        text = title,
        style = style,
        maxLines = 1,
        modifier = if (count != null) GlanceModifier.defaultWeight() else GlanceModifier,
    )
    if (count != null) {
        Text(text = count, style = style, maxLines = 1, modifier = GlanceModifier.padding(start = COUNT_GAP))
    }
}

/** Rows per group: five, so a list and its footer never pass Glance's ten children. */
private const val GROUP = 5

/** A card never lists more than this, whatever its height: eight groups and the footer. */
private const val MAX_LINES = 40

private const val MARK_INSET = 2f
private val COUNT_GAP = 4.dp
private val MARK_CORNER = 2.dp
