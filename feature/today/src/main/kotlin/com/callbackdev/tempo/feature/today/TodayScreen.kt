package com.callbackdev.tempo.feature.today

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getTextLayoutResult
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.tempo.core.calendar.CalendarAccess
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.core.calendar.ClockApp
import com.callbackdev.tempo.core.designsystem.components.AgendaAllDayRow
import com.callbackdev.tempo.core.designsystem.components.AgendaBarWidth
import com.callbackdev.tempo.core.designsystem.components.AgendaEventRow
import com.callbackdev.tempo.core.designsystem.components.AgendaRowEdge
import com.callbackdev.tempo.core.designsystem.components.COVER_TAG
import com.callbackdev.tempo.core.designsystem.components.CalendarBar
import com.callbackdev.tempo.core.designsystem.components.CalendarDot
import com.callbackdev.tempo.core.designsystem.components.CalendarPermissionCard
import com.callbackdev.tempo.core.designsystem.components.DayDial
import com.callbackdev.tempo.core.designsystem.components.DayHeading
import com.callbackdev.tempo.core.designsystem.components.DayName
import com.callbackdev.tempo.core.designsystem.components.LocalGlowingEvent
import com.callbackdev.tempo.core.designsystem.components.LocalTimeColumn24
import com.callbackdev.tempo.core.designsystem.components.MonthDays
import com.callbackdev.tempo.core.designsystem.components.MonthGridEdge
import com.callbackdev.tempo.core.designsystem.components.MonthWeekdays
import com.callbackdev.tempo.core.designsystem.components.MonthWeeks
import com.callbackdev.tempo.core.designsystem.components.NameDoor
import com.callbackdev.tempo.core.designsystem.components.NewEventFab
import com.callbackdev.tempo.core.designsystem.components.REVEAL_MILLIS
import com.callbackdev.tempo.core.designsystem.components.RevealItem
import com.callbackdev.tempo.core.designsystem.components.StatusCard
import com.callbackdev.tempo.core.designsystem.components.StatusTone
import com.callbackdev.tempo.core.designsystem.components.agendaStartTime
import com.callbackdev.tempo.core.designsystem.components.agendaTimeColumn
import com.callbackdev.tempo.core.designsystem.components.glows
import com.callbackdev.tempo.core.designsystem.format.AgendaText
import com.callbackdev.tempo.core.designsystem.format.DateTimeText
import com.callbackdev.tempo.core.designsystem.format.SentenceText
import com.callbackdev.tempo.core.designsystem.format.TimeParts
import com.callbackdev.tempo.core.designsystem.format.rememberAgendaText
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons
import com.callbackdev.tempo.core.designsystem.theme.GroupShape
import com.callbackdev.tempo.core.designsystem.theme.PageGutter
import com.callbackdev.tempo.core.designsystem.theme.ScreenMargin
import com.callbackdev.tempo.core.designsystem.theme.TempoMotion
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.designsystem.theme.TwoPanes
import com.callbackdev.tempo.core.designsystem.theme.padding
import com.callbackdev.tempo.core.designsystem.theme.pageGutter
import com.callbackdev.tempo.core.designsystem.theme.reducedMotion
import com.callbackdev.tempo.core.designsystem.theme.tabular
import com.callbackdev.tempo.core.designsystem.theme.twoPanes
import com.callbackdev.tempo.core.domain.clock.SecondZone
import com.callbackdev.tempo.core.domain.clock.newEventIn
import com.callbackdev.tempo.core.domain.clock.nextHalfHour
import com.callbackdev.tempo.core.domain.month.MonthGrid
import com.callbackdev.tempo.core.domain.today.AgendaSection
import com.callbackdev.tempo.core.domain.today.AgendaSections
import com.callbackdev.tempo.core.domain.today.AlarmDay
import com.callbackdev.tempo.core.domain.today.DaySummary
import com.callbackdev.tempo.core.domain.today.EventKey
import com.callbackdev.tempo.core.domain.today.Timeline
import com.callbackdev.tempo.core.domain.today.TimelineItem
import com.callbackdev.tempo.core.domain.widget.DialArc
import com.callbackdev.tempo.core.domain.widget.DialArcs
import com.callbackdev.tempo.core.domain.widget.WordsDay
import com.callbackdev.tempo.core.model.Agenda
import com.callbackdev.tempo.core.model.AgendaDay
import com.callbackdev.tempo.core.model.AllDayEntry
import com.callbackdev.tempo.core.model.AttendeeStatus
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.CalendarPermission
import com.callbackdev.tempo.core.model.DateStyle
import com.callbackdev.tempo.core.model.EntryState
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FreeGap
import com.callbackdev.tempo.core.model.TimedEntry
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime
import java.util.Locale
import com.callbackdev.tempo.core.designsystem.R as DesignR

@Composable
fun TodayRoute(
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenMonth: (LocalDate?) -> Unit,
    onWriteEvent: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The current month stands beside the clock in two panes only, and only there are its dates
    // read (PLANNING.md §11, step 10.4): said before the first read, and again if the window changes.
    val showsMonth = twoPanes() != null
    SideEffect { viewModel.showMonth(showsMonth) }
    val activity = LocalActivity.current
    val context = LocalContext.current
    val asked = state?.settings?.askedCalendarPermission ?: false
    var permission by remember { mutableStateOf(CalendarPermission.ASKABLE) }
    val refreshPermission = {
        permission = activity?.let { CalendarAccess.permission(it, asked) } ?: CalendarPermission.ASKABLE
    }
    // Back on the page: the permission, the calendars and the calendar app may all have changed.
    LifecycleResumeEffect(asked) {
        refreshPermission()
        viewModel.reread()
        onPauseOrDispose { }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onPermissionAnswered()
        refreshPermission()
    }
    // The calendar app opens on top of Tempo; whatever it does on Save or Back is its own, and
    // the change is on this page when the reader is back (CalendarChanges, PLANNING.md §4.5).
    val launch: (Intent) -> Unit = { intent -> runCatching { context.startActivity(intent) } }
    val current = state
    if (current == null) {
        Surface(Modifier.fillMaxSize()) { }
        return
    }
    TodayScreen(
        state = current,
        permission = permission,
        actions = TodayActions(
            openSettings = onOpenSettings,
            openMonth = onOpenMonth,
            askPermission = { ask.launch(CalendarAccess.PERMISSION) },
            openAppSettings = {
                val page = Uri.fromParts("package", context.packageName, null)
                launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
            },
            openEvent = { launch(CalendarIntents.view(it)) },
            newEvent = { begin, end ->
                viewModel.onNewEventOpened()
                launch(CalendarIntents.insert(begin, end))
            },
            writeEvent = {
                // The sheet stands over this page, which is paused under it, not stopped: back on
                // the page, the event saved from the sheet is found and glows, as after the
                // calendar app's own new event.
                viewModel.onNewEventOpened()
                onWriteEvent()
            },
            openDay = { launch(CalendarIntents.openDay(it)) },
            openClock = { current.doors.clockPackage?.let { ClockApp.open(context, it) }?.let(launch) },
            openGuide = {
                viewModel.onTipSeen()
                onOpenGuide()
            },
            dismissTip = viewModel::onTipSeen,
            revealed = viewModel::onRevealed,
        ),
    )
}

/** What the page can ask for, as functions: the screen is a plain composable a test can draw. */
class TodayActions(
    val openSettings: () -> Unit = {},
    /**
     * The month, Tempo's own page, on a date: from the name of a day ahead and, on a large screen,
     * from a date of the month under the clock. On today (null) from the button beside the
     * settings', and from that month's name.
     */
    val openMonth: (LocalDate?) -> Unit = {},
    val askPermission: () -> Unit = {},
    val openAppSettings: () -> Unit = {},
    val openEvent: (EventInstance) -> Unit = {},
    /** A new event from its start to its end, in the calendar app. */
    val newEvent: (begin: Instant, end: Instant) -> Unit = { _, _ -> },
    /** Tempo's own field, where the reader writes the event in words: the new-event button's touch. */
    val writeEvent: () -> Unit = {},
    val openDay: (Instant) -> Unit = {},
    /** The phone's clock app, by its front door: from the time, and from the alarm's line. */
    val openClock: () -> Unit = {},
    /** The guide, from the first day's tip: the tip is then seen. */
    val openGuide: () -> Unit = {},
    val dismissTip: () -> Unit = {},
    /** The event the reader made is being brought into view: the state need not say it again. */
    val revealed: () -> Unit = {},
)

