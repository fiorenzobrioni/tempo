package com.callbackdev.tempo.widget.refresh

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.CalendarContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import com.callbackdev.tempo.core.domain.agenda.NextBoundary
import com.callbackdev.tempo.core.model.Agenda
import com.callbackdev.tempo.widget.TempoWidgets
import com.callbackdev.tempo.widget.WidgetKind
import com.callbackdev.tempo.widget.logWidgetFailure
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/*
 * How the cards stay fresh (PLANNING.md §7, §9): pushed, never polled. Four ways in, nothing else:
 *
 * - the calendar changed, told by the provider itself: its `PROVIDER_CHANGED` broadcast, about a
 *   second after an app's edit (half a minute after a sync's), which the provider sends to
 *   receivers in the manifest too (`FLAG_RECEIVER_INCLUDE_BACKGROUND`, PLANNING.md §15, 9 Oct
 *   2026). The fast way: nothing waits on the job scheduler;
 * - the calendar changed, seen by a one-shot WorkManager job with a content-URI trigger on the
 *   provider: the safety net, for a maker's provider that does not send the broadcast. It costs
 *   nothing while nothing changes, and the next one is armed as soon as one starts (a content
 *   trigger fires once by design);
 * - the agenda changes by itself (an event starts or ends, a day begins, and the card's date with
 *   it): the next boundary's inexact, non-wakeup alarm, delivered when the phone is next awake,
 *   which is when someone can see the card. Two alarms for the one moment, whichever comes first
 *   ([WidgetRefreshArming.armBoundary]);
 * - the clock, the zone or the language changed, or the app was updated: the exempt broadcasts.
 *
 * Whatever asked stays until the cards are drawn (`TempoWidgets.repaintAll`): Glance draws in a
 * worker of Tempo's process that no job holds awake, and a process left cached may be frozen
 * with the card half drawn. The cards' clocks need none of it: they are the system's `TextClock`.
 */

/** Arms and disarms the two things a card leaves behind it: the calendar's trigger and the boundary's alarms. */
@Singleton
class WidgetRefreshArming @Inject constructor(@ApplicationContext private val context: Context) {
    /**
     * After a card is read at [now]: the calendar's trigger, and the alarms at [agenda]'s next
     * boundary, counting the moments events come onto the dial where an «At a glance» card is
     * placed. A card with no agenda still has a date to turn: midnight.
     */
    fun afterRender(agenda: Agenda?, now: ZonedDateTime) {
        Arming.launch { armCalendarTrigger(context) }
        armBoundary(
            context,
            agenda?.let { NextBoundary.after(it, now.zone, dial = TempoWidgets.has(context, WidgetKind.WORDS)) }
                ?: NextBoundary.midnight(now.toInstant(), now.zone),
        )
    }

    /** The last card is gone: nothing of Tempo waits on a calendar no card shows. */
    fun disarm() {
        runCatching {
            val work = WorkManager.getInstance(context)
            work.cancelAllWorkByTag(CALENDAR_TRIGGER)
            work.cancelUniqueWork(LEGACY_CALENDAR_WORK)
        }
        context.getSystemService(AlarmManager::class.java)?.let { alarms ->
            alarms.cancel(boundaryIntent(context, IN_USE))
            alarms.cancel(boundaryIntent(context, IN_BATTERY_SAVER))
        }
    }

