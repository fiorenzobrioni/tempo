package com.callbackdev.tempo.feature.fromtext

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.tempo.core.designsystem.components.CalendarDot
import com.callbackdev.tempo.core.designsystem.components.SwitchRow
import com.callbackdev.tempo.core.designsystem.format.uses24Hour
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons
import com.callbackdev.tempo.core.designsystem.theme.ScreenMargin
import com.callbackdev.tempo.core.designsystem.theme.TempoMotion
import com.callbackdev.tempo.core.designsystem.theme.reducedMotion
import com.callbackdev.tempo.core.designsystem.theme.tabular
import com.callbackdev.tempo.core.domain.text.DraftDay
import com.callbackdev.tempo.core.domain.text.DraftEdit
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import com.callbackdev.tempo.core.designsystem.R as DesignR

/**
 * What the sheet's touches do: the view model's corrections, the ways out, and once the event is in
 * the calendar, its page there ([view]) and the text's next appointment ([show]). In the sheet's
 * own field (PLANNING.md §11 step 12.2): its text at each change ([type]), a text pasted ([paste])
 * «Write another» ([another]), and the calendar app's own form in place of the field ([blank]).
 */
data class FromTextActions(
    val type: (String) -> Unit = {},
    val paste: (String) -> Unit = {},
    val another: () -> Unit = {},
    val blank: () -> Unit = {},
    val title: (String) -> Unit = {},
    val place: (String) -> Unit = {},
    val date: (LocalDate) -> Unit = {},
    val alternative: (Int) -> Unit = {},
    val start: (LocalTime) -> Unit = {},
    val end: (LocalTime) -> Unit = {},
    val wholeDay: (Boolean) -> Unit = {},
    val drop: (DraftPart) -> Unit = {},
    val attach: (Boolean) -> Unit = {},
    val show: (Int) -> Unit = {},
    val open: (FilledEvent) -> Unit = {},
    val view: (EventInstance) -> Unit = {},
    val close: () -> Unit = {},
)

object FromTextTags {
    const val LIST = "from_text_list"
    const val WHICH = "from_text_which"
    const val PREVIOUS = "from_text_previous"
    const val NEXT = "from_text_next"
    const val TITLE = "from_text_title"
    const val PLACE = "from_text_place"
    const val DATE = "from_text_date"
    const val START = "from_text_start"
    const val END = "from_text_end"
    const val ADD_TIME = "from_text_add_time"
    const val ADD_PLACE = "from_text_add_place"
    const val ALL_DAY = "from_text_all_day"
    const val DAY = "from_text_day"
    const val NOTES = "from_text_notes"
    const val ASK = "from_text_ask"
    const val TODAY = "from_text_today"
    const val TOMORROW = "from_text_tomorrow"
    const val CHOOSE_DATE = "from_text_choose_date"
    const val ATTACH = "from_text_attach"
    const val MESSAGE = "from_text_message"
    const val CHANGE = "from_text_change"
    const val NOT_THIS = "from_text_not_this"
    const val NO_APP = "from_text_no_app"
    const val OPEN = "from_text_open"
    const val BLANK = "from_text_blank"
    const val CANCEL = "from_text_cancel"
    const val CLOSE = "from_text_close"
    const val PICKER_OK = "from_text_picker_ok"
    const val DONE = "from_text_done"
    const val SAVED = "from_text_saved"
    const val ANOTHER = "from_text_another"
    const val PROPOSE = "from_text_propose"
    const val SEE = "from_text_see"
    const val FINISH = "from_text_finish"
    const val FIELD = "from_text_field"
    const val PASTE = "from_text_paste"
    const val WHEN = "from_text_when"
    const val TITLE_READ = "from_text_title_read"
    const val MONTH_DAY = "from_text_month_day"
    const val WRITE_ANOTHER = "from_text_write_another"

    fun alternative(index: Int) = "from_text_alternative_$index"

    fun part(part: DraftPart) = "from_text_part_${part.name}"
}