/**
 * Today (VISION.md, Today; PLANNING.md §11 Phase 3, reviewed on 9 Oct, 10 Nov and 26 Nov 2026,
 * §15): the date and the page's two doors on top, the time as the hero, beside it the day's clock
 * face while today has something left to put on its ring, the day in one sentence, the next
 * alarm; then today's events, with the past folded and "now" said once (the event under way on
 * the accent's ground, or a line while nothing is); then the days ahead, each under its name:
 * tomorrow in full, the rest of the week a line an event, and a run of empty days said once. The
 * new-event button is its icon, at the bottom corner; back from it, the event made is brought
 * into view and glows once. The first day, a tip under the hero says how to read the dial (step
 * 8.6).
 *
 * The page has two grounds, one for each of its subjects (step 10.2): the clock's, a tone of the
 * page under the hero up to the screen's top edge, and the calendar's, the page itself. One
 * accent on the calendar's side means now, and the one warm note is the new-event button.
 *
 * On a large screen (a tablet, a foldable open at 840 dp and up; step 8.7) the page stands in two
 * panes, each scrolling on its own: the hero, with a larger dial, today's all-day events and the
 * tip on the leading side, the whole pane the clock's ground, and under them the current month, a
 * way in to the month's page (step 10.5, [MonthCard]); the agenda on the trailing one, the
 * new-event button over it.
 *
 * Every state says what is true: no permission, no calendar, every calendar hidden, no calendar
 * app to hand an event to. The page is drawn from [state] alone.
 */
@Composable
fun TodayScreen(
    state: TodayUiState,
    permission: CalendarPermission,
    actions: TodayActions,
    modifier: Modifier = Modifier,
) {
    val text = rememberAgendaText(state.now.zone, state.settings.clockFormat)
    val panes = twoPanes()
    // Each layout keeps its own place, so a tablet turned between the two does not bring the
    // list to another item: the column's first items are the hero's, the agenda pane's are not.
    val column = rememberLazyListState()
    val heroPane = rememberLazyListState()
    val agendaPane = rememberLazyListState()
    val lists = when (panes) {
        null -> TodayLists(column, column, twoPanes = false)
        else -> TodayLists(heroPane, agendaPane, twoPanes = true)
    }
    var showEarlier by rememberSaveable { mutableStateOf(false) }
    // The compact bar's height under the status bar: its least, until it is drawn and measured.
    val barLeast = with(LocalDensity.current) { BAR_HEIGHT.roundToPx() }
    var bar by remember(barLeast) { mutableIntStateOf(barLeast) }
    val glowing = revealNewEvent(
        state = state,
        actions = actions,
        lists = lists,
        showEarlier = showEarlier,
        bar = if (panes == null) bar else 0,
        openEarlier = { showEarlier = true },
    )
    val onToggleEarlier = { showEarlier = !showEarlier }

    Surface(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalTimeColumn24 provides text.uses24Hour, LocalGlowingEvent provides glowing) {
            if (panes == null) {
                TodayPage(
                    state = state,
                    permission = permission,
                    actions = actions,
                    text = text,
                    gutter = pageGutter(),
                    list = column,
                    showEarlier = showEarlier,
                    onToggleEarlier = onToggleEarlier,
                    bar = bar,
                    onBarHeight = { bar = it },
                )
            } else {
                TodayPanes(state, permission, actions, text, panes, lists, showEarlier, onToggleEarlier)
            }
        }
    }
}

/**
 * The page's lists: on a phone one, [hero] and [agenda] the same, the hero and the tip before the
 * agenda; on a large screen the two panes', today's all-day events, and the month after them, in
 * the hero's.
 */
private class TodayLists(val hero: LazyListState, val agenda: LazyListState, val twoPanes: Boolean)

// A list's view of what is in it is the one place a list can be told of what covers it.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodayPage(
    state: TodayUiState,
    permission: CalendarPermission,
    actions: TodayActions,
    text: AgendaText,
    gutter: PageGutter,
    list: LazyListState,
    showEarlier: Boolean,
    onToggleEarlier: () -> Unit,
    bar: Int,
    onBarHeight: (Int) -> Unit,
) {
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    // The bar's place: under the status bar, as high as the bar is.
    val statusBar = WindowInsets.statusBars.getTop(density)
    val barFoot = statusBar + bar
    val heroGap = with(density) { HERO_GAP.roundToPx() }
    val heroGone by remember(list, barFoot, heroGap) { derivedStateOf { list.heroAbove(barFoot + heroGap) } }
    // The list runs to the screen's top edge, under the status bar's strip and the bar: a row a
    // keyboard's focus brings up the page stops under them, not behind them.
    val covered by rememberUpdatedState(if (heroGone) barFoot else statusBar)
    val view = remember { UnderCover { covered } }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides view) {
            LazyColumn(
                state = list,
                // To the screen's top edge: the hero's ground runs under the status bar.
                modifier = Modifier.fillMaxSize().testTag(TodayTags.LIST),
                // Room for the button over the last row, whatever the list ends with.
                contentPadding = PaddingValues(bottom = navigationBar + 88.dp),
            ) {
                item(key = "hero") {
                    Hero(
                        state = state,
                        text = text,
                        gutter = gutter,
                        actions = actions,
                        bottom = HERO_BOTTOM,
                        // The ground across the window, the gutter inside it: on an open foldable
                        // the clock's ground is the screen's top, and its words keep the page's
                        // column.
                        modifier = Modifier
                            .padding(bottom = HERO_GAP)
                            .background(heroGround, heroShape)
                            .statusBarsPadding(),
                    )
                }
                if (showsTip(state)) card("tip", gutter) { TipCard(actions) }
                agendaContent(
                    state,
                    permission,
                    text,
                    gutter,
                    actions,
                    showEarlier,
                    onToggleEarlier,
                    todayAllDay = true,
                )
            }
        }
        // The hero's ground stays behind the status bar when the hero has gone up: scrolled, the
        // page's words went up behind the system's clock and icons and were read through them
        // (seen on the phone, 10 Nov 2026). At the top it is the hero's own ground, and unseen.
        Spacer(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(heroGround)
                .align(Alignment.TopCenter),
        )
        CompactBar(heroGone, state, text, gutter, actions, onBarHeight, Modifier.align(Alignment.TopCenter))
        NewEventButton(state, actions, gutter, Modifier.align(Alignment.BottomEnd))
    }
}

/**
 * A list's view where something is drawn over its top ([cover], in pixels): what is brought into
 * view (a row a keyboard's focus lands on) is brought into the room under it, by the least scroll
 * that shows it, as a list does within its own edges. A screen reader needs none of it: a row
 * under the bar is offered to it only where it shows.
 */
private class UnderCover(private val cover: () -> Int) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val top = cover()
        return super.calculateScrollDistance(offset - top, size, containerSize - top)
    }
}

/**
 * Whether the hero, the list's first item, has gone up past [line], in pixels from the list's
 * top: its foot, with the air under it, is over the line, or the item has left the list.
 */
private fun LazyListState.heroAbove(line: Int): Boolean {
    val hero = layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }
    return if (hero == null) firstVisibleItemIndex > 0 else hero.offset + hero.size <= line
}

/**
 * The compact bar (step 10.3, PLANNING.md §15, 26 Nov 2026): the hero, folded. In the page's one
 * column the time left with the first scroll, and the page's only doors to the month and the
 * settings with it; once the hero has gone up, a bar in its ground keeps them at the top: the
 * date, briefly, the time in figures, the two buttons, each where the hero's top row has it.
 * The date and the time are the doors they are in the hero, to the calendar app and to the clock
 * app, and plain words where the phone has no such app.
 *
 * It comes when the hero's foot has gone up under its place ([heroAbove]) and takes the foot's
 * shape, so it comes over the hero's own ground and the agenda's rows only ever pass under a bar
 * that is there already; it goes as the foot comes back down. Its time is the state's, moved by
 * the page's minute ticker: no timer of its own (PLANNING.md §9).
 *
 * Not on a large screen, where the hero's pane never leaves.
 *
 * @param onHeight the bar's height under the status bar, in pixels, once it is drawn.
 */
