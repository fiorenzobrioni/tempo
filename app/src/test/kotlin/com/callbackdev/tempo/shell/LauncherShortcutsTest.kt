package com.callbackdev.tempo.shell

import android.app.Application
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.FromTextActivity
import com.callbackdev.tempo.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/**
 * The launcher's two shortcuts say themselves in the app's language, whichever it is now, and
 * wear their own icons.
 */
@RunWith(AndroidJUnit4::class)
class LauncherShortcutsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `the two are published with the app's words, New event first`() {
        assertThat(LauncherShortcuts.publish(app)).isTrue()
        assertThat(labels()).containsExactly(
            "New event" to "New event in your calendar",
            "Write event" to "Write an event in words",
        ).inOrder()
    }

    @Test
    fun `a change of the app's language reaches the launcher`() {
        LauncherShortcuts.publish(app)
        assertThat(LauncherShortcuts.publish(app.inLanguage(Locale.ITALIAN))).isTrue()
        assertThat(labels()).containsExactly(
            "Nuovo evento" to "Nuovo evento nel tuo calendario",
            "Scrivi evento" to "Scrivi un evento a parole",
        ).inOrder()
    }

    @Test
    fun `the same words are published once`() {
        assertThat(LauncherShortcuts.publish(app)).isTrue()
        // Each start of Tempo asks again: the launcher is told nothing, and its rate limit is spared.
        assertThat(LauncherShortcuts.publish(app)).isFalse()
    }

    @Test
    fun `Write event opens the sheet's own field`() {
        LauncherShortcuts.publish(app)
        val write = ShortcutManagerCompat.getDynamicShortcuts(app).single { it.rank == 1 }.intent
        assertThat(write.action).isEqualTo(Door.ACTION_WRITE_EVENT)
        assertThat(write.component?.className).isEqualTo(FromTextActivity::class.java.name)
        assertThat(Door.of(write)).isEqualTo(Door.Written(day = null))
    }

    @Test
    fun `each wears its own icon`() {
        LauncherShortcuts.publish(app)
        val icons = app.getSystemService(ShortcutManager::class.java).dynamicShortcuts
            .sortedBy { it.rank }
            .map { it.icon()?.resId }
        assertThat(icons).containsExactly(R.drawable.ic_shortcut_new_event, R.drawable.ic_shortcut_write_event)
            .inOrder()
    }

    @Test
    fun `shortcuts with the app's words but an older icon are published again`() {
        // As step 12.2 left them: the same words, «Write event» on «New event»'s icon, no edition.
        val old = listOf(
            "new_event" to ("New event" to "New event in your calendar"),
            "write_event" to ("Write event" to "Write an event in words"),
        ).mapIndexed { rank, (id, words) ->
            ShortcutInfoCompat.Builder(app, id)
                .setShortLabel(words.first)
                .setLongLabel(words.second)
                .setIcon(IconCompat.createWithResource(app, R.drawable.ic_shortcut_new_event))
                .setIntent(Door.writing(app))
                .setRank(rank)
                .build()
        }
        ShortcutManagerCompat.setDynamicShortcuts(app, old)
        assertThat(LauncherShortcuts.publish(app)).isTrue()
        assertThat(LauncherShortcuts.publish(app)).isFalse()
        val write = app.getSystemService(ShortcutManager::class.java).dynamicShortcuts.single { it.rank == 1 }
        assertThat(write.icon()?.resId).isEqualTo(R.drawable.ic_shortcut_write_event)
    }

    /** The icon a shortcut was given: hidden on the phone, where the launcher keeps it apart. */
    private fun ShortcutInfo.icon(): Icon? = ShortcutInfo::class.java.getMethod("getIcon").invoke(this) as? Icon

    private fun labels() = ShortcutManagerCompat.getDynamicShortcuts(app)
        .sortedBy { it.rank }
        .map { it.shortLabel.toString() to it.longLabel.toString() }

    private fun Context.inLanguage(locale: Locale): Context =
        createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) })
}
