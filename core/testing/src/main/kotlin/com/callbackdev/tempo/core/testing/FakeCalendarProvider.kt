package com.callbackdev.tempo.core.testing

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Instances
import com.callbackdev.tempo.core.model.Availability
import com.callbackdev.tempo.core.model.CalendarInfo
import com.callbackdev.tempo.core.model.EventInstance

/**
 * A stand-in for the system Calendar Provider, registered under its real authority by the view
 * models' tests (`Robolectric.setupContentProvider`): a page's or the sheet's dates are read through
 * the real `ContentResolver`, by the real source, for the window asked. It answers as the provider
 * does, with the instances that overlap the window, and counts what it was asked. `:core:calendar`
 * keeps its own, which also misses columns and revokes the permission mid-read.
 */
class FakeCalendarProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = projection.orEmpty().toList()
        val rows = when (uri.pathSegments.firstOrNull()) {
            "calendars" -> calendars.map(::row)

            "instances" -> {
                val from = uri.pathSegments[2].toLong()
                val to = uri.pathSegments[3].toLong()
                windows += from to to
                instances.filter { it.begin.toEpochMilli() < to && it.end.toEpochMilli() > from }.map(::row)
            }

            else -> emptyList()
        }
        return MatrixCursor(columns.toTypedArray()).apply {
            rows.forEach { row -> addRow(columns.map { row[it] }) }
        }
    }

    private fun row(calendar: CalendarInfo): Map<String, Any?> = mapOf(
        Calendars._ID to calendar.id,
        Calendars.CALENDAR_DISPLAY_NAME to calendar.name,
        Calendars.ACCOUNT_NAME to calendar.accountName,
        Calendars.ACCOUNT_TYPE to calendar.accountType,
        Calendars.CALENDAR_COLOR to calendar.color,
        Calendars.VISIBLE to if (calendar.visibleInProvider) 1 else 0,
        Calendars.IS_PRIMARY to if (calendar.isPrimary) 1 else 0,
        Calendars.SYNC_EVENTS to 1,
    )

    private fun row(event: EventInstance): Map<String, Any?> = mapOf(
        Instances.EVENT_ID to event.eventId,
        Instances.CALENDAR_ID to event.calendarId,
        Instances.BEGIN to event.begin.toEpochMilli(),
        Instances.END to event.end.toEpochMilli(),
        Instances.ALL_DAY to if (event.allDay) 1 else 0,
        Instances.TITLE to event.title,
        Instances.AVAILABILITY to
            if (event.availability == Availability.FREE) Instances.AVAILABILITY_FREE else Instances.AVAILABILITY_BUSY,
    )

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = error("Tempo never writes the calendar")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        error("Tempo never writes the calendar")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        error("Tempo never writes the calendar")

    companion object {
        @Volatile var calendars: List<CalendarInfo> = emptyList()

        @Volatile var instances: List<EventInstance> = emptyList()

        /** The windows whose instances were asked, in order, as their two instants' milliseconds. */
        val windows: MutableList<Pair<Long, Long>> = java.util.concurrent.CopyOnWriteArrayList()

        fun reset() {
            calendars = emptyList()
            instances = emptyList()
            windows.clear()
        }
    }
}