@Composable
private fun CompactBar(
    shown: Boolean,
    state: TodayUiState,
    text: AgendaText,
    gutter: PageGutter,
    actions: TodayActions,
    onHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = reducedMotion()
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        // A plain cut under reduced motion: a fade is all the movement it has.
        enter = if (reduced) EnterTransition.None else fadeIn(tween(BAR_FADE_MILLIS)),
        exit = if (reduced) ExitTransition.None else fadeOut(tween(BAR_FADE_MILLIS)),
    ) {
        val locale = LocalLocale.current.platformLocale
        val now = state.now
        // A surface: a touch on the bar never reaches the row under it. Read before the list by
        // a screen reader, whatever of the list stands as high.
        Surface(
            color = heroGround,
            shape = heroShape,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    isTraversalGroup = true
                    traversalIndex = -1f
                }
                .testTag(COVER_TAG),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(gutter)
                    .onSizeChanged { onHeight(it.height) }
                    .heightIn(min = BAR_HEIGHT)
                    .padding(start = HERO_EDGE, end = 4.dp)
                    .testTag(TodayTags.BAR),
            ) {
                DateDoor(
                    name = DateTimeText.date(now, locale, state.settings.dateStyle.brief()),
                    state = state,
                    actions = actions,
                    modifier = Modifier.weight(1f).testTag(TodayTags.BAR_DATE),
                )
                BarTime(DateTimeText.time(now, locale, text.uses24Hour), state, actions)
                PageButtons(actions, month = TodayTags.BAR_MONTH, settings = TodayTags.BAR_SETTINGS)
            }
        }
    }
}

/** The bar's time: figures in one line, and the clock app's door where the hero's time is one. */
@Composable
private fun BarTime(time: String, state: TodayUiState, actions: TodayActions) {
    val openClock = actions.openClock.takeIf { state.settings.timeOpensClock && state.doors.clockPackage != null }
    val openLabel = stringResource(R.string.today_open_clock)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .then(
                if (openClock != null) {
                    Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = openClock)
                } else {
                    Modifier.semantics(mergeDescendants = true) { }
                },
            )
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 8.dp)
            .testTag(TodayTags.BAR_TIME),
    ) {
        Text(text = time, style = MaterialTheme.typography.titleLarge.tabular(), maxLines = 1, softWrap = false)
    }
}

/** The date as the bar says it: the reader's own style, a long one cut to its short names. */
private fun DateStyle.brief(): DateStyle = if (this == DateStyle.LONG) DateStyle.MEDIUM else this

/** The bar's least height: its buttons'. */
private val BAR_HEIGHT = 48.dp

/**
 * How long the bar takes to come and to go: longer than the theme's spring for a colour or an
 * alpha, about a tenth of a second, which on a thing as wide as the screen reads as a snap.
 */
private const val BAR_FADE_MILLIS = 300

/**
 * The clock's ground (step 10.2, PLANNING.md §15, 26 Nov 2026): a tone of the page, the one a top
 * bar takes when a page scrolls under it. Flat: the hero's glow is not back.
 */
private val heroGround: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceContainer

/** The hero's ground in the page's one column: square at the screen's top, round where the agenda begins. */
private val heroShape: Shape
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.shapes.extraLarge.copy(topStart = ZeroCornerSize, topEnd = ZeroCornerSize)

/** Under the hero's last line, inside its ground. */
private val HERO_BOTTOM = 16.dp

/** Between the hero's ground and the agenda's first row, which brings its own air. */
private val HERO_GAP = 4.dp

/**
 * Today on a large screen (step 8.7): the hero's pane, about two fifths of the page, and the
 * agenda's beside it, each scrolling on its own. The hero's pane ends with the current month
 * (step 10.5).
 */
@Composable
private fun TodayPanes(
    state: TodayUiState,
    permission: CalendarPermission,
    actions: TodayActions,
    text: AgendaText,
    panes: TwoPanes,
    lists: TodayLists,
    showEarlier: Boolean,
    onToggleEarlier: () -> Unit,
) {
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dial = heroDial(panes.leading, text.uses24Hour)
    val leading = panes.leadingGutter
    val trailing = panes.trailingGutter
    val ground = heroGround
    // Room under the alarm line for its touch, which reaches past its words, clear of the all-day
    // events' under it; with no such line they come closer.
    val underHero = if (state.alarm != null && state.doors.clockPackage != null) 16.dp else 8.dp
    Row(Modifier.fillMaxSize()) {
        // The whole pane is the clock's ground, the status bar's strip and the page's gutter with
        // it; its list, as the agenda's, ends under the status bar.
        Box(Modifier.width(leading.start + panes.leading).fillMaxHeight().background(ground)) {
            LazyColumn(
                state = lists.hero,
                modifier = Modifier.fillMaxSize().statusBarsPadding().testTag(TodayTags.HERO_PANE),
                contentPadding = PaddingValues(bottom = navigationBar + 16.dp),
            ) {
                item(key = "hero") { Hero(state, text, leading, actions, bottom = underHero, dial = dial) }
                val content = state.content
                val allDay = (content as? TodayContent.Ready)?.let { todayAllDayItem(it.agenda) }
                if (content is TodayContent.Ready && allDay != null) {
                    row(allDay.key, leading) {
                        AgendaAllDayRow(
                            allDay.day.allDay,
                            content.calendars,
                            text,
                            actions.openEvent.takeIf { state.doors.canOpenEvent },
                            Modifier.testTag(TodayTags.ALL_DAY),
                            ground = ground,
                        )
                    }
                }
                if (showsTip(state)) card("tip", leading) { TipCard(actions, onGround = true) }
                // Last in the pane: where the pane is short and scrolls, the clock and the
                // sentence keep the first screen and the month is what is scrolled to.
                card("month", leading) { MonthCard(state, actions) }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().statusBarsPadding()) {
            LazyColumn(
                state = lists.agenda,
                modifier = Modifier.fillMaxSize().testTag(TodayTags.LIST),
                // Room for the button over the last row; its first is level with the date's.
                contentPadding = PaddingValues(bottom = navigationBar + 88.dp),
            ) {
                agendaContent(
                    state,
                    permission,
                    text,
                    trailing,
                    actions,
                    showEarlier,
                    onToggleEarlier,
                    todayAllDay = false,
                )
            }
            NewEventButton(state, actions, trailing, Modifier.align(Alignment.BottomEnd))
        }
    }
}

/**
 * The current month under the clock, on a large screen (step 10.5, PLANNING.md §15, 26 Nov 2026):
 * the hero's pane was half empty there, and the month fills it with something the page is for.
 * Its name, its weeks of dates with their marks as the month's page draws them, today on the
 * accent. On the page's `surface`, a plate on the clock's ground as the dial's face is: the marks
 * are stepped against it.
 *
 * A way in, not a second month: a touch on a date opens the month's page on that date, a touch on
 * the name opens it on today. No months to turn, no chosen day, no long touch here.
 *
 * The month is the one the marks were read for ([TodayContent.Ready.month]); with none (the read
 * not landed yet, or no calendar to read) it is today's, its dates with no marks: a month is a
 * month, and the way in is there all the same.
 */
@Composable
private fun MonthCard(state: TodayUiState, actions: TodayActions) {
    val locale = LocalLocale.current.platformLocale
    val today = state.now.toLocalDate()
    val read = (state.content as? TodayContent.Ready)?.month
    val month = read?.month ?: YearMonth.from(today)
    val firstDay = remember(locale) { DateTimeText.firstDayOfWeek(locale) }
    val grid = remember(month, firstDay) { MonthGrid.of(month, firstDay) }
    val days = MonthDays(
        marks = read?.marks,
        today = today,
        selected = null,
        onChoose = { date -> actions.openMonth(date) },
        chooseLabel = stringResource(DesignR.string.agenda_open_month_day),
        onNew = null,
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = GroupShape,
        modifier = Modifier.fillMaxWidth().testTag(TodayTags.MONTH_CARD),
    ) {
        Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
            // The chevron a day ahead's name wears: one sign for a page of Tempo's own.
            DayName(
                name = DateTimeText.month(month, locale),
                door = NameDoor.INSIDE,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.today_open_month), role = Role.Button) {
                        actions.openMonth(null)
                    }
                    .heightIn(min = 48.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = MONTH_NAME_EDGE)
                    .testTag(TodayTags.MONTH_NAME),
            )
            MonthWeekdays(firstDay)
            MonthWeeks(grid, days, Modifier.padding(horizontal = MonthGridEdge))
        }
    }
}

/** The month's name from its card's side: over the first column's dates, not at the card's edge. */
private val MONTH_NAME_EDGE = 20.dp

