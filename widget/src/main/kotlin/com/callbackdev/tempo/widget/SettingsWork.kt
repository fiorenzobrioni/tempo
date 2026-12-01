package com.callbackdev.tempo.widget

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * What a card's settings screen asks for, carried out by the process and not by the screen
 * (`docs/adr/0003-widgets.md`, decision 17; owner, 1 Dec 2026: the card "not always at once,
 * often many seconds or the wake from standby").
 *
 * The screen's own scope ends with the screen. A choice made as the reader leaves (a tap, then
 * «Done» or back at once) was cut short there: saved and never repainted, or not saved at all,
 * and the card stayed as it was until something else repainted it.
 * [scope] is the process's, so nothing a screen does to itself reaches the work.
 *
 * The saves are done one at a time, in the order asked: a coroutine starts in the caller's own
 * thread and takes its turn before it first suspends, so the order of the calls is the order of
 * the saves on any dispatcher. A repaint follows its own save and holds up nothing: a save never
 * waits for the repaint of the choice before it. A repaint carries no look of its own, it draws
 * what is saved when it runs, so repaints may overlap; what must hold is that the last one, as
 * the screen closes, comes after every save.
 */
internal class SettingsWork(private val scope: CoroutineScope) {
    private val saves = Mutex()

    /** [save], in its turn, and then [repaint]. */
    fun apply(save: suspend () -> Unit, repaint: suspend () -> Unit): Job =
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            saves.withLock { save() }
            repaint()
        }

    /** [repaint] once every save asked before this is done. */
    fun settle(repaint: suspend () -> Unit): Job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        saves.withLock { }
        repaint()
    }
}
