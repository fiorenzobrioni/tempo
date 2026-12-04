package com.callbackdev.tempo.core.domain.text

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/**
 * One correction the reader made to a draft, kept as what it is so that it can be applied again to
 * another reading of a text that changes under their fingers (PLANNING.md §11 step 12.1; ADR 0007,
 * decision 3).
 *
 * A correction is a value, never a movement: where the sheet's [DraftEdit.withStart] carries the
 * end along, the end it carried is a correction of its own ([End] with `moved`), so a start applied
 * again never moves an end the reader wrote after it.
 *
 * The last word is the reader's, part by part. A correction of the date, the times or the whole day
 * remembers what the reading said of its part when it was made (`over`, as read and before any
 * correction; null where the text said none of it) and [holds] while a new reading says the same,
 * however it is written: "alle 20" written "alle ore 20" changes nothing. When the reader writes
 * another value there, the words win and the correction goes. The title and the place are the
 * reader's own words and hold whatever the text says.
 */
sealed interface DraftCorrection {
    /** Whether this correction still answers the words of [read], a new reading of the text. */
    fun holds(read: DraftEdit): Boolean

    /** [draft] with this correction made. */
    fun applyTo(draft: DraftEdit): DraftEdit

    /** The title the reader wrote; an empty one is no title. */
    data class Title(val text: String) : DraftCorrection {
        override fun holds(read: DraftEdit) = true

        override fun applyTo(draft: DraftEdit) = draft.withTitle(text)
    }

    /** The place the reader wrote; an empty one is no place. */
    data class Place(val text: String) : DraftCorrection {
        override fun holds(read: DraftEdit) = true

        override fun applyTo(draft: DraftEdit) = draft.withPlace(text)
    }

    /** The date the reader chose, from the picker or among the text's alternatives. */
    data class Date(val date: LocalDate, val over: LocalDate?) : DraftCorrection {
        override fun holds(read: DraftEdit) = read.date?.value == over

        override fun applyTo(draft: DraftEdit) = draft.withDate(date)
    }

    /** The start the reader set. */
    data class Start(val time: LocalTime, val over: LocalTime?) : DraftCorrection {
        override fun holds(read: DraftEdit) = read.start?.value == over

        override fun applyTo(draft: DraftEdit) = draft.startingAt(time)
    }

    /**
     * The end the reader set, which speaks for the length too; or, [moved], the end the sheet
     * carried along with a start they moved, which leaves the length as it was. Its words are the
     * end's and the length's: either written anew is the reader's new word on it.
     *
     * [from] is the start the end was set or carried for. Where the words then start the event at
     * another time (PLANNING.md §15, 4 Dec 2026, «The review before the merge»), the end the reader
     * set keeps what it said of the length, and moves with the start as the sheet's own gesture
     * moves it ([DraftEdit.withStart]): "alle 20" ended at 22:00, then written "alle 23", ends at
     * 01:00, never at 22:00 the next day. An end the sheet carried belongs to the start it was
     * carried with, and is no word of the reader's on any other: it goes with that start.
     */
    data class End(
        val time: LocalTime,
        val over: LocalTime?,
        val overLength: Duration?,
        val from: LocalTime,
        val moved: Boolean = false,
    ) : DraftCorrection {
        override fun holds(read: DraftEdit) = read.end?.value == over && read.length?.value == overLength

        override fun applyTo(draft: DraftEdit): DraftEdit {
            val start = draft.start?.value ?: return draft
            return when {
                start == from -> if (moved) draft.endMovedTo(time) else draft.withEnd(time)
                moved -> draft
                else -> draft.withEnd(start.plus(lasting(from, time)))
            }
        }
    }

    /** The reader's word on the whole day, over the start the text said. */
    data class WholeDay(val on: Boolean, val over: LocalTime?) : DraftCorrection {
        override fun holds(read: DraftEdit) = read.start?.value == over

        override fun applyTo(draft: DraftEdit) = draft.withWholeDay(on)
    }

    /** «Not this», of Phase 11's message: [part] is not what the reader means. */
    data class Drop(val part: DraftPart, val over: Any?) : DraftCorrection {
        override fun holds(read: DraftEdit) = read.said(part) == over

        override fun applyTo(draft: DraftEdit) = draft.without(part)
    }
}

/**
 * A draft as read in a text ([read], before any correction) and the reader's corrections of it, in
 * the order they were made; what the sheet shows is [draft], the one read with every correction
 * applied. Immutable: a correction or a new reading gives another.
 *
 * Every gesture is kept, none folded into another, so that applying them again to the same reading
 * gives exactly what the gestures gave one by one: for a text handed over, which never changes, the
 * sheet is what it was before corrections were kept apart. The list grows with the reader's
 * gestures, and is short.
 */
