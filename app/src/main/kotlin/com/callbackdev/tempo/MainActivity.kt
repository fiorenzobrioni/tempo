package com.callbackdev.tempo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.core.data.settings.SettingsRepository
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.domain.clock.nextHalfHour
import com.callbackdev.tempo.shell.LauncherShortcuts
import com.callbackdev.tempo.shell.ReaderTheme
import com.callbackdev.tempo.shell.TempoRoot
import com.callbackdev.tempo.shell.isDark
import com.callbackdev.tempo.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * The activity of Tempo's own pages, edge to edge (the sheet drawn over another app has its own,
 * [FromTextActivity]). It wears the reader's appearance (theme, palette, typeface,
 * wallpaper colours), hands the pages to [TempoRoot], and answers the launcher's "New event"
 * ([LauncherShortcuts]) by handing a new event to the calendar app, over Today. On the way out it
 * has the widgets drawn again ([WidgetUpdater]).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    @Inject lateinit var widgets: WidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LauncherShortcuts.publish(this)
        if (savedInstanceState == null) newEventIfAsked(intent)
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val dark = settings?.theme.isDark()
            // The bars' ink follows the applied theme, not the system's: a reader who forces
            // light on a dark phone would otherwise get white icons on a white page.
            val view = LocalView.current
            DisposableEffect(dark) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
                onDispose { }
            }
            val current = settings
            if (current == null) {
                // One bare frame until the settings are read: flashing the wrong theme is worse.
                TempoTheme(darkTheme = dark) { Surface(Modifier.fillMaxSize()) { } }
            } else {
                ReaderTheme(current) { TempoRoot(current) }
            }
        }
    }

    /**
     * Leaving the app, the reader may have granted the calendar's permission, hidden a calendar or
     * changed one in the calendar app it opened: the home screen they return to shows it.
     */
    override fun onStop() {
        super.onStop()
        widgets.refreshNow()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        newEventIfAsked(intent)
    }

    /**
     * The shortcut's new event, once per touch, if a calendar app takes it; otherwise Today alone.
     * Not from the recents: a task the shortcut began keeps its intent, and Android starts it with
     * that intent again after a forced stop, when the reader asked for Tempo and for no event.
     */
    private fun newEventIfAsked(intent: Intent?) {
        if (intent?.getBooleanExtra(LauncherShortcuts.EXTRA_NEW_EVENT, false) != true) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        intent.removeExtra(LauncherShortcuts.EXTRA_NEW_EVENT)
        val insert = CalendarIntents.insert(nextHalfHour(Instant.now(), ZoneId.systemDefault()))
        if (CalendarIntents.canOpen(this, insert)) runCatching { startActivity(insert) }
    }
}