/**
 * The sheet with its view model: live while it is on screen, read again each time the reader
 * comes back to it, and gone with nothing left running (PLANNING.md §9).
 *
 * @param onOpen «Open in calendar»: the event as proposed and corrected, for the calendar app's
 *   new-event page. Called once the view model has read the dates around it ([FromTextViewModel.leaving]):
 *   what is saved there is found on the way back.
 * @param onView «See in calendar»: the event saved, for its page in the calendar app.
 * @param onBlank the calendar app's new-event page with nothing written, from its start.
 * @param onClose «Cancel», «Close», «Done», or the sheet swiped away.
 */
@Composable
fun FromTextRoute(
    onOpen: (FilledEvent) -> Unit,
    onBlank: (Instant) -> Unit,
    onView: (EventInstance) -> Unit,
    onClose: () -> Unit,
    viewModel: FromTextViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.reread()
        onPauseOrDispose { }
    }
    val scope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf<Job?>(null) }
    val open = { event: FilledEvent ->
        // A second touch while the first is on its way opens nothing twice.
        if (leaving?.isActive != true) {
            leaving = scope.launch {
                // What the view model hands back: the event shown, or none where the field's
                // text, read at once, changed it (the sheet then shows it for a second touch).
                viewModel.leaving(event)?.let(onOpen)
            }
        }
    }
    val actions = remember(viewModel, onOpen, onBlank, onView, onClose) {
        FromTextActions(
            type = { viewModel.type(it) },
            paste = { viewModel.type(it, pasted = true) },
            another = viewModel::clear,
            blank = { onBlank(viewModel.blankStart()) },
            title = viewModel::setTitle,
            place = viewModel::setPlace,
            date = viewModel::setDate,
            alternative = viewModel::chooseAlternative,
            start = viewModel::setStart,
            end = viewModel::setEnd,
            wholeDay = viewModel::setWholeDay,
            drop = viewModel::drop,
            attach = viewModel::setAttach,
            show = viewModel::show,
            open = open,
            view = onView,
            close = onClose,
        )
    }
    // Nothing until the text is read: the sheet comes up whole, at its height.
    state?.let { FromTextSheet(it, actions) }
}

/**
 * The proposal, in a sheet from the bottom over the app the text came from (ADR 0006, decision
 * 1): never taller than its content, never wider than a page's column.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FromTextSheet(state: FromTextUiState, actions: FromTextActions) {
    // Open or closed, never half open.
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    // A button that closes sends the sheet down as a swipe does, and leaves once it is down:
    // over another app there is no page of Tempo's for it to vanish from.
    val inSheet = remember(actions) {
        actions.copy(close = { scope.launch { sheet.hide() }.invokeOnCompletion { actions.close() } })
    }
    ModalBottomSheet(onDismissRequest = actions.close, sheetState = sheet) {
        FromTextContent(state, inSheet)
    }
}

/** Which picker is open over the sheet. */
private enum class Picking {
    DATE,
    START,
    END,
}

/**
 * The sheet's content: the event proposed, or, once it is in the calendar, the event saved.
 *
 * Opened on its own field (PLANNING.md §11 step 12.2), the field's text is kept here, above both, so
 * «Done» and «Write another» find it, and a rotation keeps it with the cursor where it was; each
 * change of it is told to the view model ([FromTextActions.type]), the same text again being no
 * change there.
 */
@Composable
internal fun FromTextContent(state: FromTextUiState, actions: FromTextActions, modifier: Modifier = Modifier) {
    if (state.written == null) {
        if (state is FromTextUiState.Done) {
            DoneContent(state, actions, modifier)
        } else {
            DraftContent(state, actions, field = null, modifier)
        }
        return
    }
    val field = rememberSaveable(saver = FieldSaver) { TextFieldState(state.text, TextRange(state.text.length)) }
    val latest by rememberUpdatedState(actions)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { latest.type(it) }
    }
    val inField = remember(actions, field) {
        actions.copy(
            paste = { clip ->
                val text = clip.take(FIELD_LENGTH)
                field.setTextAndPlaceCursorAtEnd(text)
                actions.paste(text)
            },
            another = {
                actions.another()
                field.clearText()
            },
        )
    }
    if (state is FromTextUiState.Done) {
        DoneContent(state, inField, modifier)
    } else {
        DraftContent(state, inField, field, modifier)
    }
}

