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
import com.callbackdev.tempo.core.domain.text.DraftEdit
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.domain.text.TextEvent
import com.callbackdev.tempo.core.domain.text.WayBack
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
 * - a calendar app that did not open after all ([notOpened]) is said, not passed over in silence.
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

    /**
     * A text and what was read in it, as corrected since: [which] of [drafts] is on screen.
     *
     * @property saved the drafts found saved in the calendar, each by its place among [drafts].
     */
    private data class Reading(
        val text: String,
        val drafts: List<DraftEdit>,
        val which: Int = 0,
        val saved: Map<Int, SavedEvent> = emptyMap(),
    ) {
        val draft: DraftEdit get() = drafts[which]
    }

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
    val state: StateFlow<FromTextUiState?> = combine(reading, settings, snapshots, refused, ::build)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    init {
        // Back after the process was put away: the text is read again, as it was the first time.
        val text = saved.get<String>(KEY_TEXT)
        if (text != null) load(text, saved[KEY_SUBJECT], order(saved[KEY_ORDER]))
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
            val drafts = withContext(Dispatchers.Default) {
                TextEvent.read(text, subject, now.toLocalDate(), now.zone, order).drafts.map(DraftEdit::of)
            }
            // A text with nothing in it still has a sheet to draw: one that found no date.
            reading.value = Reading(text, drafts.ifEmpty { listOf(DraftEdit()) })
        }
    }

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
     * «Open in calendar», before the calendar app's page opens: the dates around the draft on
     * screen are read as they are, in every calendar, and kept in memory; what is there when the
     * reader comes back and is not there now is the event they saved. Returns once they are read,
     * which is when the caller opens the page. Without the permission nothing is read, and nothing
     * is looked for on the way back: the proposal stands.
     */
    suspend fun leaving() {
        val read = reading.value ?: return
        val date = read.draft.date?.value ?: return
        val now = ZonedDateTime.now(clock)
        val windows = WayBack.windows(now.toLocalDate(), date, now.zone)
        awaiting.value = held(windows)?.let { Awaiting(read.which, windows, WayBack.known(it)) }
    }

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

    private fun correct(change: (DraftEdit) -> DraftEdit) = reading.update { read ->
        read?.copy(drafts = read.drafts.mapIndexed { n, draft -> if (n == read.which) change(draft) else draft })
    }

    private fun build(
        reading: Reading?,
        settings: UserSettings,
        snapshot: Snapshot,
        notOpened: Boolean,
    ): FromTextUiState? {
        if (reading == null) return null
        return fromTextState(
            text = reading.text,
            drafts = reading.drafts,
            which = reading.which,
            settings = settings,
            // The read of another date, one correction ago, says nothing of this one.
            read = snapshot.read.takeIf { snapshot.date == reading.draft.date?.value },
            canOpen = snapshot.canOpen && !notOpened,
            now = ZonedDateTime.now(clock),
            saved = reading.saved,
        )
    }

    private fun order(name: String?): NumericDateOrder =
        NumericDateOrder.entries.firstOrNull { it.name == name } ?: NumericDateOrder.DAY_MONTH

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /**
         * How long after the reader's return the event they saved is looked for: long enough for a
         * calendar app that writes the provider a moment after its page closes, short enough that
         * an event synced later from elsewhere is not taken for it.
         */
        val REVEAL_WINDOW: Duration = Duration.ofMinutes(1)

        const val KEY_TEXT = "text"
        const val KEY_SUBJECT = "subject"
        const val KEY_ORDER = "order"

        /**
         * The longest text kept in the saved state, which Android carries in a transaction with
         * everything else the task saves: well under what one may hold.
         */
        const val SAVED_LENGTH = 50_000
    }
}