    companion object {
        /**
         * The boundary [at], armed twice, both `RTC`: inexact and non-wakeup, so neither needs a
         * permission nor ever wakes the phone (PLANNING.md §9).
         *
         * - `setWindow` over [WINDOW], the shortest Android grants an inexact alarm: on a phone in
         *   use the card is late by ten minutes at most, where `set` may take an hour.
         * - `setAndAllowWhileIdle`, up to an hour late, for a phone in battery saver, which holds
         *   every other inexact alarm of an app out of use until the saver is off: the card would
         *   keep yesterday's date all day.
         *
         * Each has a pending intent of its own, so a new boundary replaces the old one in both; the
         * first to arrive draws the cards, and that drawing arms the next pair ([BoundaryGate]).
         */
        internal fun armBoundary(context: Context, at: Instant) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val millis = at.toEpochMilli()
            runCatching {
                alarms.setWindow(AlarmManager.RTC, millis, WINDOW.toMillis(), boundaryIntent(context, IN_USE, millis))
            }.onFailure { logWidgetFailure("Arming the boundary alarm failed", it) }
            runCatching {
                alarms.setAndAllowWhileIdle(
                    AlarmManager.RTC,
                    millis,
                    boundaryIntent(context, IN_BATTERY_SAVER, millis),
                )
            }.onFailure { logWidgetFailure("Arming the battery saver's boundary alarm failed", it) }
        }

        /** The tag of the calendar's trigger: one waiting at a time ([armCalendarTrigger]). */
        internal const val CALENDAR_TRIGGER = "tempo-widget-calendar-trigger"

        /** The single unique work of the first version, appended after each run; cancelled where found. */
        private const val LEGACY_CALENDAR_WORK = "tempo-widget-calendar-changed"

        /** How long a job or a receiver stays for the cards it asked to repaint. */
        internal const val JOB_DRAW_TIMEOUT_MILLIS = 20_000L
        internal const val RECEIVER_DRAW_TIMEOUT_MILLIS = 8_000L

        private val ArmLock = Mutex()
        private val Arming = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /**
         * The calendar's trigger: exactly one waiting. Tagged work rather than one unique name, so
         * the job that is running can arm the next before it repaints (a unique name would have
         * to wait behind it, and a change during its run went unseen until the next boundary).
         * The lock keeps two cards drawn at once from arming two. With [replaceWaiting], the one
         * waiting is dropped first: the provider's broadcast has told of the change it would fire
         * for, and a second repaint of the same change is work for nothing.
         *
         * A sync writes many rows at once: the job waits for the provider to be quiet for [QUIET]
         * (and never longer than [LONGEST] after the first change), so a sync is one repaint.
         */
        internal suspend fun armCalendarTrigger(context: Context, replaceWaiting: Boolean = false) {
            try {
                ArmLock.withLock {
                    val work = WorkManager.getInstance(context)
                    val waiting = work.getWorkInfosByTagFlow(CALENDAR_TRIGGER).first()
                        .filter { it.state == WorkInfo.State.ENQUEUED }
                    if (waiting.isNotEmpty() && !replaceWaiting) return@withLock
                    waiting.forEach { work.cancelWorkById(it.id).await() }
                    work.cancelUniqueWork(LEGACY_CALENDAR_WORK)
                    work.enqueue(calendarTrigger()).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logWidgetFailure("Arming the calendar's trigger failed", e)
            }
        }

        private fun calendarTrigger(): OneTimeWorkRequest = OneTimeWorkRequest.Builder(CalendarChangeWorker::class.java)
            .addTag(CALENDAR_TRIGGER)
            .setConstraints(
                Constraints.Builder()
                    .addContentUriTrigger(CalendarContract.CONTENT_URI, true)
                    .setTriggerContentUpdateDelay(QUIET)
                    .setTriggerContentMaxDelay(LONGEST)
                    .build(),
            )
            .build()

        /** The pending intent of one of the two alarms, by its [request]; the extra never tells two apart. */
        private fun boundaryIntent(context: Context, request: Int, boundary: Long = 0): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                request,
                Intent(context, BoundaryReceiver::class.java).putExtra(EXTRA_BOUNDARY, boundary),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        internal const val EXTRA_BOUNDARY = "com.callbackdev.tempo.widget.BOUNDARY"
        private const val IN_USE = 0
        private const val IN_BATTERY_SAVER = 1

        /** The shortest window Android 12 and up grants an inexact alarm: a shorter one is stretched to it. */
        internal val WINDOW: Duration = Duration.ofMinutes(10)
        private val QUIET: Duration = Duration.ofSeconds(3)
        private val LONGEST: Duration = Duration.ofSeconds(20)
    }
}