/**
 * The agenda's place on the page: what the calendar says, or the state's card that says why it
 * cannot, and the word on a missing calendar app after it.
 *
 * @param todayAllDay whether today's all-day events are drawn here; on a large screen they stand
 *   in the hero's pane.
 */
private fun LazyListScope.agendaContent(
    state: TodayUiState,
    permission: CalendarPermission,
    text: AgendaText,
    gutter: PageGutter,
    actions: TodayActions,
    showEarlier: Boolean,
    onToggleEarlier: () -> Unit,
    todayAllDay: Boolean,
) {
    when (val content = state.content) {
        TodayContent.Loading -> Unit

        TodayContent.NoPermission -> card("permission", gutter) {
            CalendarPermissionCard(permission, actions.askPermission, actions.openAppSettings)
        }

        TodayContent.NoCalendars -> card("no-calendars", gutter) {
            StatusCard(
                icon = TempoIcons.Calendar,
                title = stringResource(DesignR.string.state_no_calendars_title),
                body = stringResource(DesignR.string.state_no_calendars_body),
                tone = StatusTone.NOTE,
            )
        }

        TodayContent.AllHidden -> card("all-hidden", gutter) {
            StatusCard(
                icon = TempoIcons.Calendar,
                title = stringResource(DesignR.string.state_all_hidden_title),
                body = stringResource(DesignR.string.state_all_hidden_body),
                tone = StatusTone.CHOICE,
                action = stringResource(DesignR.string.state_all_hidden_action),
                onAction = actions.openSettings,
            )
        }

        is TodayContent.Ready -> agenda(
            content = content,
            state = state,
            text = text,
            gutter = gutter,
            actions = actions,
            showEarlier = showEarlier,
            onToggleEarlier = onToggleEarlier,
            todayAllDay = todayAllDay,
        )
    }
    if (state.content is TodayContent.Ready && !state.doors.canOpenEvent && !state.doors.canCreate) {
        card("no-app", gutter) {
            StatusCard(
                icon = TempoIcons.Info,
                title = stringResource(DesignR.string.state_no_app_title),
                body = stringResource(DesignR.string.state_no_app_body),
                tone = StatusTone.NOTE,
            )
        }
    }
}

/**
 * The new-event button, at the page's bottom corner (over the agenda's pane on a large screen):
 * its icon alone. Its label stood beside it at the top of the page, over the list's last rows on
 * the first screen, for a button the reader learns the first day (PLANNING.md §15, 10 Nov 2026);
 * a screen reader still hears what it does. A touch is Tempo's field, the event written in words;
 * a long touch, the calendar app's new event at the next half hour (PLANNING.md §15, 24 Dec 2026).
 *
 * In the scheme's second colour, the page's one warm note: in the accent's it wore now's colour
 * without being now (PLANNING.md §15, 26 Nov 2026).
 */
@Composable
private fun NewEventButton(
    state: TodayUiState,
    actions: TodayActions,
    gutter: PageGutter,
    modifier: Modifier = Modifier,
) {
    if (!state.doors.canCreate) return
    NewEventFab(
        onClick = actions.writeEvent,
        onLongClick = {
            val begin = nextHalfHour(state.now.toInstant(), state.now.zone)
            actions.newEvent(begin, begin.plus(CalendarIntents.NEW_EVENT_LENGTH))
        },
        contentDescription = stringResource(DesignR.string.agenda_new_event),
        modifier = modifier
            .navigationBarsPadding()
            .padding(gutter)
            .padding(ScreenMargin)
            .testTag(TodayTags.NEW_EVENT),
    )
}

/** A state's card on the page's column. */
private fun LazyListScope.card(key: String, gutter: PageGutter, content: @Composable () -> Unit) {
    item(key = key) {
        Box(moving().padding(gutter).padding(horizontal = ScreenMargin, vertical = 6.dp)) { content() }
    }
}

/** One of the agenda's items, on the page's column: a row of today's, or a day ahead. */
private fun LazyListScope.row(key: String, gutter: PageGutter, content: @Composable () -> Unit) {
    item(key = key) { Box(moving().padding(gutter)) { content() } }
}

/**
 * An item that keeps its place in sight while the list changes around it: the "earlier" rows
 * opening, an event ending, the calendar changing under the page. It slides to where it now
 * stands, and one that comes or goes fades; each item is known by its key, so a row whose state
 * changes stays the row it was. Under reduced motion nothing slides and the fade is the short one.
 */
@Composable
private fun LazyItemScope.moving(): Modifier {
    val reduced = reducedMotion()
    return Modifier.animateItem(
        fadeInSpec = TempoMotion.effects(reduced),
        placementSpec = if (reduced) null else TempoMotion.spatial(),
        fadeOutSpec = TempoMotion.effects(reduced),
    )
}

/**
 * The first day's tip (step 8.6): what the dial says, and the way to the guide for the rest. Shown
 * until it is dismissed or followed ([TodayUiState.showsTip]), and only while the dial it explains
 * has an arc on it ([heroArcs]): on a day with nothing left, or with its ring still empty, it waits.
 */
private fun showsTip(state: TodayUiState): Boolean = state.showsTip && !heroArcs(state).isNullOrEmpty()

/**
 * See [showsTip].
 *
 * @param onGround in the hero's pane on a large screen, where it stands on the clock's ground.
 */
@Composable
private fun TipCard(actions: TodayActions, onGround: Boolean = false) {
    StatusCard(
        icon = TempoIcons.Clock,
        title = stringResource(R.string.today_tip_title),
        body = stringResource(R.string.today_tip_body),
        tone = StatusTone.NOTE,
        action = stringResource(R.string.today_tip_open),
        onAction = actions.openGuide,
        dismiss = stringResource(R.string.today_tip_dismiss),
        onDismiss = actions.dismissTip,
        onGround = onGround,
        modifier = Modifier.testTag(TodayTags.TIP),
    )
}

/**
 * Back from the calendar app with the event the reader made ([TodayUiState.reveal], step 8.6): the
 * list brought to it where it is not in view already (at once under reduced motion), today's past
 * events unfolded if it is one of them, then its row glowing once. The reveal is taken from the
 * state at once ([TodayActions.revealed]), so it is done once. Returns the event glowing now.
 *
 * @param bar the compact bar's height in the page's one column, in pixels; none on a large screen.
 */
@Composable
private fun revealNewEvent(
    state: TodayUiState,
    actions: TodayActions,
    lists: TodayLists,
    showEarlier: Boolean,
    bar: Int,
    openEarlier: () -> Unit,
): EventKey? {
    var revealing by remember { mutableStateOf<EventKey?>(null) }
    var glowing by remember { mutableStateOf<EventKey?>(null) }
    val current by rememberUpdatedState(state)
    val layout by rememberUpdatedState(lists)
    val unfolded by rememberUpdatedState(showEarlier)
    val reduced = reducedMotion()
    val density = LocalDensity.current
    // A row is brought a margin below the list's top, never against it; in the page's one
    // column the list's top is the screen's, and the status bar and the compact bar, which is
    // there once the hero has gone up, are counted.
    val statusBar = if (lists.twoPanes) 0 else WindowInsets.statusBars.getTop(density)
    val top by rememberUpdatedState(statusBar + bar + with(density) { REVEAL_MARGIN.roundToPx() })
    LaunchedEffect(state.reveal) {
        val reveal = state.reveal ?: return@LaunchedEffect
        revealing = reveal
        actions.revealed()
    }
    LaunchedEffect(revealing) {
        val target = revealing ?: return@LaunchedEffect
        try {
            val content = current.content as? TodayContent.Ready ?: return@LaunchedEffect
            val opens = !unfolded && agendaItems(content.agenda, showEarlier = false).any { it.folds(target) }
            if (opens) openEarlier()
            val (list, index) = placeOf(target, content.agenda, current, layout, showEarlier = unfolded || opens)
                ?: return@LaunchedEffect
            // The rows of the morning come in with the next layout.
            withTimeoutOrNull(REVEAL_MILLIS) { snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > index } }
            suspend fun bring(top: Int) {
                if (list.shows(index, top)) return
                if (reduced) list.scrollToItem(index, -top) else list.animateScrollToItem(index, -top)
            }
            bring(top)
            glowing = target
            // The compact bar is measured when it is first drawn, and bringing the row may be what
            // draws it: until then its height is the least it has, and under large text it is
            // taller. While the row glows it is brought clear of the bar as it turns out to be.
            withTimeoutOrNull(REVEAL_MILLIS) { snapshotFlow { top }.collectLatest { bring(it) } }
        } finally {
            if (glowing == target) glowing = null
            if (revealing == target) revealing = null
        }
    }
    return glowing
}

