package com.callbackdev.tempo.core.model

import java.time.Instant

/**
 * An event filled in for the calendar app's new-event page (PLANNING.md §4.7): what the reader was
 * proposed and corrected, handed over to be saved there. Held in memory for the hand-off, never
 * stored, and never written to the calendar by Tempo.
 *
 * Its times are as the provider stores an event's ([EventInstance]): with [allDay], [begin] is
 * midnight UTC of the first date and [end] midnight UTC of the day after the last. What a calendar
 * app's editor wants to be given for them is the door's to know, not the page's.
 *
 * @property title null or blank where the reader left it empty: the editor shows its own hint.
 * @property place the event's location, as the reader would write it.
 * @property description the event's notes: the text the event was read in, when the reader
 *   attaches it.
 */
data class FilledEvent(
    val title: String?,
    val place: String? = null,
    val description: String? = null,
    val begin: Instant,
    val end: Instant,
    val allDay: Boolean = false,
) {
    /**
     * The times alone. The words are the reader's (the description is a message of theirs), and
     * what says an object in a log line or in an exception's message must not carry them.
     */
    override fun toString(): String = "FilledEvent(begin=$begin, end=$end, allDay=$allDay)"
}