data class CorrectedDraft(val read: DraftEdit, val corrections: List<DraftCorrection> = emptyList()) {
    val draft: DraftEdit = corrections.fold(read) { draft, correction -> correction.applyTo(draft) }

    /**
     * The same corrections over [read], another reading of the text as it now stands: those whose
     * part the reader wrote anew are dropped, for good, and the others applied again in their order.
     */
    fun again(read: DraftEdit): CorrectedDraft = CorrectedDraft(read, corrections.filter { it.holds(read) })

    fun withTitle(text: String) = adding(DraftCorrection.Title(text))

    fun withPlace(text: String) = adding(DraftCorrection.Place(text))

    fun withDate(picked: LocalDate) = adding(DraftCorrection.Date(picked, read.date?.value))

    /** One of the other dates the text could mean, by its place among those offered now: kept as the date it is. */
    fun choose(index: Int): CorrectedDraft = draft.alternatives.getOrNull(index)?.let { withDate(it.value) } ?: this

    /** The start; and the end, where the sheet carries it along, as a correction of its own. */
    fun withStart(time: LocalTime): CorrectedDraft {
        val carried = draft.withStart(time).end?.takeIf { it != draft.end }
        val start = DraftCorrection.Start(time, read.start?.value)
        if (carried == null) return adding(start)
        val end = DraftCorrection.End(carried.value, read.end?.value, read.length?.value, from = time, moved = true)
        return adding(start, end)
    }

    /** The end; nothing, where there is no start for it to end (as the sheet has it). */
    fun withEnd(time: LocalTime): CorrectedDraft {
        val from = draft.start?.value ?: return this
        return adding(DraftCorrection.End(time, read.end?.value, read.length?.value, from))
    }

    fun withWholeDay(on: Boolean) = adding(DraftCorrection.WholeDay(on, read.start?.value))

    fun without(part: DraftPart) = adding(DraftCorrection.Drop(part, read.said(part)))

    private fun adding(vararg made: DraftCorrection) = copy(corrections = corrections + made)
}

/**
 * A text's drafts read again, each with the reader's corrections of the appointment it continues,
 * and the one on screen ([which]).
 */
data class Reread(val drafts: List<CorrectedDraft>, val which: Int)

/**
 * [read], a new reading of a text whose last one gave these drafts, each with the corrections of
 * the appointment it continues ([CorrectedDraft.again]); [which], the one on screen, followed
 * (PLANNING.md §15, 4 Dec 2026, «A correction follows its appointment»).
 *
 * Where the text names as many appointments as before, each continues the one in its place: the
 * reader is writing within them, and a date or a time written anew is theirs written again. Where it
 * names more or fewer, the places shift (an appointment written before another, or one deleted), and
 * an appointment continues the one read with the same date and start; one that matches none starts
 * with no correction: a correction dropped, never moved onto another appointment.
 */
fun List<CorrectedDraft>.reread(read: List<DraftEdit>, which: Int): Reread {
    val continued: List<Int?> = if (read.size == size) {
        read.indices.toList()
    } else {
        val left = indices.toMutableList()
        read.map { draft -> left.firstOrNull { this[it].read.sameAppointment(draft) }?.also(left::remove) }
    }
    val drafts = read.mapIndexed { n, draft -> continued[n]?.let { this[it].again(draft) } ?: CorrectedDraft(draft) }
    val shown = continued.indexOf(which).takeIf { it >= 0 } ?: which.coerceIn(0, maxOf(read.lastIndex, 0))
    return Reread(drafts, shown)
}

/** The same appointment, as two readings of a text say it: its date and its start as read. */
private fun DraftEdit.sameAppointment(other: DraftEdit) =
    date?.value == other.date?.value && start?.value == other.start?.value

/** How long an event from [from] to [until] lasts: an end before its start is the next day's, as [DraftEdit.times] has it. */
internal fun lasting(from: LocalTime, until: LocalTime): Duration =
    Duration.between(from, until).let { if (it.isNegative) it.plusDays(1) else it }

/** What this reading says of [part], as read: the value a [DraftCorrection.Drop] answered. */
internal fun DraftEdit.said(part: DraftPart): Any? = when (part) {
    DraftPart.TITLE -> title?.value
    DraftPart.DATE -> date?.value
    DraftPart.START -> start?.value
    DraftPart.END -> end?.value
    DraftPart.LENGTH -> length?.value
    DraftPart.PLACE -> place?.value
}