/**
 * Where the page draws [target]: its list, and its item there; null where it is not drawn. On a
 * large screen today's all-day events stand in the hero's pane, after the hero.
 */
private fun placeOf(
    target: EventKey,
    agenda: Agenda,
    state: TodayUiState,
    lists: TodayLists,
    showEarlier: Boolean,
): Pair<LazyListState, Int>? {
    val at = agendaItems(agenda, showEarlier, todayAllDay = !lists.twoPanes).indexOfFirst { it.holds(target) }
    return when {
        at >= 0 -> lists.agenda to (if (lists.twoPanes) 0 else leadingItems(state)) + at
        lists.twoPanes && todayAllDayItem(agenda)?.holds(target) == true -> lists.hero to 1
        else -> null
    }
}

/** The page's items before the agenda's, in its one column: the hero, and the tip while it is shown. */
private fun leadingItems(state: TodayUiState): Int = if (showsTip(state)) 2 else 1

/**
 * Whether the item at [index] is whole on screen, below [top] and above the room kept for the
 * new-event button.
 */
private fun LazyListState.shows(index: Int, top: Int): Boolean {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    return item.offset >= info.viewportStartOffset + top &&
        item.offset + item.size <= info.viewportEndOffset - info.afterContentPadding
}

private val REVEAL_MARGIN = 24.dp

/**
 * The top of the page: the date (a touch opens the calendar app on it, and its arrow says so) with the month's and the
 * settings' buttons; the time, large, and beside it the day's clock face while it has something
 * to show, the two one door to the phone's clock app ([TimeRow]); the day's sentence, its first
 * clause in ink and the rest quieter; then the next alarm and the second clock, under the two
 * things the page is for and never between them. The clock
 * grows with the reader's text size up to a cap, and shrinks to fit beside the dial: "9:10 PM"
 * stays on one line (PLANNING.md §15).
 *
 * It stands on the clock's ground ([heroGround]), which the caller draws: under it alone in the
 * page's one column ([modifier]), under its whole pane on a large screen.
 *
 * @param bottom the air under its last line.
 * @param dial the face's side: a phone's, or larger in the hero's pane on a large screen.
 */
@Composable
private fun Hero(
    state: TodayUiState,
    text: AgendaText,
    gutter: PageGutter,
    actions: TodayActions,
    bottom: Dp,
    modifier: Modifier = Modifier,
    dial: Dp = DIAL_SIZE,
) {
    val locale = LocalLocale.current.platformLocale
    val now = state.now
    val content = state.content
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxWidth().padding(gutter).padding(bottom = bottom)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = HERO_EDGE, end = 4.dp),
        ) {
            DateDoor(
                name = DateTimeText.date(now, locale, state.settings.dateStyle),
                state = state,
                actions = actions,
                modifier = Modifier.weight(1f).testTag(TodayTags.DATE),
            )
            PageButtons(actions, month = TodayTags.MONTH, settings = TodayTags.SETTINGS)
        }
        TimeRow(state, text, actions, dial)
        if (content is TodayContent.Ready) {
            Sentence(
                text.sentenceText(content.sentence, now.toLocalDate()),
                Modifier.padding(start = HERO_EDGE, end = HERO_EDGE, top = 12.dp),
            )
        }
        // With no sentence between them (no calendar to read), the alarm's touch, which reaches
        // past its words, would run into the time's: the two doors are kept a finger apart.
        val underTime = if (content is TodayContent.Ready) 4.dp else 12.dp
        Column(Modifier.padding(start = HERO_EDGE, end = HERO_EDGE, top = underTime)) {
            val alarm = state.alarm
            if (alarm != null) {
                // A door to the clock app where there is one, with the line's own look: Compose
                // gives the touch its 48dp, and a 48dp row would push the list 20dp down (§15).
                val openClock = actions.openClock.takeIf { state.doors.clockPackage != null }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(MaterialTheme.shapes.small)
                        .then(
                            if (openClock != null) {
                                Modifier.clickable(
                                    onClickLabel = stringResource(R.string.today_open_clock),
                                    role = Role.Button,
                                    onClick = openClock,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(vertical = 1.dp)
                        .padding(end = 6.dp)
                        .testTag(TodayTags.ALARM),
                ) {
                    Icon(TempoIcons.Bell, contentDescription = null, tint = quiet, modifier = Modifier.size(18.dp))
                    Text(
                        text = text.alarm(alarm, AlarmDay.of(alarm, now.toInstant(), now.zone)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = quiet,
                    )
                }
            }
            SecondClock(state, text)
        }
    }
}

/**
 * The day's sentence. At the title's size, its first clause told apart by weight and ink: a size
 * larger, a long sentence ("Oggi non resta altro; domani si comincia alle 10:00 con…") took four
 * lines and a sixth of the first screen (PLANNING.md §15, 10 Nov 2026).
 *
 * Its lines are balanced, so it never leaves its last word alone on one; and where its first
 * clause fits on a line, the line ends with the clause. Balance alone broke inside it ("Design
 * review until / 11:00, then 3 more today."), with room for the whole clause (24 Dec 2026). Never
 * at the cost of a line. A screen reader hears the sentence whole, as it is written.
 */
@Composable
private fun Sentence(sentence: SentenceText, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.titleLarge.copy(
        fontWeight = FontWeight.Normal,
        lineBreak = LineBreak.Heading,
    )
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val shown = remember(sentence, ink, style, measurer, constraints.maxWidth) {
            val whole = sentence.inked(ink)
            val broken = sentence.broken?.inked(ink)
            if (broken == null) {
                whole
            } else {
                val room = Constraints(maxWidth = constraints.maxWidth)
                val plain = measurer.measure(whole, style, constraints = room)
                val parted = measurer.measure(broken, style, constraints = room)
                val clauseFits = parted.getLineForOffset(sentence.lead.lastIndex) == 0
                broken.takeIf { clauseFits && plain.lineCount > 1 && parted.lineCount <= plain.lineCount } ?: whole
            }
        }
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        Text(
            text = shown,
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            onTextLayout = { layout = it },
            modifier = Modifier
                .testTag(TodayTags.SENTENCE)
                .clearAndSetSemantics {
                    text = AnnotatedString(sentence.text)
                    // Where its letters are, as any text says.
                    getTextLayoutResult { results -> layout?.let(results::add) ?: false }
                },
        )
    }
}

private fun SentenceText.inked(ink: Color): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Medium)) { append(lead) }
    append(rest)
}

/**
 * Today's date, in the hero and in the compact bar: the calendar app's one door on the page, and it
 * has to say so (owner, PLANNING.md §15, 23 Nov 2026). It wears the arrow that leaves Tempo, not the
 * chevron of the days ahead, which open the month (24 Dec 2026). Plain words, with no sign, where
 * no app takes the day.
 */
@Composable
private fun DateDoor(name: String, state: TodayUiState, actions: TodayActions, modifier: Modifier = Modifier) {
    val openDay = actions.openDay.takeIf { state.doors.canOpenDay }
    DayName(
        name = name,
        door = NameDoor.OUTSIDE.takeIf { openDay != null },
        // Balanced where it takes two lines, at a large text size: never a word alone.
        style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading),
        modifier = modifier
            .clickable(
                enabled = openDay != null,
                onClickLabel = stringResource(DesignR.string.agenda_open_day),
                role = Role.Button,
            ) { openDay?.invoke(state.now.toInstant()) }
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(end = 8.dp),
    )
}

/**
 * The page's two doors of its own, in the hero and in the compact bar: the month and the
 * settings. The month is Tempo's own page: there with or without a calendar app to hand a day to,
 * and always, since this button is its only door.
 *
 * @param month the month button's test tag, and [settings] the settings': the hero's or the bar's.
 */
@Composable
private fun PageButtons(actions: TodayActions, month: String, settings: String) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(onClick = { actions.openMonth(null) }, modifier = Modifier.testTag(month)) {
        Icon(TempoIcons.Calendar, stringResource(R.string.today_open_month), tint = quiet)
    }
    IconButton(onClick = actions.openSettings, modifier = Modifier.testTag(settings)) {
        Icon(TempoIcons.Settings, stringResource(R.string.today_settings), tint = quiet)
    }
}

