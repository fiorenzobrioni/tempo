package com.callbackdev.tempo.shell

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.callbackdev.tempo.FromTextActivity
import com.callbackdev.tempo.R

/**
 * The launcher's long press (VISION.md, System surfaces; owner, PLANNING.md §15):
 *
 * 1. "New event": it opens Tempo, which hands the new event to the calendar app at the next half
 *    hour; Back from the calendar app lands on Today, where the new event then shows.
 * 2. "Write event" (PLANNING.md §11 step 12.2; ADR 0007, decision 1): the sheet's own field, over
 *    the home screen, the keyboard up. Until step 12.3 draws its own, it wears "New event"'s icon.
 *
 * Dynamic, not declared in XML: a static shortcut names its package, and the debug build's is
 * another (`.debug`). The launcher keeps them, with the words they were given: published again
 * when either's are not the app's words any more (the reader changed the app's language), and
 * left alone otherwise, which spares the launcher's rate limit.
 */
object LauncherShortcuts {
    const val EXTRA_NEW_EVENT = "com.callbackdev.tempo.extra.NEW_EVENT"
    private const val NEW_EVENT = "new_event"
    private const val WRITE_EVENT = "write_event"

    /** Publishes the two; true where the launcher was told anything. */
    fun publish(context: Context): Boolean {
        val words = mapOf(
            NEW_EVENT to context.labels(R.string.shortcut_new_event, R.string.shortcut_new_event_long),
            WRITE_EVENT to context.labels(R.string.shortcut_write_event, R.string.shortcut_write_event_long),
        )
        val published = ShortcutManagerCompat.getDynamicShortcuts(context)
            .associate { it.id to (it.shortLabel.toString() to it.longLabel?.toString()) }
        if (published == words) return false
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
        val icon = IconCompat.createWithResource(context, R.drawable.ic_shortcut_new_event)
        val shortcuts = listOf(
            shortcut(context, NEW_EVENT, words, icon, rank = 0)
                .setIntent(Intent(launch).setAction(Intent.ACTION_VIEW).putExtra(EXTRA_NEW_EVENT, true))
                .build(),
            shortcut(context, WRITE_EVENT, words, icon, rank = 1)
                .setIntent(
                    Intent(Door.ACTION_WRITE_EVENT).setComponent(ComponentName(context, FromTextActivity::class.java)),
                )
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
        icon: IconCompat,
        rank: Int,
    ): ShortcutInfoCompat.Builder {
        val (short, long) = words.getValue(id)
        return ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(short)
            .setLongLabel(long)
            .setIcon(icon)
            .setRank(rank)
    }

    /** A shortcut's two labels, the short one a launcher may show alone and the long one. */
    private fun Context.labels(short: Int, long: Int): Pair<String, String> = getString(short) to getString(long)
}
