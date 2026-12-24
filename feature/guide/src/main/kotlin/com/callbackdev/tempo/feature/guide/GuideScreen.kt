package com.callbackdev.tempo.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.callbackdev.tempo.core.designsystem.components.DayDial
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons
import com.callbackdev.tempo.core.designsystem.theme.GroupShape
import com.callbackdev.tempo.core.designsystem.theme.ScreenMargin
import com.callbackdev.tempo.core.designsystem.theme.padding
import com.callbackdev.tempo.core.designsystem.theme.pageGutter
import com.callbackdev.tempo.core.domain.widget.DialArc

@Composable
fun GuideRoute(onBack: () -> Unit) {
    GuideScreen(onBack = onBack)
}

/**
 * The guide (VISION.md, Settings): where the events come from, what
 * Today, the month and the widgets answer, who does the writing, how a message becomes an event, and the
 * things a screen cannot say out loud
 * (that an all-day event keeps its date in every zone, that a card says clock times because it is
 * redrawn at boundaries, that Tempo does nothing with the screen off). Re-openable from Settings:
 * a definition offered before the reader has met the thing does not stick.
 *
 * Two rules hold it in shape. It **never teaches a control**: it says what a part of the
 * screen is for, not which button to press. It says what Tempo does, and where the reader's
 * calendar app or Clock app does the rest (VISION.md asks for "what Tempo does not do and who does
 * it instead"), as a hand-over, never as an excuse. It teaches by showing the app's own dial, with
 * a caption saying it is an example, so no sample reads as the reader's day. Nothing on it depends
 * on the reader's settings, so it needs no view model: the example has no figures to format.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.guide_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(TempoIcons.Back, contentDescription = stringResource(R.string.guide_back))
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets.add(pageGutter(sideInsets = false).asInsets()),
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        GuideContent(Modifier.fillMaxSize().padding(padding))
    }
}

@Composable
private fun GuideContent(modifier: Modifier) {
    Column(
        modifier = modifier
            .testTag(GuideTags.CONTENT)
            .verticalScroll(rememberScrollState())
            .padding(pageGutter(sideInsets = false))
            .padding(start = ScreenMargin, end = ScreenMargin, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Paragraph(stringResource(R.string.guide_intro))

        Chapter(TempoIcons.Calendar, stringResource(R.string.guide_source_title))
        Paragraph(stringResource(R.string.guide_source_p1))
        Feature(R.string.guide_source_choice_title, R.string.guide_source_choice_body)
        Feature(R.string.guide_source_all_day_title, R.string.guide_source_all_day_body)
        Feature(R.string.guide_source_declined_title, R.string.guide_source_declined_body)
        Feature(R.string.guide_source_work_title, R.string.guide_source_work_body)

        Chapter(TempoIcons.Clock, stringResource(R.string.guide_today_title))
        Paragraph(stringResource(R.string.guide_today_p1))
        DialSample()
        Caption(stringResource(R.string.guide_today_dial_caption))
        Feature(R.string.guide_today_dial_title, R.string.guide_today_dial_body)
        Feature(R.string.guide_today_doors_title, R.string.guide_today_doors_body)
        Feature(R.string.guide_today_timeline_title, R.string.guide_today_timeline_body)
        Feature(R.string.guide_today_free_title, R.string.guide_today_free_body)
        Feature(R.string.guide_today_ahead_title, R.string.guide_today_ahead_body)
        Feature(R.string.guide_today_alarm_title, R.string.guide_today_alarm_body)
        Feature(R.string.guide_today_zones_title, R.string.guide_today_zones_body)
        Feature(R.string.guide_today_large_title, R.string.guide_today_large_body)
        Feature(R.string.guide_today_live_title, R.string.guide_today_live_body)

        Chapter(TempoIcons.Calendar, stringResource(R.string.guide_month_title))
        Paragraph(stringResource(R.string.guide_month_p1))
        Feature(R.string.guide_month_marks_title, R.string.guide_month_marks_body)
        Feature(R.string.guide_month_day_title, R.string.guide_month_day_body)
        Feature(R.string.guide_month_far_title, R.string.guide_month_far_body)
        Feature(R.string.guide_month_only_title, R.string.guide_month_only_body)

        Chapter(TempoIcons.Plus, stringResource(R.string.guide_handover_title))
        Paragraph(stringResource(R.string.guide_handover_p1))
        Feature(R.string.guide_handover_event_title, R.string.guide_handover_event_body)
        Feature(R.string.guide_handover_new_title, R.string.guide_handover_new_body)
        Feature(R.string.guide_handover_day_title, R.string.guide_handover_day_body)
        Feature(R.string.guide_handover_reminders_title, R.string.guide_handover_reminders_body)

        Chapter(TempoIcons.Message, stringResource(R.string.guide_message_title))
        Paragraph(stringResource(R.string.guide_message_p1))
        Feature(R.string.guide_message_doors_title, R.string.guide_message_doors_body)
        Feature(R.string.guide_message_proposal_title, R.string.guide_message_proposal_body)
        Feature(R.string.guide_message_save_title, R.string.guide_message_save_body)
        // The second half, the field (Phase 12): the same reading, and the same privacy, below.
        Paragraph(stringResource(R.string.guide_written_p1))
        Feature(R.string.guide_written_doors_title, R.string.guide_written_doors_body)
        Feature(R.string.guide_written_typing_title, R.string.guide_written_typing_body)
        Feature(R.string.guide_written_paste_title, R.string.guide_written_paste_body)
        Feature(R.string.guide_message_private_title, R.string.guide_message_private_body)

        Chapter(TempoIcons.Widgets, stringResource(R.string.guide_widgets_title))
        Feature(R.string.guide_widgets_two_title, R.string.guide_widgets_two_body)
        Feature(R.string.guide_widgets_fit_title, R.string.guide_widgets_fit_body)
        Feature(R.string.guide_widgets_times_title, R.string.guide_widgets_times_body)

        Chapter(TempoIcons.Battery, stringResource(R.string.guide_battery_title))
        Paragraph(stringResource(R.string.guide_battery_p1))

        Chapter(TempoIcons.Shield, stringResource(R.string.guide_data_title))
        Paragraph(stringResource(R.string.guide_data_p1))
        Paragraph(stringResource(R.string.guide_data_p2))
    }
}

// The prose kit.

@Composable
private fun Chapter(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(top = 20.dp),
    ) {
        // Decoration: the title beside it says it all.
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}

/** Prose to be read, not scanned: bodyLarge. */
@Composable
private fun Paragraph(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

/** One thing a part of the screen does: its name, then what it is for. */
@Composable
private fun Feature(@StringRes title: Int, @StringRes body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
    }
}