/**
 * The time, the page's hero: its figures and, beside them, the day's clock face. The face is drawn
 * while today has an event left, even before it comes onto the ring: the hero keeps its shape
 * through the day, and does not say "nothing" beside an agenda with an afternoon in it. The
 * figures stand alone once the day is done, and with no calendar to read (PLANNING.md §15, 10 and
 * 11 Nov 2026).
 *
 * The two are one door to the phone's clock app (owner, PLANNING.md §15, 23 Nov 2026): the date
 * above them opens the calendar, the time opens the clock. On the whole row and not on the face
 * alone, which is gone in the evening, when an alarm is set. One touch target, read once by a
 * screen reader; no door where the phone has no clock app, or the reader turned it off.
 */
@Composable
private fun TimeRow(state: TodayUiState, text: AgendaText, actions: TodayActions, dial: Dp) {
    val locale = LocalLocale.current.platformLocale
    val now = state.now
    val arcs = remember(state.content, state.settings.showAllDay, now.zone) { heroArcs(state) }
    val openClock = actions.openClock.takeIf { state.settings.timeOpensClock && state.doors.clockPackage != null }
    val openLabel = stringResource(R.string.today_open_clock)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // The touch reaches a little past the figures and the face, which keep the hero's edge.
            .padding(start = HERO_EDGE - TIME_TOUCH, end = HERO_EDGE - TIME_TOUCH, top = 4.dp)
            .clip(MaterialTheme.shapes.large)
            .then(
                if (openClock != null) {
                    Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = openClock)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = TIME_TOUCH)
            .testTag(TodayTags.TIME_ROW),
    ) {
        Box(Modifier.weight(1f)) { Clock(now, locale, text.uses24Hour, Modifier.testTag(TodayTags.TIME)) }
        if (arcs != null) {
            val time = DateTimeText.time(now, locale, text.uses24Hour)
            Spacer(Modifier.width(DIAL_GAP))
            DayDial(
                faceMinutes = DialArcs.minuteOnFace(now.toInstant(), now.zone),
                arcs = arcs,
                description = if (arcs.isEmpty()) {
                    stringResource(R.string.today_dial_later, time)
                } else {
                    stringResource(R.string.today_dial, time)
                },
                modifier = Modifier.size(dial).testTag(TodayTags.DIAL),
                ground = heroGround,
            )
        }
    }
}

/** How far the time's touch reaches past its figures and its face on each side. */
private val TIME_TOUCH = 8.dp

/**
 * The second clock (step 8.5): the reader's city and its time, and its date where it is not the
 * phone's ("Tokyo 06:20 · tomorrow"), under the alarm in the alarm's look; moved by the page's
 * minute ticker with the clock above it. Not drawn where it would repeat that clock (the reader is
 * in that city).
 */