/**
 * The proposal, top to bottom (PLANNING.md §11 step 11.4): what it is for; the title; the
 * date and the times as chips; the place; what the day already holds, in a sentence; what the
 * reader is told of the reading, a quiet line each; whether the message goes with the event; the
 * message, with what was read underlined. It scrolls inside itself, and the two buttons stay at
 * its foot.
 *
 * Written in the sheet's own [field] (step 12.2), the order is the one a reader with the keyboard
 * up needs: the field, then the date and the times, then the day's sentence, the reason to write
 * here; under them what is changed less often, the title, the whole day, the place and the
 * message. The field is the message, underlined in place: no «From the message» under it.
 *
 * The title and the place are typed here and told to the view model as they change: what is on
 * screen while the reader types is the field's own, never a state on its way back.
 */
@Composable
private fun DraftContent(
    state: FromTextUiState,
    actions: FromTextActions,
    field: TextFieldState?,
    modifier: Modifier = Modifier,
) {
    val words = rememberFromTextWords(state)
    val focus = LocalFocusManager.current
    val titleFocus = remember { FocusRequester() }
    val placeFocus = remember { FocusRequester() }
    var picking by rememberSaveable { mutableStateOf<Picking?>(null) }
    var title by remember(state.text, state.which) {
        mutableStateOf(TextFieldValue(state.draft.title?.value.orEmpty()))
    }
    var place by remember(state.text, state.which) {
        mutableStateOf(TextFieldValue(state.draft.place?.value.orEmpty()))
    }
    // Kept across a rotation: «Add a place» touched and not yet written in is still a field.
    var placeShown by rememberSaveable(state.text, state.which) { mutableStateOf(state.draft.place != null) }
    val done = KeyboardActions(onDone = { focus.clearFocus() })
    val keys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
    val written = state.written

    val placeField = @Composable {
        OutlinedTextField(
            value = place,
            onValueChange = {
                place = it
                actions.place(it.text)
            },
            label = { Text(stringResource(R.string.from_text_place)) },
            maxLines = 2,
            keyboardOptions = keys,
            keyboardActions = done,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenMargin)
                .padding(bottom = 8.dp)
                .focusRequester(placeFocus)
                .testTag(FromTextTags.PLACE),
        )
    }
    val titleField = @Composable {
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                actions.title(it.text)
            },
            label = { Text(stringResource(R.string.from_text_title)) },
            textStyle = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            keyboardOptions = keys,
            keyboardActions = done,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenMargin)
                .focusRequester(titleFocus)
                .testTag(FromTextTags.TITLE),
        )
    }
    val attach = @Composable { proposal: FromTextUiState.Proposal ->
        if (proposal.canOpen) {
            SwitchRow(
                label = stringResource(R.string.from_text_attach),
                checked = proposal.attach,
                onChange = actions.attach,
                note = stringResource(R.string.from_text_attach_note),
                modifier = Modifier.testTag(FromTextTags.ATTACH),
            )
        }
    }

    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .testTag(FromTextTags.LIST),
        ) {
            Header(state, actions)
            if (field != null && written != null) {
                EventField(
                    field = field,
                    read = state.text,
                    marks = state.marks,
                    focusAtOnce = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin),
                )
                Forming(state) { shown ->
                    when (shown) {
                        is FromTextUiState.Proposal -> {
                            DateAndTimes(shown, words, actions, pick = { picking = it }, addPlace = null)
                            Day(shown, words)
                            Spacer(Modifier.height(4.dp))
                            titleField()
                            WholeDay(shown, actions, pick = { picking = it })
                            placeField()
                            if (shown.written?.attachable == true) attach(shown)
                        }

                        is FromTextUiState.NoDate -> if (shown.text.isEmpty()) {
                            Empty(field, actions)
                        } else {
                            When(shown, words, actions, pick = { picking = Picking.DATE })
                        }

                        is FromTextUiState.Done -> Unit
                    }
                }
            } else {
                titleField()
                when (state) {
                    is FromTextUiState.Proposal -> {
                        DateAndTimes(
                            state = state,
                            words = words,
                            actions = actions,
                            pick = { picking = it },
                            addPlace = { placeShown = true }.takeUnless { placeShown },
                        )
                        WholeDay(state, actions, pick = { picking = it })
                        if (placeShown) placeField()
                        Day(state, words)
                        attach(state)
                    }

                    is FromTextUiState.NoDate -> {
                        Ask(state, words, actions, pick = { picking = Picking.DATE })
                        // A place read where no date was is still what the text says: shown, and kept.
                        if (placeShown) placeField()
                    }

                    // The event saved has a content of its own.
                    is FromTextUiState.Done -> Unit
                }
                Text(
                    text = stringResource(R.string.from_text_message),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = ScreenMargin)
                        .padding(top = 8.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
                MessageText(
                    text = state.text,
                    marks = state.marks,
                    words = words,
                    onChange = { part ->
                        when (part) {
                            DraftPart.DATE -> picking = Picking.DATE

                            DraftPart.START -> picking = Picking.START

                            DraftPart.END, DraftPart.LENGTH -> picking = Picking.END

                            DraftPart.TITLE -> titleFocus.requestFocus()

                            // Underlined, so read in the text, so its field is drawn.
                            DraftPart.PLACE -> if (placeShown) placeFocus.requestFocus()
                        }
                    },
                    onDrop = { part ->
                        // The fields are the sheet's own: emptied here, as the draft is there.
                        if (part == DraftPart.TITLE) title = TextFieldValue("")
                        if (part == DraftPart.PLACE) {
                            place = TextFieldValue("")
                            placeShown = false
                        }
                        actions.drop(part)
                    },
                    modifier = Modifier.padding(horizontal = ScreenMargin).padding(bottom = 12.dp),
                )
            }
        }
        Foot(state, actions, field)
    }

    val start = state.draft.start?.value
    when (picking) {
        Picking.DATE -> DateDialog(
            // Written from the month, on the day chosen there.
            shown = state.draft.date?.value ?: written?.day ?: state.today,
            onPick = actions.date,
            onDismiss = { picking = null },
        )

        Picking.START -> TimeDialog(
            title = stringResource(R.string.from_text_part_start),
            shown = start ?: FIRST_TIME,
            uses24Hour = uses24Hour(state.clockFormat),
            onPick = actions.start,
            onDismiss = { picking = null },
        )

        Picking.END -> TimeDialog(
            title = stringResource(R.string.from_text_part_end),
            shown = state.draft.shownEnd() ?: FIRST_TIME,
            uses24Hour = uses24Hour(state.clockFormat),
            onPick = actions.end,
            onDismiss = { picking = null },
        )

        null -> Unit
    }
}

