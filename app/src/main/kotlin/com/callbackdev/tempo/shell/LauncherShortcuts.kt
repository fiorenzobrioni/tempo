package com.callbackdev.tempo.shell

import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.callbackdev.tempo.R

/**
 * The launcher's long press (VISION.md, System surfaces; owner, PLANNING.md §15):
 *
 * 1. "New event": it opens Tempo, which hands the new event to the calendar app at the next half
 *    hour; Back from the calendar app lands on Today, where the new event then shows.
 * 2. "Write event" (PLANNING.md §11 steps 12.2 and 12.3; ADR 0007, decision 1): the sheet's own
 *    field, over the home screen, the keyboard up; the page with a pencil where the plus is.
 *
 * Dynamic, not declared in XML: a static shortcut names its package, and the debug build's is
 * another (`.debug`). The launcher keeps them, with the words and the icons they were given:
 * published again when either's words are not the app's any more (the reader changed the app's
 * language) or their icons are of an older [LOOK], and left alone otherwise, which spares the
 * launcher's rate limit.
 */
object LauncherShortcuts {
    const val EXTRA_NEW_EVENT = "com.callbackdev.tempo.extra.NEW_EVENT"
    private const val NEW_EVENT = "new_event"
    private const val WRITE_EVENT = "write_event"

    /**
     * The icons' edition, kept in each shortcut's extras: the launcher gives an app its shortcuts
     * back without their icons, so a new drawing is told by this number, raised with it. 1 was
     * «Write event» on «New event»'s icon (step 12.2); 2 its own (step 12.3).
     */
    private const val LOOK = 2
    private const val LOOK_KEY = "look"

    /** Publishes the two; true where the launcher was told anything. */
    fun publish(context: Context): Boolean {
        val words = mapOf(
            NEW_EVENT to context.labels(R.string.shortcut_new_event, R.string.shortcut_new_event_long),
            WRITE_EVENT to context.labels(R.string.shortcut_write_event, R.string.shortcut_write_event_long),
        )
        val published = ShortcutManagerCompat.getDynamicShortcuts(context).associate {
            it.id to Published(it.shortLabel.toString(), it.longLabel?.toString(), it.extras?.getInt(LOOK_KEY))
        }
        if (published == words.mapValues { (_, w) -> Published(w.first, w.second, LOOK) }) return false
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
        val shortcuts = listOf(
            shortcut(context, NEW_EVENT, words, R.drawable.ic_shortcut_new_event, rank = 0)
                .setIntent(Intent(launch).setAction(Intent.ACTION_VIEW).putExtra(EXTRA_NEW_EVENT, true))
                .build(),
            shortcut(context, WRITE_EVENT, words, R.drawable.ic_shortcut_write_event, rank = 1)
                .setIntent(Door.writing(context))
                .build(),
        )
        return try {
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        } catch (_: IllegalStateException) {
            // The launcher's rate limit: the next start publishes them.
            false
        }
    }

    private fun shortcut(
        context: Context,
        id: String,
        words: Map<String, Pair<String, String>>,
        icon: Int,
        rank: Int,
    ): ShortcutInfoCompat.Builder {
        val (short, long) = words.getValue(id)
        return ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(short)
            .setLongLabel(long)
            .setIcon(IconCompat.createWithResource(context, icon))
            .setExtras(PersistableBundle().apply { putInt(LOOK_KEY, LOOK) })
            .setRank(rank)
    }

    /** A shortcut as the launcher keeps it: what tells whether it must be published again. */
    private data class Published(val short: String, val long: String?, val look: Int?)

    /** A shortcut's two labels, the short one a launcher may show alone and the long one. */
    private fun Context.labels(short: Int, long: Int): Pair<String, String> = getString(short) to getString(long)
}