@Composable
private fun SecondClock(state: TodayUiState, text: AgendaText) {
    val zone = SecondZone.of(state.settings.secondZone, state.now.zone) ?: return
    val line = text.secondClock(state.now.toInstant(), zone) ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 4.dp)
            .padding(vertical = 1.dp)
            .semantics(mergeDescendants = true) { }
            .testTag(TodayTags.SECOND_CLOCK),
    ) {
        Icon(
            TempoIcons.Globe,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = line,
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The dial's arcs, as the «At a glance» card places them, in their calendars' colours as the list's
 * bars under it, the event under way in the accent. Null, and no face, with no timed event
 * left today or no agenda to read; empty, and a face with an empty ring, while today's events are
 * all still beyond its twelve hours (early in the day, an afternoon's).
 */
private fun heroArcs(state: TodayUiState): List<DialArc>? {
    val content = state.content as? TodayContent.Ready ?: return null
    if (DialArcs.today(content.agenda).isEmpty()) return null
    val focus = WordsDay.of(content.agenda, showAllDay = state.settings.showAllDay, showDaysAhead = true).focus
    return DialArcs.of(content.agenda, focus, state.now.zone, calendars = content.calendars)
}

/**
 * The time in the hero type: its figures as large as the column allows, each one rolling to its
 * next value as the minute changes (a fade under reduced motion), and the day marker set small
 * beside them on the 12-hour clock. Read as one time by a screen reader.
 */
@Composable
private fun Clock(now: ZonedDateTime, locale: Locale, uses24Hour: Boolean, modifier: Modifier = Modifier) {
    val parts = DateTimeText.timeParts(now, locale, uses24Hour)
    val spoken = DateTimeText.time(now, locale, uses24Hour)
    val density = LocalDensity.current
    val styles = clockStyles()
    val largest = styles.figures.fontSize
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(modifier.semantics { text = AnnotatedString(spoken) }) {
        val widths = measurer.clockWidths(parts, styles, density)
        val room = (constraints.maxWidth - widths.marker).coerceAtLeast(1)
        val wanted = widths.figures
        val shrunk = largest * (room.toFloat() / wanted)
        val size: TextUnit = when {
            wanted <= room -> largest
            shrunk.value < CLOCK_SMALLEST.value -> CLOCK_SMALLEST
            else -> shrunk
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.clearAndSetSemantics { }) {
            val marker: @Composable () -> Unit = {
                parts.marker?.let {
                    Text(
                        text = it,
                        style = styles.marker,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline().padding(horizontal = MARKER_GAP / 2),
                    )
                }
            }
            if (parts.markerFirst) marker()
            RollingFigures(
                figures = parts.figures,
                style = styles.figures.copy(fontSize = size, lineHeight = size * CLOCK_LINE),
                color = ink,
                modifier = Modifier.alignByBaseline(),
            )
            if (!parts.markerFirst) marker()
        }
    }
}

/** The clock's two styles: its figures at the largest size they take, and its day marker. */
private class ClockStyles(val figures: TextStyle, val marker: TextStyle)

@Composable
private fun clockStyles(): ClockStyles {
    // Through the density, so Android 14's non-linear text scaling is the one applied: the clock
    // grows with the reader's text size as the rest of the page does, up to its cap.
    val largest = with(LocalDensity.current) { minOf(CLOCK_SIZE.toDp(), CLOCK_CAP).toSp() }
    return ClockStyles(TempoTheme.type.heroNumber.copy(fontSize = largest), MaterialTheme.typography.titleLarge)
}

/** What the clock takes at its largest, in pixels: its figures, and its day marker with its gap (none on the 24-hour clock). */
private class ClockWidths(val figures: Int, val marker: Int)

private fun TextMeasurer.clockWidths(parts: TimeParts, styles: ClockStyles, density: Density): ClockWidths {
    val marker = parts.marker?.let {
        measure(AnnotatedString(it), styles.marker, maxLines = 1, softWrap = false).size.width +
            with(density) { MARKER_GAP.roundToPx() }
    } ?: 0
    // The figures are drawn one by one, each in its own place so that only the one that changed
    // rolls ([RollingFigures]), and so they are measured: a text's tracking is not applied at the
    // two ends of a line, so five figures apart keep none of the hero's (−0.03 em), and stand
    // wider than "10:20" measured whole by four times that, about 10 dp at the clock's size. The
    // row then took the day marker's room, and "AM" was cut beside the dial (seen in the README's
    // own picture, 23 Nov 2026).
    val figures = parts.figures.sumOf { figure ->
        measure(AnnotatedString(figure.toString()), styles.figures, maxLines = 1, softWrap = false).size.width
    } + with(density) { CLOCK_SLACK.roundToPx() }
    return ClockWidths(figures, marker)
}

/**
 * The dial in the hero's pane on a large screen (step 8.7): the room the hero's row leaves beside
 * the clock at its largest, from a phone's [DIAL_SIZE] up to [DIAL_LARGEST], so the time is never
 * shrunk for the face. The clock is measured at the widest it reads in the reader's format (two
 * figures of hours, either day marker), so the face keeps its size through the day.
 *
 * @param pane the hero's pane, its gutter aside.
 */
@Composable
private fun heroDial(pane: Dp, uses24Hour: Boolean): Dp {
    val locale = LocalLocale.current.platformLocale
    val density = LocalDensity.current
    val styles = clockStyles()
    val measurer = rememberTextMeasurer()
    val clock = WIDEST_TIMES.maxOf { time ->
        val widths = measurer.clockWidths(DateTimeText.timeParts(time, locale, uses24Hour), styles, density)
        widths.figures + widths.marker
    }
    val row = pane - HERO_EDGE * 2
    return (row - DIAL_GAP - with(density) { clock.toDp() }).coerceIn(DIAL_SIZE, DIAL_LARGEST)
}

/** Two figures of hours, the widest minutes' place on a tabular face, and both day markers. */
private val WIDEST_TIMES = listOf(LocalTime.of(10, 58), LocalTime.of(22, 58))

/** Each figure in its own place, so only the one that changed rolls up to its next value. */
@Composable
private fun RollingFigures(figures: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val reduced = reducedMotion()
    Row(modifier) {
        figures.forEachIndexed { index, figure ->
            AnimatedContent(
                targetState = figure,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(TempoMotion.fade()) togetherWith fadeOut(TempoMotion.fade())
                    } else {
                        (
                            slideInVertically(TempoMotion.spatial()) {
                                it / 2
                            } + fadeIn(TempoMotion.effects())
                            ) togetherWith
                            (slideOutVertically(TempoMotion.spatial()) { -it / 2 } + fadeOut(TempoMotion.effects()))
                    }
                },
                label = "figure-$index",
            ) { shown ->
                Text(text = shown.toString(), style = style, color = color, maxLines = 1, softWrap = false)
            }
        }
    }
}

private val CLOCK_SIZE = 80.sp

/** The clock's largest size on screen: five characters still fit a phone's width on one line. */
private val CLOCK_CAP = 104.dp

/** Shrunk to fit beside the dial, never below this: still the largest thing on the page. */
private val CLOCK_SMALLEST = 36.sp

private const val CLOCK_LINE = 1.05f
private val CLOCK_SLACK = 4.dp
private val MARKER_GAP = 8.dp

/** The dial's side: the «At a glance» card's dial on a 2×2. */
private val DIAL_SIZE = 112.dp

/** The dial's largest, in the hero's pane on a large screen (step 8.7). */
private val DIAL_LARGEST = 200.dp

/** Between the clock's column and the dial. */
private val DIAL_GAP = 16.dp

/** What the hero's rows keep from its sides. */
private val HERO_EDGE = AgendaRowEdge

/**
 * The agenda's part of the list, item by item and in order: what [agenda] draws, and where a
 * reveal finds its event (step 8.6). Today is a row an item; a day ahead is one item.
 */
private sealed interface AgendaItem {
    val key: String

    /** Whether [event] is drawn in this item. */
    fun holds(event: EventKey): Boolean

    /** Whether [event] is among today's past events folded into this item. */
    fun folds(event: EventKey): Boolean = false

    data class AllDay(val day: AgendaDay) : AgendaItem {
        override val key get() = "all-day-${day.date}"

        override fun holds(event: EventKey) = day.allDay.any { EventKey.of(it.event) == event }
    }

    data class Line(val item: TimelineItem, val day: AgendaDay) : AgendaItem {
        override val key
            get() = when (item) {
                is TimelineItem.Event -> "event-${day.date}-${item.entry.event.eventId}-${item.entry.event.begin}"

                // Keyed by its end: the gap open now starts at now, which moves every minute.
                is TimelineItem.Free -> "free-${day.date}-${item.gap.end}"

                is TimelineItem.Earlier -> "earlier-${day.date}"

                TimelineItem.Now -> "now"
            }

        override fun holds(event: EventKey) = item is TimelineItem.Event && EventKey.of(item.entry.event) == event

        override fun folds(event: EventKey) =
            item is TimelineItem.Earlier && !item.open && item.entries.any { EventKey.of(it.event) == event }
    }

    data class Day(val section: AgendaSection) : AgendaItem {
        override val key
            get() = when (section) {
                is AgendaSection.Tomorrow -> "day-${section.day.date}"
                is AgendaSection.Later -> "day-${section.day.date}"
                is AgendaSection.Nothing -> "nothing-${section.from}"
                is AgendaSection.Today -> "today-${section.day.date}"
            }

        override fun holds(event: EventKey): Boolean {
            val day = when (section) {
                is AgendaSection.Tomorrow -> section.day
                is AgendaSection.Later -> section.day
                is AgendaSection.Nothing, is AgendaSection.Today -> return false
            }
            return day.allDay.any { EventKey.of(it.event) == event } || day.timed.any { EventKey.of(it.event) == event }
        }
    }
}

/** @param todayAllDay whether today's all-day events are among them: not where the hero's pane holds them. */
private fun agendaItems(agenda: Agenda, showEarlier: Boolean, todayAllDay: Boolean = true): List<AgendaItem> =
    AgendaSections.of(agenda).flatMap { section ->
        if (section is AgendaSection.Today) {
            val day = section.day
            listOfNotNull(AgendaItem.AllDay(day).takeIf { todayAllDay && day.allDay.isNotEmpty() }) +
                Timeline.of(day, isToday = true, showEarlier = showEarlier).map { AgendaItem.Line(it, day) }
        } else {
            listOf(AgendaItem.Day(section))
        }
    }

/** Today's all-day events as their item, where today has any: the hero's pane's on a large screen. */
private fun todayAllDayItem(agenda: Agenda): AgendaItem.AllDay? =
    agenda.days.firstOrNull()?.takeIf { it.allDay.isNotEmpty() }?.let { AgendaItem.AllDay(it) }

private fun LazyListScope.agenda(
    content: TodayContent.Ready,
    state: TodayUiState,
    text: AgendaText,
    gutter: PageGutter,
    actions: TodayActions,
    showEarlier: Boolean,
    onToggleEarlier: () -> Unit,
    todayAllDay: Boolean,
) {
    val now = state.now.toInstant()
    val zone = state.now.zone
    val doors = state.doors
    val openEvent = actions.openEvent.takeIf { doors.canOpenEvent }
    val newEvent = actions.newEvent.takeIf { doors.canCreate }
    val style = state.settings.dateStyle
    agendaItems(content.agenda, showEarlier, todayAllDay).forEach { item ->
        when (item) {
            is AgendaItem.AllDay -> row(item.key, gutter) {
                AgendaAllDayRow(
                    item.day.allDay,
                    content.calendars,
                    text,
                    openEvent,
                    Modifier.testTag(TodayTags.ALL_DAY),
                )
            }

            is AgendaItem.Line -> row(item.key, gutter) {
                TimelineLine(item.item, item.day, content.calendars, text, now, openEvent, newEvent, onToggleEarlier)
            }

            is AgendaItem.Day -> row(item.key, gutter) {
                DaySection(item.section, content.calendars, text, now, style, openEvent, actions.openMonth)
            }
        }
    }
}

@Composable
private fun TimelineLine(
    item: TimelineItem,
    day: AgendaDay,
    calendars: Map<Long, CalendarInfo>,
    text: AgendaText,
    now: Instant,
    openEvent: ((EventInstance) -> Unit)?,
    newEvent: ((Instant, Instant) -> Unit)?,
    onToggleEarlier: () -> Unit,
) {
    when (item) {
        is TimelineItem.Event -> AgendaEventRow(
            item.entry,
            day.date,
            calendars[item.entry.event.calendarId],
            text,
            now,
            openEvent,
            Modifier.testTag(TodayTags.event(item.entry.event.eventId)),
            today = true,
        )

        is TimelineItem.Free -> FreeRow(item.gap, text, now, newEvent)

        is TimelineItem.Earlier -> EarlierRow(item.entries.size, showEarlier = item.open, onToggle = onToggleEarlier)

        TimelineItem.Now -> NowRow()
    }
}

/**
 * A day after today under its name: tomorrow in full, a later day a line an event, a run of empty
 * days its heading. A touch on the name opens the month on that day, where the day is whole: its
 * events' ends and places, and a new event on it (PLANNING.md §15, 24 Dec 2026).
 */
@Composable
private fun DaySection(
    section: AgendaSection,
    calendars: Map<Long, CalendarInfo>,
    text: AgendaText,
    now: Instant,
    style: DateStyle,
    openEvent: ((EventInstance) -> Unit)?,
    openMonth: (LocalDate) -> Unit,
) {
    when (section) {
        // Today is drawn row by row, never as a section.
        is AgendaSection.Today -> Unit

        is AgendaSection.Tomorrow -> {
            val day = section.day
            DayHeading(
                title = stringResource(R.string.today_tomorrow),
                summary = text.summary(DaySummary.of(day)),
                door = NameDoor.INSIDE,
                onOpen = { openMonth(day.date) },
                modifier = Modifier.padding(top = DAY_GAP).testTag(TodayTags.day(day.date)),
            ) {
                if (day.allDay.isNotEmpty()) AgendaAllDayRow(day.allDay, calendars, text, openEvent)
                Timeline.of(day, isToday = false).forEach { item ->
                    if (item is TimelineItem.Event) {
                        val event = item.entry.event
                        AgendaEventRow(
                            item.entry,
                            day.date,
                            calendars[event.calendarId],
                            text,
                            now,
                            openEvent,
                            Modifier.testTag(TodayTags.event(event.eventId)),
                        )
                    }
                }
            }
        }

        is AgendaSection.Later -> {
            val day = section.day
            DayHeading(
                title = text.date(day.date, style),
                summary = text.summary(DaySummary.of(day)),
                door = NameDoor.INSIDE,
                onOpen = { openMonth(day.date) },
                modifier = Modifier.padding(top = DAY_GAP).testTag(TodayTags.day(day.date)),
            ) {
                // As today's and tomorrow's: "All day" beside each one broke in two in the times'
                // column ("Tutto il / giorno"), and the day's summary has said it already.
                if (day.allDay.isNotEmpty()) AgendaAllDayRow(day.allDay, calendars, text, openEvent)
                day.timed.forEach { entry -> CompactRow(entry, calendars, text, openEvent) }
            }
        }

        is AgendaSection.Nothing -> {
            val title = when {
                !section.isOneDay -> text.span(section.from, section.to, style, section.startsTomorrow)
                section.startsTomorrow -> stringResource(R.string.today_tomorrow)
                else -> text.date(section.from, style)
            }
            DayHeading(
                title = title,
                summary = text.nothingPlanned(section.days),
                door = NameDoor.INSIDE,
                onOpen = { openMonth(section.from) },
                modifier = Modifier.padding(top = DAY_GAP).testTag(TodayTags.day(section.from)),
            ) { }
        }
    }
}

/**
 * Over a day's name, with the name's own air: what parts a day from the one before it, now that
 * no hairline does.
 */
private val DAY_GAP = 4.dp

/**
 * A gap of an hour or more: said, and, where a calendar app can take it, the way to fill it (a new
 * event that starts when the gap does, or at the next half hour in the gap open now). It writes no
 * time of its own: it starts where the row above it ends, or at the "now" line, and that time is
 * already there; a screen reader, which hears the row alone, is told it.
 */
@Composable
private fun FreeRow(gap: FreeGap, text: AgendaText, now: Instant, newEvent: ((Instant, Instant) -> Unit)?) {
    val length = text.duration(gap.duration)
    val opensNow = gap.start <= now
    val description = if (opensNow) {
        stringResource(R.string.a11y_free_now, length)
    } else {
        stringResource(R.string.a11y_free, text.time(gap.start), length)
    }
    val slot = newEventIn(gap, now, text.zone, CalendarIntents.NEW_EVENT_LENGTH)
    val newLabel = stringResource(DesignR.string.agenda_new_event)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (newEvent != null) {
                    Modifier.clickable(onClickLabel = newLabel) { newEvent(slot.start, slot.end) }
                } else {
                    Modifier.semantics(mergeDescendants = true) { }
                },
            )
            .semantics { contentDescription = description }
            .heightIn(min = 48.dp)
            .padding(horizontal = ScreenMargin + 4.dp, vertical = 6.dp)
            .testTag(TodayTags.FREE),
    ) {
        Spacer(Modifier.width(agendaTimeColumn))
        Spacer(Modifier.width(AgendaBarWidth))
        Text(
            text = stringResource(R.string.today_free_for, length),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).clearAndSetSemantics { },
        )
        if (newEvent != null) {
            Icon(
                TempoIcons.Plus,
                contentDescription = null,
                // Quiet: the accent on this page means now.
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** The line between the day so far and what is ahead: the accent, a dot, the word. */
@Composable
private fun NowRow() {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenMargin + 4.dp, vertical = 6.dp)
            .testTag(TodayTags.NOW),
    ) {
        Text(
            text = stringResource(R.string.today_now),
            style = MaterialTheme.typography.labelLarge,
            color = primary,
            modifier = Modifier.width(agendaTimeColumn),
        )
        Box(Modifier.size(8.dp).background(primary, CircleShape))
        HorizontalDivider(thickness = 2.dp, color = primary, modifier = Modifier.weight(1f).clearAndSetSemantics { })
    }
}