/**
 * What the sheet is for; and, of several appointments in one text, which one this is and the way
 * to the others.
 */
@Composable
private fun Header(state: FromTextUiState, actions: FromTextActions) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = ScreenMargin, end = 4.dp),
    ) {
        Text(
            text = stringResource(if (state.written != null) R.string.from_text_write else R.string.from_text_label),
            style = MaterialTheme.typography.titleSmall,
            color = quiet,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (state.count > 1) {
            // Said again as the arrows step it; not while the reader types, when a second
            // appointment written would be spoken over their own typing.
            val polite = state.written == null
            IconButton(
                onClick = { actions.show(state.which - 1) },
                enabled = state.which > 0,
                modifier = Modifier.testTag(FromTextTags.PREVIOUS),
            ) { Icon(TempoIcons.ChevronLeft, stringResource(R.string.from_text_previous), tint = quiet) }
            Text(
                text = stringResource(R.string.from_text_which, state.which + 1, state.count),
                style = MaterialTheme.typography.labelLarge.tabular(),
                modifier = Modifier
                    .then(if (polite) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
                    .testTag(FromTextTags.WHICH),
            )
            IconButton(
                onClick = { actions.show(state.which + 1) },
                enabled = state.which < state.count - 1,
                modifier = Modifier.testTag(FromTextTags.NEXT),
            ) { Icon(TempoIcons.ChevronRight, stringResource(R.string.from_text_next), tint = quiet) }
        }
    }
}

/**
 * When the event is: its date and its times as chips, each a touch away from its picker; and the
 * other dates the text could mean, offered beside them.
 *
 * @param addPlace «Add a place», where the place's field is not drawn yet; null for none.
 */
@Composable
private fun DateAndTimes(
    state: FromTextUiState.Proposal,
    words: FromTextWords,
    actions: FromTextActions,
    pick: (Picking) -> Unit,
    addPlace: (() -> Unit)?,
) {
    val draft = state.draft
    val start = draft.start?.value
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 4.dp),
    ) {
        Chip(
            text = words.chip(state.date, state.today),
            said = stringResource(R.string.from_text_date_is, words.full(state.date, state.today)),
            icon = TempoIcons.Calendar,
            tag = FromTextTags.DATE,
            onClick = { pick(Picking.DATE) },
        )
        val end = draft.shownEnd()
        if (!draft.allDay && start != null && end != null) {
            Chip(
                text = words.time(start),
                said = stringResource(R.string.from_text_start_is, words.time(start)),
                icon = TempoIcons.Clock,
                tag = FromTextTags.START,
                onClick = { pick(Picking.START) },
            )
            Chip(
                text = words.until(end),
                said = stringResource(R.string.from_text_end_is, words.time(end)),
                icon = null,
                tag = FromTextTags.END,
                onClick = { pick(Picking.END) },
            )
        } else {
            Chip(
                text = stringResource(R.string.from_text_add_time),
                said = null,
                icon = TempoIcons.Plus,
                tag = FromTextTags.ADD_TIME,
                onClick = addTime(draft, actions, pick),
            )
        }
        if (addPlace != null) {
            Chip(
                text = stringResource(R.string.from_text_add_place),
                said = null,
                icon = TempoIcons.Plus,
                tag = FromTextTags.ADD_PLACE,
                onClick = addPlace,
            )
        }
        draft.alternatives.forEachIndexed { index, other ->
            Chip(
                text = stringResource(R.string.from_text_or, words.chip(other.value, state.today)),
                said = stringResource(R.string.from_text_or, words.full(other.value, state.today)),
                icon = null,
                tag = FromTextTags.alternative(index),
                onClick = { actions.alternative(index) },
            )
        }
    }
}