/**
 * The calendar changed: the next trigger armed first, so a change during this run is seen, then
 * every card drawn again, and the job kept until they are. With no card left, it arms nothing.
 */
class CalendarChangeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!TempoWidgets.hasWidgets(applicationContext)) return Result.success()
        WidgetRefreshArming.armCalendarTrigger(applicationContext)
        TempoWidgets.repaintAll(
            applicationContext,
            "Calendar changed (content trigger)",
            WidgetRefreshArming.JOB_DRAW_TIMEOUT_MILLIS,
        )
        return Result.success()
    }
}

/**
 * The provider's own word that the calendar changed (`PROVIDER_CHANGED` on
 * `content://com.android.calendar`). The waiting trigger is replaced before the repaint, so the
 * change is drawn once and a change after it is still seen.
 */
class CalendarChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_PROVIDER_CHANGED) return
        repaint(context, "Calendar changed (broadcast)") {
            WidgetRefreshArming.armCalendarTrigger(it, replaceWaiting = true)
        }
    }
}

/**
 * A boundary's alarm: the agenda changed by itself (an event began or ended, a day began). The next
 * midnight is armed before the repaint, which arms the real next boundary over it: were a read to
 * fail here, nothing else would be left to turn the card's date.
 */
class BoundaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val now = System.currentTimeMillis()
        val boundary = intent.getLongExtra(WidgetRefreshArming.EXTRA_BOUNDARY, now)
        if (!Gate.opens(boundary, now, SystemClock.elapsedRealtime())) return
        repaint(context, "Boundary") {
            WidgetRefreshArming.armBoundary(
                it,
                NextBoundary.midnight(Instant.ofEpochMilli(now), ZoneId.systemDefault()),
            )
        }
    }

    private companion object {
        val Gate = BoundaryGate()
    }
}

/**
 * One repaint a boundary, of the two alarms armed on it: a phone that wakes after both are due is
 * given both at once, before the first has drawn anything and armed the next pair. An alarm that
 * comes a moment before its boundary passes and is not counted: the card it draws is still the old
 * one, and the same boundary, armed again, must find the gate open. All times in milliseconds.
 */
internal class BoundaryGate {
    private var last: Long? = null
    private var openedAt = 0L

    /** Whether the alarm of [boundary], arriving at [now] by the clock and [elapsed] since boot, repaints. */
    fun opens(boundary: Long, now: Long, elapsed: Long): Boolean {
        if (now < boundary) return true
        if (boundary == last && elapsed - openedAt < TOGETHER_MILLIS) return false
        last = boundary
        openedAt = elapsed
        return true
    }

    private companion object {
        /** Two alarms delivered together arrive within moments; a clock set back meets its boundary again later. */
        const val TOGETHER_MILLIS = 60_000L
    }
}

/**
 * The exempt broadcasts (PLANNING.md §7): the clock set, the zone changed (a trip moves the
 * days), the language changed, the app updated. Received from the manifest, delivered by the
 * system only.
 */
class WidgetSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action in Actions) repaint(context, action.orEmpty().substringAfterLast('.'))
    }

    private companion object {
        val Actions = setOf(
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}

/**
 * Every card drawn again within the receiver's own time (`goAsync`), never a service: [before]
 * first, then the repaint, and the broadcast held open until the cards are drawn.
 */
private fun BroadcastReceiver.repaint(context: Context, why: String, before: (suspend (Context) -> Unit)? = null) {
    val app = context.applicationContext
    if (!TempoWidgets.hasWidgets(app)) return
    val pending = goAsync()
    Repaints.launch {
        try {
            before?.invoke(app)
            TempoWidgets.repaintAll(app, why, WidgetRefreshArming.RECEIVER_DRAW_TIMEOUT_MILLIS)
        } finally {
            pending.finish()
        }
    }
}

private val Repaints = CoroutineScope(SupervisorJob() + Dispatchers.Default)
