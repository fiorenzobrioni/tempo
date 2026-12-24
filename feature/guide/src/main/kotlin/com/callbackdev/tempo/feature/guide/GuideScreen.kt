package com.callbackdev.tempo.feature.guide

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.callbackdev.tempo.core.designsystem.components.DayDial
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons
import com.callbackdev.tempo.core.designsystem.theme.GroupShape
import com.callbackdev.tempo.core.designsystem.theme.ScreenMargin
import com.callbackdev.tempo.core.designsystem.theme.TempoMotion
import com.callbackdev.tempo.core.designsystem.theme.padding
import com.callbackdev.tempo.core.designsystem.theme.pageGutter
import com.callbackdev.tempo.core.designsystem.theme.reducedMotion
import com.callbackdev.tempo.core.domain.widget.DialArc

/** @param onToday whether the guide is opened from Today's tip: its chapter is then open, the others closed. */
@Composable
fun GuideRoute(onBack: () -> Unit, onToday: Boolean = false) {
    GuideScreen(onBack = onBack, opened = if (onToday) setOf(GuideChapter.TODAY) else emptySet())
}

/** The guide's chapters, in its order. */
enum class GuideChapter {
    SOURCE,
    TODAY,
    MONTH,
    HANDOVER,
    MESSAGE,
    WIDGETS,
    BATTERY,
    DATA,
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
 *
 * It opens on its chapters' titles, each a touch from what it says ([Chapter]).
 *
 * @param opened the chapters open as it opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit, modifier: Modifier = Modifier, opened: Set<GuideChapter> = emptySet()) {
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
        GuideContent(opened, Modifier.fillMaxSize().padding(padding))
    }
}

@Composable
private fun GuideContent(opened: Set<GuideChapter>, modifier: Modifier) {
    Column(
        modifier = modifier
            .testTag(GuideTags.CONTENT)
            .verticalScroll(rememberScrollState())
            .padding(pageGutter(sideInsets = false))
            .padding(start = ScreenMargin, end = ScreenMargin, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Paragraph(stringResource(R.string.guide_intro))
        Spacer(Modifier.height(8.dp))

        Chapter(TempoIcons.Calendar, R.string.guide_source_title, GuideChapter.SOURCE in opened) {
            Paragraph(stringResource(R.string.guide_source_p1))
            Feature(R.string.guide_source_choice_title, R.string.guide_source_choice_body)
            Feature(R.string.guide_source_all_day_title, R.string.guide_source_all_day_body)
            Feature(R.string.guide_source_declined_title, R.string.guide_source_declined_body)
            Feature(R.string.guide_source_work_title, R.string.guide_source_work_body)
        }

        Chapter(TempoIcons.Clock, R.string.guide_today_title, GuideChapter.TODAY in opened) {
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
        }

        Chapter(TempoIcons.Calendar, R.string.guide_month_title, GuideChapter.MONTH in opened) {
            Paragraph(stringResource(R.string.guide_month_p1))
            Feature(R.string.guide_month_marks_title, R.string.guide_month_marks_body)
            Feature(R.string.guide_month_day_title, R.string.guide_month_day_body)
            Feature(R.string.guide_month_far_title, R.string.guide_month_far_body)
            Feature(R.string.guide_month_only_title, R.string.guide_month_only_body)
        }

        Chapter(TempoIcons.Plus, R.string.guide_handover_title, GuideChapter.HANDOVER in opened) {
            Paragraph(stringResource(R.string.guide_handover_p1))
            Feature(R.string.guide_handover_event_title, R.string.guide_handover_event_body)
            Feature(R.string.guide_handover_new_title, R.string.guide_handover_new_body)
            Feature(R.string.guide_handover_day_title, R.string.guide_handover_day_body)
            Feature(R.string.guide_handover_reminders_title, R.string.guide_handover_reminders_body)
        }

        Chapter(TempoIcons.Message, R.string.guide_message_title, GuideChapter.MESSAGE in opened) {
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
        }

        Chapter(TempoIcons.Widgets, R.string.guide_widgets_title, GuideChapter.WIDGETS in opened) {
            Feature(R.string.guide_widgets_two_title, R.string.guide_widgets_two_body)
            Feature(R.string.guide_widgets_fit_title, R.string.guide_widgets_fit_body)
            Feature(R.string.guide_widgets_times_title, R.string.guide_widgets_times_body)
        }

        Chapter(TempoIcons.Battery, R.string.guide_battery_title, GuideChapter.BATTERY in opened) {
            Paragraph(stringResource(R.string.guide_battery_p1))
        }

        Chapter(TempoIcons.Shield, R.string.guide_data_title, GuideChapter.DATA in opened) {
            Paragraph(stringResource(R.string.guide_data_p1))
            Paragraph(stringResource(R.string.guide_data_p2))
        }
    }
}

// The prose kit.

/**
 * A chapter: its title, which a touch opens and closes, and under it, while open, what it says. The
 * guide is some two thousand words: read from end to end by nobody, and with every chapter open a
 * question's answer was ten screens of scrolling away (PLANNING.md §15, 24 Dec 2026). Several may be
 * open at a time, so opening one never moves the page under another.
 *
 * On the ground of the settings' groups, the page the guide opens from. A screen reader hears a
 * heading, whether it is open, and the way to open or close it.
 *
 * @param open whether it is open as the guide opens; from then on the reader's to say.
 */
@Composable
private fun Chapter(icon: ImageVector, @StringRes title: Int, open: Boolean, content: @Composable () -> Unit) {
    var opened by rememberSaveable { mutableStateOf(open) }
    val reduced = reducedMotion()
    val turn by animateFloatAsState(
        targetValue = if (opened) CHEVRON_UP else CHEVRON_DOWN,
        animationSpec = if (reduced) snap() else TempoMotion.spatialFast(),
        label = "chevron",
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = GroupShape) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { opened = !opened }
                    .semantics {
                        heading()
                        if (opened) {
                            collapse {
                                opened = false
                                true
                            }
                        } else {
                            expand {
                                opened = true
                                true
                            }
                        }
                    }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Decoration: the title beside it says it all.
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    TempoIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(turn),
                )
            }
            AnimatedVisibility(opened, enter = TempoMotion.enter(reduced), exit = TempoMotion.exit(reduced)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                ) { content() }
            }
        }
    }
}

/** The chevron's turns: down on a closed chapter, up on an open one. */
private const val CHEVRON_DOWN = 90f
private const val CHEVRON_UP = 270f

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