/** A time for a whole day: a whole day by the reader's word has its time kept, and taken back it is there again. */
private fun addTime(draft: DraftEdit, actions: FromTextActions, pick: (Picking) -> Unit): () -> Unit =
    { if (draft.start != null) actions.wholeDay(false) else pick(Picking.START) }

/** The whole day, a switch. */
@Composable
private fun WholeDay(state: FromTextUiState.Proposal, actions: FromTextActions, pick: (Picking) -> Unit) {
    val draft = state.draft
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = draft.allDay,
                role = Role.Switch,
                onValueChange = { on -> if (on) actions.wholeDay(true) else addTime(draft, actions, pick)() },
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = ScreenMargin)
            .testTag(FromTextTags.ALL_DAY),
    ) {
        Text(
            text = stringResource(R.string.from_text_all_day),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = draft.allDay, onCheckedChange = null)
    }
}

/**
 * A value as a chip: what it says to the eye, and to a screen reader what it is first ([said]:
 * "Date: Saturday 12 December"); null where the words already say it ("Add a time").
 */
@Composable
private fun Chip(text: String, said: String?, icon: ImageVector?, tag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(text, maxLines = 1) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
        modifier = Modifier
            .then(if (said != null) Modifier.semantics { contentDescription = said } else Modifier)
            .testTag(tag),
    )
}