/** What the sample above it stands for: always said, so no example reads as the reader's day. */
@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Today's dial, drawn by Today's own component: twenty past ten, a meeting under way until eleven
 * in the accent, lunch at one and a call at three quieter. It winds to its time as on Today, and
 * stands on Today's ground for the clock, its face the page: an example that looked otherwise
 * would be of another dial.
 */
@Composable
private fun DialSample() {
    // The dial grows with the reader's text size, as far as the page allows.
    val grow = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val ground = MaterialTheme.colorScheme.surfaceContainer
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().background(ground, GroupShape).padding(vertical = 20.dp),
    ) {
        DayDial(
            faceMinutes = SAMPLE_NOW,
            arcs = SAMPLE_ARCS,
            description = stringResource(R.string.guide_today_dial_description),
            modifier = Modifier.widthIn(max = 160.dp * grow).fillMaxWidth().testTag(GuideTags.DIAL),
            ground = ground,
        )
    }
}

object GuideTags {
    const val CONTENT = "guide_content"
    const val DIAL = "guide_dial"
}

/** Minutes from twelve o'clock on the face: 10:20. */
private const val SAMPLE_NOW = 620f

/**
 * 10:00 to 11:00 under way, 13:00 to 14:00 in a green calendar, 15:00 to 15:45 in an orange one:
 * the quiet arcs in their calendars' colours, as on Today.
 */
private val SAMPLE_ARCS = listOf(
    DialArc(from = 60f, sweep = 60f, focus = false, color = 0xFF0B8043.toInt()),
    DialArc(from = 180f, sweep = 45f, focus = false, color = 0xFFF4511E.toInt()),
    DialArc(from = 600f, sweep = 60f, focus = true, underWay = true),
)