/** Today's events already over, folded into one row; a touch opens them, another folds them back. */
@Composable
private fun EarlierRow(count: Int, showEarlier: Boolean, onToggle: () -> Unit) {
    val label = pluralStringResource(R.plurals.today_earlier, count, count)
    val action = stringResource(if (showEarlier) R.string.today_hide else R.string.today_show)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = action, onClick = onToggle)
            .semantics { stateDescription = action }
            .heightIn(min = 48.dp)
            .padding(horizontal = ScreenMargin + 4.dp, vertical = 6.dp)
            .testTag(TodayTags.EARLIER),
    ) {
        Spacer(Modifier.width(agendaTimeColumn))
        Spacer(Modifier.width(AgendaBarWidth))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Icon(
            TempoIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(if (showEarlier) 270f else 90f),
        )
    }
}

/**
 * A timed event of a day after tomorrow, briefly: its start, its calendar's dot, its title. One
 * begun the day before has no start on this date: it says when it ends under its title, where
 * the words have room ("fino alle 06:30" broke in two in the times' column).
 */
@Composable
private fun CompactRow(
    entry: TimedEntry,
    calendars: Map<Long, CalendarInfo>,
    text: AgendaText,
    openEvent: ((EventInstance) -> Unit)?,
) {
    val event = entry.event
    val calendar = calendars[event.calendarId]
    val until = if (entry.startsOnDate) null else text.until(event.end)
    val inCalendar = calendar?.let { stringResource(DesignR.string.a11y_in_calendar, it.name) }
    val description = listOfNotNull(until ?: text.time(event.begin), text.title(event), inCalendar).joinToString(", ")
    val openLabel = stringResource(DesignR.string.a11y_open_event)
    RevealItem(glows(event), inset = 8.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (openEvent != null) {
                        Modifier.clickable(onClickLabel = openLabel) { openEvent(event) }
                    } else {
                        Modifier.semantics(mergeDescendants = true) { }
                    },
                )
                .clearAndSetSemantics { contentDescription = description }
                .heightIn(min = 48.dp)
                .padding(horizontal = AgendaRowEdge, vertical = 4.dp),
        ) {
            Text(
                text = if (until == null) agendaStartTime(text, event.begin) else AnnotatedString(""),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(agendaTimeColumn),
            )
            // In the bar's place and no wider to the row, so every day's titles start on one line.
            Box(Modifier.width(AgendaBarWidth), contentAlignment = Alignment.Center) {
                CalendarDot(
                    event.color ?: calendar?.color,
                    MaterialTheme.colorScheme.surface,
                    Modifier.wrapContentSize(unbounded = true),
                    size = 8.dp,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = text.title(event),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (until != null) {
                    Text(
                        text = until,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Hooks for the UI tests. */
object TodayTags {
    /** The list that holds the agenda: the page's one, or the agenda's pane on a large screen. */
    const val LIST = "today_list"

    /** The hero's pane, on a large screen only. */
    const val HERO_PANE = "today_hero_pane"
    const val TIME = "today_time"

    /** The time's row, the figures and the face: the door to the clock app. */
    const val TIME_ROW = "today_time_row"
    const val DATE = "today_date"
    const val DIAL = "today_dial"
    const val ALARM = "today_alarm"
    const val SECOND_CLOCK = "today_second_clock"
    const val SENTENCE = "today_sentence"
    const val SETTINGS = "today_settings"
    const val MONTH = "today_month"

    /**
     * The current month under the clock, on a large screen only, and its name; a date in it is
     * `MonthCellTags`'.
     */
    const val MONTH_CARD = "today_month_card"
    const val MONTH_NAME = "today_month_name"

    /** The compact bar, in the page's one column once the hero has gone up, and what it holds. */
    const val BAR = "today_bar"
    const val BAR_DATE = "today_bar_date"
    const val BAR_TIME = "today_bar_time"
    const val BAR_MONTH = "today_bar_month"
    const val BAR_SETTINGS = "today_bar_settings"
    const val NEW_EVENT = "today_new_event"
    const val ALL_DAY = "today_all_day"
    const val FREE = "today_free"
    const val NOW = "today_now"
    const val EARLIER = "today_earlier"
    const val TIP = "today_tip"

    fun event(id: Long) = "today_event_$id"

    fun day(date: LocalDate) = "today_day_$date"
}