/**
 * The day as it already is, in one sentence (ADR 0006, decision 5), said again by a screen reader
 * when a correction changes it; then what the reader is told about the reading, a quiet line each.
 */
@Composable
private fun Day(state: FromTextUiState.Proposal, words: FromTextWords) {
    val day: DraftDay? = state.day
    val sentence = when {
        state.dayUnknown -> stringResource(R.string.from_text_day_unknown)
        day != null -> words.day(day, state.date)
        else -> null
    }
    val notes = state.notes.mapNotNull { words.note(it, state) }
    if (sentence == null && notes.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 4.dp, bottom = 8.dp),
    ) {
        if (sentence != null) {
            val scheme = MaterialTheme.colorScheme
            Text(
                text = sentence,
                style = MaterialTheme.typography.bodyLarge,
                color = if (state.dayUnknown) scheme.onSurfaceVariant else scheme.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(FromTextTags.DAY),
            )
        }
        if (notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.testTag(FromTextTags.NOTES)) {
                notes.forEach {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * No date: said, and asked, never guessed (ADR 0006, decision 4). With a time read, the day is
 * today or tomorrow more often than not, and both are a touch; any other is the picker's.
 */
@Composable
private fun Ask(state: FromTextUiState.NoDate, words: FromTextWords, actions: FromTextActions, pick: () -> Unit) {
    val start = state.draft.start?.value
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 12.dp, bottom = 8.dp),
    ) {
        Text(
            text = if (start != null) {
                stringResource(R.string.from_text_time_no_date, words.time(start))
            } else {
                stringResource(R.string.from_text_no_date)
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(FromTextTags.ASK),
        )
        if (state.cut) {
            Text(
                text = stringResource(R.string.from_text_note_cut),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (start != null) {
                FilledTonalButton(
                    onClick = { actions.date(state.today) },
                    modifier = Modifier.testTag(FromTextTags.TODAY),
                ) { Text(stringResource(R.string.from_text_today)) }
                FilledTonalButton(
                    onClick = { actions.date(state.today.plusDays(1)) },
                    modifier = Modifier.testTag(FromTextTags.TOMORROW),
                ) { Text(stringResource(R.string.from_text_tomorrow)) }
            }
            FilledTonalButton(onClick = pick, modifier = Modifier.testTag(FromTextTags.CHOOSE_DATE)) {
                Text(stringResource(R.string.from_text_choose_date))
            }
        }
    }
}

/**
 * What forms under the field as the reader writes (PLANNING.md §11 step 12.2): it grows from the
 * field, never a jump, each of its shapes (nothing yet, the question of the day, the proposal)
 * fading into the next and the sheet's height following on the theme's springs; within a shape the
 * values change in place. Under reduced motion the shapes cross in a plain fade, the height at once.
 */
@Composable
private fun Forming(state: FromTextUiState, content: @Composable (FromTextUiState) -> Unit) {
    val reduced = reducedMotion()
    AnimatedContent(
        targetState = state,
        contentKey = { it.shape() },
        transitionSpec = {
            (fadeIn(TempoMotion.effects(reduced)) togetherWith fadeOut(TempoMotion.effects(reduced)))
                .using(SizeTransform(clip = false) { _, _ -> if (reduced) snap() else TempoMotion.spatial() })
        },
        label = "forming",
    ) { shown ->
        Column(Modifier.fillMaxWidth().animateContentSize(if (reduced) snap() else TempoMotion.spatial())) {
            content(shown)
        }
    }
}

/** The shapes of what forms under the field. */
private enum class Shape {
    NOTHING,
    WHEN,
    PROPOSAL,
    DONE,
}

private fun FromTextUiState.shape(): Shape = when (this) {
    is FromTextUiState.Proposal -> Shape.PROPOSAL
    is FromTextUiState.NoDate -> if (text.isEmpty()) Shape.NOTHING else Shape.WHEN
    is FromTextUiState.Done -> Shape.DONE
}

/**
 * Under the empty field: «Paste», where the clipboard holds a text (ADR 0007, decision 5). The
 * example and the promise are the field's own, its placeholder and its line under it.
 */
@Composable
private fun Empty(field: TextFieldState, actions: FromTextActions) {
    val empty by remember(field) { derivedStateOf { field.text.isEmpty() } }
    if (rememberPasteOffered(watching = empty)) {
        PasteChip(
            onPaste = actions.paste,
            modifier = Modifier.padding(horizontal = ScreenMargin).padding(top = 4.dp, bottom = 4.dp),
        )
    }
}

/**
 * Words written with no date yet (PLANNING.md §11 step 12.2): the title read, quiet, and the day
 * asked, never guessed (ADR 0006, decision 4). The words are not finished, so nothing says a date
 * could not be found: the reader writes it, or touches today, tomorrow, the day the month had
 * chosen, or any other in the picker. Each touch is a correction: the words stay as written.
 */
@Composable
private fun When(state: FromTextUiState.NoDate, words: FromTextWords, actions: FromTextActions, pick: () -> Unit) {
    val start = state.draft.start?.value
    val title = state.draft.title?.value?.takeIf { it.isNotBlank() }
    val today = state.today
    val tomorrow = today.plusDays(1)
    // The month's day, where it is neither of the two already offered.
    val day = state.written?.day?.takeIf { it != today && it != tomorrow }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 8.dp, bottom = 8.dp),
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(FromTextTags.TITLE_READ),
            )
        }
        Text(
            text = if (start != null) {
                stringResource(R.string.from_text_when_time, words.time(start))
            } else {
                stringResource(R.string.from_text_when)
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(FromTextTags.WHEN),
        )
        if (state.cut) {
            Text(
                text = stringResource(R.string.from_text_note_cut),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // First: the reader chose it before they touched the button.
            if (day != null) {
                val full = words.full(day, today)
                FilledTonalButton(
                    onClick = { actions.date(day) },
                    modifier = Modifier
                        .semantics { contentDescription = full }
                        .testTag(FromTextTags.MONTH_DAY),
                ) { Text(words.chip(day, today)) }
            }
            FilledTonalButton(
                onClick = { actions.date(today) },
                modifier = Modifier.testTag(FromTextTags.TODAY),
            ) { Text(stringResource(R.string.from_text_today)) }
            FilledTonalButton(
                onClick = { actions.date(tomorrow) },
                modifier = Modifier.testTag(FromTextTags.TOMORROW),
            ) { Text(stringResource(R.string.from_text_tomorrow)) }
            FilledTonalButton(onClick = pick, modifier = Modifier.testTag(FromTextTags.CHOOSE_DATE)) {
                Text(stringResource(R.string.from_text_choose_date))
            }
        }
    }
}

/**
 * The sheet's foot, which does not scroll: «Cancel» and «Open in calendar», in the scheme's second
 * colour as the new-event button is everywhere. Where no app takes a new event the button is not
 * drawn and the sheet says why; with no date there is nothing to open yet. While the sheet's own
 * [field] is empty, the calendar app's form stands there instead, for a reader who would rather
 * fill it in: the new-event button opens this sheet, and that form is a touch further (PLANNING.md
 * §15, 24 Dec 2026). With the first letter it goes: a touch on it would lose what was written.
 */
@Composable
private fun Foot(state: FromTextUiState, actions: FromTextActions, field: TextFieldState?) {
    val filled = (state as? FromTextUiState.Proposal)?.filled
    val empty by remember(field) { derivedStateOf { field?.text?.isEmpty() == true } }
    Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 4.dp, bottom = 8.dp)) {
        if (!state.canOpen) {
            Text(
                text = stringResource(R.string.from_text_no_calendar_app),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp).testTag(FromTextTags.NO_APP),
            )
        }
        // The two wrap onto two lines where the text is large: neither is ever cut.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.canOpen && filled != null) {
                TextButton(onClick = actions.close, modifier = Modifier.testTag(FromTextTags.CANCEL)) {
                    Text(stringResource(DesignR.string.action_cancel))
                }
                Button(
                    onClick = { actions.open(filled) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.testTag(FromTextTags.OPEN),
                ) { Text(stringResource(R.string.from_text_open)) }
            } else {
                TextButton(onClick = actions.close, modifier = Modifier.testTag(FromTextTags.CLOSE)) {
                    Text(stringResource(R.string.from_text_close))
                }
                if (state.canOpen && empty) {
                    TextButton(onClick = actions.blank, modifier = Modifier.testTag(FromTextTags.BLANK)) {
                        Text(stringResource(R.string.from_text_blank))
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/**
 * Back from the calendar app with the event saved (PLANNING.md §11 step 11.5; ADR 0006, decision
 * 7): said in one sentence, which a screen reader says by itself as the reader returns, and under
 * it the event as the calendar holds it, which is the editor's last word and may not be what was
 * proposed: its calendar's mark, its title, its date and its times. Where the text names more
 * appointments, the next one is a touch away. Nothing here goes by itself: it stays until «Done»,
 * Back, or the sheet swiped away.
 */
@Composable
private fun DoneContent(state: FromTextUiState.Done, actions: FromTextActions, modifier: Modifier = Modifier) {
    val words = rememberFromTextWords(state)
    val scheme = MaterialTheme.colorScheme
    val next = state.next
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .testTag(FromTextTags.LIST),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                // The new event's colour, as the button that made it: the accent stays "now".
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(32.dp).background(scheme.secondaryContainer, CircleShape),
                ) {
                    Icon(
                        TempoIcons.Check,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.from_text_done),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        }
                        .testTag(FromTextTags.DONE),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp)
                    // One thing to a screen reader: the event, then when.
                    .semantics(mergeDescendants = true) { }
                    .testTag(FromTextTags.SAVED),
            ) {
                // Beside the title's first line, whatever the text size.
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp, 24.dp)) {
                    CalendarDot(state.event.color, ground = scheme.surfaceContainerLow)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(text = words.title(state.event), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = words.saved(state.event, state.today),
                        style = MaterialTheme.typography.bodyLarge.tabular(),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            if (next != null) {
                Text(
                    text = pluralStringResource(R.plurals.from_text_another, state.left, state.left),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 8.dp).testTag(FromTextTags.ANOTHER),
                )
                FilledTonalButton(
                    onClick = { actions.show(next) },
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp).testTag(FromTextTags.PROPOSE),
                ) {
                    Text(
                        stringResource(
                            if (state.left > 1) R.string.from_text_propose_next else R.string.from_text_propose,
                        ),
                    )
                }
            }
        }
        // As the proposal's foot: the two wrap onto two lines where the text is large.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 4.dp, bottom = 12.dp),
        ) {
            if (state.canView) {
                TextButton(onClick = { actions.view(state.event) }, modifier = Modifier.testTag(FromTextTags.SEE)) {
                    Text(stringResource(R.string.from_text_see))
                }
            }
            // Written in the sheet: the next event, in the same sheet, the field empty and the
            // keyboard up again.
            if (state.written != null) {
                TextButton(onClick = actions.another, modifier = Modifier.testTag(FromTextTags.WRITE_ANOTHER)) {
                    Text(stringResource(R.string.from_text_write_another))
                }
            }
            if (next == null) {
                Button(
                    onClick = actions.close,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.testTag(FromTextTags.FINISH),
                ) { Text(stringResource(R.string.from_text_finish)) }
            } else {
                // One filled button to a sheet: with an appointment left, it is «Propose it».
                TextButton(onClick = actions.close, modifier = Modifier.testTag(FromTextTags.FINISH)) {
                    Text(stringResource(R.string.from_text_finish))
                }
            }
        }
    }
}

/**
 * The end a chip shows and a picker opens on: the one said, or an hour after the start, which is
 * what the calendar app is handed when the text says no end.
 */
private fun DraftEdit.shownEnd(): LocalTime? = endTime ?: start?.value?.plus(DraftDay.UNSAID_LENGTH)

/** Where the time picker opens when the draft has no time yet: a place to start from, not a proposal. */
private val FIRST_TIME: LocalTime = LocalTime.of(9, 0)
