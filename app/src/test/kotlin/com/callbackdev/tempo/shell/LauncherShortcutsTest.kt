package com.callbackdev.tempo.shell

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.FromTextActivity
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** The launcher's two shortcuts say themselves in the app's language, whichever it is now. */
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

    private fun labels() = ShortcutManagerCompat.getDynamicShortcuts(app)
        .sortedBy { it.rank }
        .map { it.shortLabel.toString() to it.longLabel.toString() }

    private fun Context.inLanguage(locale: Locale): Context =
        createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) })
}
