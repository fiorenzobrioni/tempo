package com.callbackdev.tempo

import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.shell.LauncherShortcuts
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** The launcher's «New event»: the calendar app's page once per touch, and at no other start. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewEventShortcutTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    /** The actions of what Tempo starts, begun with the shortcut's intent and [flags]. */
    private fun startedWith(flags: Int): List<String?> {
        val calendarApp = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.calendar"
                name = "org.example.calendar.EditEventActivity"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(CalendarIntents.insert(Instant.EPOCH), calendarApp)
        val shortcut = Intent(app, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(LauncherShortcuts.EXTRA_NEW_EVENT, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or flags)
        return ActivityScenario.launch<MainActivity>(shortcut).use {
            compose.waitForIdle()
            generateSequence { shadowOf(app).nextStartedActivity }.map { it.action }.toList()
        }
    }

    @Test
    fun `a touch on the shortcut opens the calendar app's new event`() {
        assertThat(startedWith(flags = 0)).contains(Intent.ACTION_INSERT)
    }

    @Test
    fun `the same task started again from the recents opens Tempo alone`() {
        assertThat(startedWith(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).doesNotContain(Intent.ACTION_INSERT)
    }
}
