package com.callbackdev.tempo.feature.fromtext

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.tempo.core.calendar.CalendarChanges
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.core.calendar.CalendarRead
import com.callbackdev.tempo.core.calendar.CalendarSource
import com.callbackdev.tempo.core.data.settings.SettingsRepository
import com.callbackdev.tempo.core.domain.agenda.AgendaWindow
import com.callbackdev.tempo.core.domain.clock.newEventOn
import com.callbackdev.tempo.core.domain.clock.nextHalfHour
import com.callbackdev.tempo.core.domain.text.CorrectedDraft
import com.callbackdev.tempo.core.domain.text.DraftEdit
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.domain.text.TextEvent
import com.callbackdev.tempo.core.domain.text.WayBack
import com.callbackdev.tempo.core.domain.text.WrittenText
import com.callbackdev.tempo.core.domain.text.reread
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * The sheet that proposes the event read in a text (PLANNING.md §11 step 11.4; ADR 0006):
 *
 * - the text is read when it is given ([start], [read]), off the main thread, by the domain's
 *   own reader, into one draft for each appointment it names; reading is a function of the text,
 *   which can be given again, and nothing here knows where it came from;
 * - the drafts are kept as the reader corrects them, in memory;
 * - the date of the draft on screen is read from the calendar, with the reader's own choices
 *   (hidden calendars, declined invitations), and weighed against the draft's times
 *   ([DraftDay]): read again when the date changes, when the calendar changes
 *   (`CalendarChanges`, bound to the sheet's collection) and when the reader comes back
 *   ([reread]); a correction of the times weighs the same read again, with no query;
 * - the way back is checked, not trusted (ADR 0006, decision 7): as the reader leaves for the
 *   calendar app the dates around the draft are read, in every calendar ([leaving]); when they
 *   come back, and at each change of the calendar for [REVEAL_WINDOW] after, the same dates are
 *   read again, and an event that was not there is the one they saved ([WayBack]): the sheet says
 *   so from then on ([FromTextUiState.Done]). None found, the proposal stands as it was;
 * - a calendar app that did not open after all ([notOpened]) is said, not passed over in silence;
 * - a text written in the sheet's own field (PLANNING.md §11 step 12.1; ADR 0007) is given as it
 *   changes ([type]) and read after a pause in the typing; the reader's corrections are kept apart
 *   from each reading ([CorrectedDraft]) and weighed against the next, so the last word on each part
 *   is theirs; and only what the sheet has shown is handed over ([leaving]).
 *
 * Nothing runs once the sheet is gone: the flows stop five seconds after it (`WhileSubscribed`),
 * and there is no timer in it at all (§9).
 *
 * The text is the reader's: it is in this object's memory and in the saved state that brings the
 * sheet back after the process was put away, in no file, in no log line and in no exception's
 * message.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FromTextViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val source: CalendarSource,
    changes: CalendarChanges,
    private val saved: SavedStateHandle,
) : ViewModel() {
    /** The phone's clock; the tests' own. */
    internal var clock: Clock = Clock.systemDefaultZone()

    /** How long the typing pauses before the field's text is read: the tests' own. */
    internal var typingPause: Duration = TYPING_PAUSE

    /**
     * A text and what was read in it, with the reader's corrections: [which] of [drafts] is on
     * screen.
     *
     * @property saved the drafts found saved in the calendar, each by its place among [drafts].
     */
    private data class Reading(
        val text: String,
        val drafts: List<CorrectedDraft>,
        val which: Int = 0,
        val saved: Map<Int, SavedEvent> = emptyMap(),
    ) {
        val draft: DraftEdit get() = drafts[which].draft
    }

    /**
     * The sheet opened on its own field rather than on a text handed over (PLANNING.md §11 step
     * 12.1).
     *
     * @property day the date the month had chosen when the field was opened from it.
     * @property pasted a text came by «Paste» since the field was last empty.
     * @property order how a date of figures alone is read.
     */
    private data class Field(val day: LocalDate?, val pasted: Boolean, val order: NumericDateOrder)

    /**
     * What the dates around a draft held when it was handed to the calendar app, and when the
     * reader came back.
     *
     * @property which the draft handed over, by its place among the text's.
     * @property windows the dates read, and read again on the way back.
     * @property known the events they held, by their ids.
     * @property back the first return since; null while the reader is away.
     */
    private data class Awaiting(
        val which: Int,
        val windows: List<AgendaWindow>,
        val known: Set<Long>,
        val back: Instant? = null,
    )

    private val reading = MutableStateFlow<Reading?>(null)
    private val rereads = MutableStateFlow(0)
    private val awaiting = MutableStateFlow<Awaiting?>(null)
    private val writing = MutableStateFlow<Field?>(null)

    /** The field's text as last given ([type]); [pending] while it waits for its reading. */
    private var typed: String? = null
    private var pending: String? = null

    /** The calendar app's page did not open when asked: until the reader's next return. */
    private val refused = MutableStateFlow(false)

    /** The sheet is going away to be drawn again: its coming back is not the reader's. */
    private var turning = false
    private var reader: Job? = null

    private val settings: Flow<UserSettings> = settingsRepository.settings

    /**
     * One look at the phone: the calendar on [date], and whether an app takes a new event. Both
     * may have changed when the reader comes back.
     *
     * @property read null where there is no date to read.
     */
    private data class Snapshot(val date: LocalDate?, val read: CalendarRead?, val canOpen: Boolean)

    private val snapshots: Flow<Snapshot> = combine(
        reading.map { it?.draft?.date?.value }.distinctUntilChanged(),
        merge(rereads.map { }, changes.flow(restarts = rereads)),
    ) { date, _ -> date }
        .mapLatest { date ->
            val now = ZonedDateTime.now(clock)
            val today = now.toLocalDate()
            lookBack(now)
            Snapshot(
                date = date,
                // A date that has passed is not read: the sheet says it is past, and what that
                // day held is no help (`DraftDay.of`).
                read = date?.takeIf { it >= today }?.let { source.read(AgendaWindow.of(it, it, now.zone)) },
                canOpen = CalendarIntents.canOpen(context, CalendarIntents.insert(now.toInstant())),
            )
        }

    /** Null until the text is read: the sheet comes up whole. */
    val state: StateFlow<FromTextUiState?> = combine(reading, settings, snapshots, refused, writing, ::build)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    init {
        // Back after the process was put away: the text is read again, as it was the first time.
        val text = saved.get<String>(KEY_TEXT)
        if (saved.get<Boolean>(KEY_WRITTEN) == true) {
            val day = saved.get<String>(KEY_DAY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            open(Field(day, saved[KEY_PASTED] ?: false, order(saved[KEY_ORDER])), text.orEmpty())
        } else if (text != null) {
            load(text, saved[KEY_SUBJECT], order(saved[KEY_ORDER]))
        }
    }

    /**
     * The text the reader handed over, once: a sheet drawn again (a rotation) is given it again,
     * and keeps what it has.
     *
     * @param subject an email's, the title when the text names no appointment.
     * @param order how a date of figures alone is read, from the reader's language.
     */
    fun start(text: String, subject: String?, order: NumericDateOrder) {
        if (reader == null) read(text, subject, order)
    }

    /**
     * The sheet's own field, empty, once (PLANNING.md §11 step 12.1): a sheet drawn again keeps
     * what is written in it.
     *
     * @param day the date the month had chosen, offered when the text names a time and no day.
     * @param order how a date of figures alone is read, from the reader's language.
     */
    fun write(day: LocalDate?, order: NumericDateOrder) {
        if (writing.value != null || reading.value != null || reader != null) return
        saved[KEY_WRITTEN] = true
        saved[KEY_DAY] = day?.toString()
        saved[KEY_ORDER] = order.name
        saved[KEY_TEXT] = ""
        saved[KEY_PASTED] = false
        open(Field(day, pasted = false, order), "")
    }

    /**
     * The field's text, at each change; [pasted] where it came by «Paste». The text the sheet has
     * already is no change: a sheet drawn again gives it again, and nothing it holds is lost (the
     * event the reader is saving in the calendar app above all). Another is read after
     * [typingPause], the next change cancelling a reading still waiting; what was saved and what is
     * awaited belong to the text that was.
     */
    fun type(text: String, pasted: Boolean = false) {
        val door = writing.value ?: return
        if (text == typed) {
            if (pasted && !door.pasted && text.isNotEmpty()) mark(door.copy(pasted = true))
            return
        }
        typed = text
        // Once a paste came, the text is a message until the field is emptied.
        mark(door.copy(pasted = text.isNotEmpty() && (door.pasted || pasted)))
        saved[KEY_TEXT] = text.takeIf { it.length <= SAVED_LENGTH }
        awaiting.value = null
        reader?.cancel()
        pending = text
        reader = viewModelScope.launch {
            delay(typingPause.toMillis())
            readField(text)
        }
    }

    /** «Write another»: the field empty, nothing written, corrected or saved left; the door as it was. */
    fun clear() {
        val door = writing.value ?: return
        reader?.cancel()
        pending = null
        typed = ""
        awaiting.value = null
        mark(door.copy(pasted = false))
        saved[KEY_TEXT] = ""
        reading.value = empty()
    }

    /**
     * Where the calendar app's own form starts, for a reader who would rather fill it in than write
     * (PLANNING.md §15, 24 Dec 2026): on the month's day as a long touch on it starts one, else at
     * the next half hour.
     */
    fun blankStart(): Instant {
        val now = ZonedDateTime.now(clock)
        val day = writing.value?.day
        return if (day != null) newEventOn(day, now.toInstant(), now.zone) else nextHalfHour(now.toInstant(), now.zone)
    }

    private fun open(door: Field, text: String) {
        writing.value = door
        typed = text
        if (text.isEmpty()) {
            reading.value = empty()
        } else {
            pending = text
            reader = viewModelScope.launch { readField(text) }
        }
    }

    private fun mark(door: Field) {
        writing.value = door
        saved[KEY_PASTED] = door.pasted
    }

    /**
     * Reads the field's [text], and weighs the reader's corrections against what it says: the
     * corrections of each appointment it still names follow it, by its place or, where the text
     * names more or fewer, by its date and start ([reread]), and are kept where they still answer its
     * words ([CorrectedDraft.again]). An empty field starts again from nothing.
     */
    private suspend fun readField(text: String) {
        val door = writing.value ?: return
        val now = ZonedDateTime.now(clock)
        val read = withContext(Dispatchers.Default) {
            if (text.isBlank()) emptyList() else read(text, null, now, door.order)
        }.ifEmpty { listOf(DraftEdit()) }
        reading.update { old ->
            val kept = old?.drafts?.takeIf { text.isNotBlank() }.orEmpty()
            val again = kept.reread(read, which = old?.which ?: 0)
            Reading(text = text, drafts = again.drafts, which = again.which)
        }
        if (pending == text) pending = null
    }

    private fun empty() = Reading("", listOf(CorrectedDraft(DraftEdit())))

    /** Reads [text] in place of whatever was read before: the corrections made to that are gone with it. */
    fun read(text: String, subject: String?, order: NumericDateOrder) {
        // A text too long for the saved state (a whole page shared) is not kept there: the door
        // that brought it brings it again.
        saved[KEY_TEXT] = text.takeIf { it.length <= SAVED_LENGTH }
        saved[KEY_SUBJECT] = subject
        saved[KEY_ORDER] = order.name
        load(text, subject, order)
    }

    private fun load(text: String, subject: String?, order: NumericDateOrder) {
        reader?.cancel()
        // Whatever was handed over was another text's.
        awaiting.value = null
        reader = viewModelScope.launch {
            val now = ZonedDateTime.now(clock)
            val drafts = withContext(Dispatchers.Default) { read(text, subject, now, order) }
            // A text with nothing in it still has a sheet to draw: one that found no date.
            reading.value = Reading(text, drafts.ifEmpty { listOf(DraftEdit()) }.map(::CorrectedDraft))
        }
    }

    private fun read(text: String, subject: String?, now: ZonedDateTime, order: NumericDateOrder): List<DraftEdit> =
        TextEvent.read(text, subject, now.toLocalDate(), now.zone, order).drafts.map(DraftEdit::of)

    fun setTitle(text: String) = correct { it.withTitle(text) }

    fun setPlace(text: String) = correct { it.withPlace(text) }

    fun setDate(date: LocalDate) = correct { it.withDate(date) }

    /** One of the other dates the text could mean, by its place among them. */
    fun chooseAlternative(index: Int) = correct { it.choose(index) }

    fun setStart(time: LocalTime) = correct { it.withStart(time) }

    fun setEnd(time: LocalTime) = correct { it.withEnd(time) }

    fun setWholeDay(on: Boolean) = correct { it.withWholeDay(on) }

    /** «Not this»: [part] is not what the reader means. */
    fun drop(part: DraftPart) = correct { it.without(part) }

    /** Another of the appointments the text names, from 0. */
    fun show(which: Int) = reading.update { it?.copy(which = which.coerceIn(it.drafts.indices)) }

    /** Remembered: a reader who never wants the message in the event does not say so each time. */
    fun setAttach(on: Boolean) {
        viewModelScope.launch { settingsRepository.update { it.copy(attachMessage = on) } }
    }

    /**
     * Back on the sheet: the permission, the calendar and the calendar app may all have changed.
     * The first return since an event was handed over starts the [REVEAL_WINDOW] in which the one
     * saved is looked for; a later return ends it (the reader left the editor without saving).
     * A sheet drawn again ([turning]) is back too, but no return of the reader's: it ends nothing,
     * though it starts the look where the phone was turned while the reader was away.
     */
    fun reread() {
        val turned = turning
        turning = false
        awaiting.update { waiting ->
            when {
                waiting == null -> null
                waiting.back == null -> waiting.copy(back = clock.instant())
                turned -> waiting
                else -> null
            }
        }
        // A calendar app may be there now: looked for again, as the reader comes back.
        if (!turned) refused.value = false
        rereads.value++
    }

    /**
     * The sheet is going away to be drawn again at once (the phone turned): the [reread] that
     * follows is the same visit to the sheet, not a return from the calendar app.
     */
    fun turning() {
        turning = true
    }

    /**
     * «Open in calendar» opened nothing: the app that took a new event is gone, or refused this
     * one. Nothing was handed over, so nothing is looked for; and the sheet says no app can create
     * the event, in place of a button that does nothing, until the reader comes back to it.
     */
    fun notOpened() {
        awaiting.value = null
        refused.value = true
    }

    /**
     * «Open in calendar», before the calendar app's page opens, with the event the sheet showed
     * under the reader's finger ([shown]); returns the event to hand over, or null for none.
     *
     * The field's text still waiting for its pause is read at once: "alle 20" typed and the button
     * touched before the pause must not hand over the "alle 2" the sheet still showed. Where that
     * reading changes the event, nothing is handed over, and the sheet shows the event as it now
     * stands for a second touch: only what was shown is handed over (ADR 0007, decision 4).
     *
     * Then the dates around the draft on screen are read as they are, in every calendar, and kept
     * in memory; what is there when the reader comes back and is not there now is the event they
     * saved. Returns once they are read, which is when the caller opens the page. Without the
     * permission nothing is read, and nothing is looked for on the way back: the proposal stands.
     */
    suspend fun leaving(shown: FilledEvent): FilledEvent? {
        var event = shown
        val waiting = pending
        if (waiting != null) {
            reader?.cancel()
            readField(waiting)
            val now = filled() ?: return null
            if (!now.sameEvent(shown)) return null
            // The same event; its notes, where the text goes with it, are the text as it now is.
            event = now
        }
        val read = reading.value ?: return event
        val date = read.draft.date?.value ?: return event
        val now = ZonedDateTime.now(clock)
        val windows = WayBack.windows(now.toLocalDate(), date, now.zone)
        awaiting.value = held(windows)?.let { Awaiting(read.which, windows, WayBack.known(it)) }
        return event
    }

    /** The event as the sheet would hand it over now, as its state builds it; null where it has no date. */
    private suspend fun filled(): FilledEvent? {
        val read = reading.value ?: return null
        val state =
            build(read, settings.first(), Snapshot(null, null, canOpen = true), notOpened = false, writing.value)
        return (state as? FromTextUiState.Proposal)?.filled
    }

    /**
     * The same event in the calendar, with notes where the sheet showed it would have them: the
     * notes' words may be the text as it now is, but notes the sheet never offered (the last
     * keystroke made the text a message) are a change the reader has not seen.
     */
    private fun FilledEvent.sameEvent(other: FilledEvent) =
        title == other.title && place == other.place && begin == other.begin && end == other.end &&
            allDay == other.allDay && (description == null) == (other.description == null)

    /** What [windows] hold, in every calendar; null where the calendar cannot be read. */
    private suspend fun held(windows: List<AgendaWindow>): List<EventInstance>? {
        val instances = ArrayList<EventInstance>()
        for (window in windows) {
            val read = source.read(window) as? CalendarRead.Read ?: return null
            instances += read.instances
        }
        return instances
    }

    /**
     * The way back: once the reader has returned, and for [REVEAL_WINDOW], the dates read as they
     * left are read again. An event that was not there is the one they saved: kept with its draft,
     * for as long as the sheet is up, and looked for no more.
     */
    private suspend fun lookBack(now: ZonedDateTime) {
        val waiting = awaiting.value ?: return
        val back = waiting.back ?: return
        if (now.toInstant().isAfter(back.plus(REVEAL_WINDOW))) {
            awaiting.compareAndSet(waiting, null)
            return
        }
        val instances = held(waiting.windows) ?: return
        val event = WayBack.saved(instances, waiting.known) ?: return
        val found = SavedEvent(event, CalendarIntents.canOpen(context, CalendarIntents.view(event)))
        if (awaiting.compareAndSet(waiting, null)) {
            reading.update { it?.copy(saved = it.saved + (waiting.which to found)) }
        }
    }

    private fun correct(change: (CorrectedDraft) -> CorrectedDraft) = reading.update { read ->
        read?.copy(drafts = read.drafts.mapIndexed { n, draft -> if (n == read.which) change(draft) else draft })
    }

    private fun build(
        reading: Reading?,
        settings: UserSettings,
        snapshot: Snapshot,
        notOpened: Boolean,
        door: Field?,
    ): FromTextUiState? {
        if (reading == null) return null
        return fromTextState(
            text = reading.text,
            drafts = reading.drafts.map { it.draft },
            which = reading.which,
            settings = settings,
            // The read of another date, one correction ago, says nothing of this one.
            read = snapshot.read.takeIf { snapshot.date == reading.draft.date?.value },
            canOpen = snapshot.canOpen && !notOpened,
            now = ZonedDateTime.now(clock),
            saved = reading.saved,
            written = door?.let { Written(it.day, WrittenText.isMessage(reading.text, it.pasted)) },
        )
    }

    private fun order(name: String?): NumericDateOrder =
        NumericDateOrder.entries.firstOrNull { it.name == name } ?: NumericDateOrder.DAY_MONTH

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /**
         * The pause in the typing after which the field's text is read. The reading itself takes a
         * small part of it; the pause is for the eye (an hour read as "alle 2" while "alle 20" is
         * being typed would flicker), and short enough that the proposal keeps up.
         */
        val TYPING_PAUSE: Duration = Duration.ofMillis(250)

        /**
         * How long after the reader's return the event they saved is looked for: long enough for a
         * calendar app that writes the provider a moment after its page closes, short enough that
         * an event synced later from elsewhere is not taken for it.
         */
        val REVEAL_WINDOW: Duration = Duration.ofMinutes(1)

        const val KEY_TEXT = "text"
        const val KEY_SUBJECT = "subject"
        const val KEY_ORDER = "order"
        const val KEY_WRITTEN = "written"
        const val KEY_DAY = "day"
        const val KEY_PASTED = "pasted"

        /**
         * The longest text kept in the saved state, which Android carries in a transaction with
         * everything else the task saves: well under what one may hold.
         */
        const val SAVED_LENGTH = FIELD_LENGTH
    }
}
