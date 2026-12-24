package com.callbackdev.tempo

import android.app.LocaleManager
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.tempo.core.calendar.CalendarIntents
import com.callbackdev.tempo.core.data.settings.SettingsRepository
import com.callbackdev.tempo.core.domain.text.TextEvent
import com.callbackdev.tempo.core.model.EventInstance
import com.callbackdev.tempo.core.model.FilledEvent
import com.callbackdev.tempo.core.model.NumericDateOrder
import com.callbackdev.tempo.feature.fromtext.FromTextRoute
import com.callbackdev.tempo.feature.fromtext.FromTextViewModel
import com.callbackdev.tempo.shell.Door
import com.callbackdev.tempo.shell.ReaderTheme
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.util.Locale
import javax.inject.Inject

/**
 * The two doors a text comes in by (PLANNING.md §11 step 11.5; ADR 0006, decision 1): «Create
 * event» in another app's text selection menu, and Share. Both open the same sheet, over the app
 * the text came from: this activity's window has nothing of its own in it (`Theme.Tempo.Sheet`),
 * and none of Tempo's pages is under it. A third, Tempo's own (PLANNING.md §11 step 12.2; ADR
 * 0007): an explicit intent with [Door.ACTION_WRITE_EVENT], from the launcher's «Write event»,
 * opens the sheet on its own field, empty, the keyboard up. No filter names that action: no other
 * app is offered it, and one that sent it anyway would open an empty field and read nothing.
 *
 * It reads the door from the intent, gives the sheet's view model its text (or its field) once,
 * and opens what the sheet asks for: the calendar app's new-event page filled in, and, once the event is saved there,
 * its page. It gives nothing back to the app that opened it, keeps nothing (the text lives in the
 * view model and its saved state), and leaves no picture of the reader's message in the recents.
 */
@AndroidEntryPoint
class FromTextActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    private val viewModel: FromTextViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The selection menu opens this for a result, to put a text in place of the selected one.
        // Tempo has none to give: said now, whatever way the sheet is left.
        setResult(RESULT_CANCELED)
        setRecentsScreenshotEnabled(false)
        val door = Door.of(intent)
        if (door == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        // Once: drawn again after a rotation, the view model has its text already and keeps what
        // the reader corrected; back after the process was put away, it has read the text again
        // from its saved state, as it was the first time.
        when (door) {
            is Door.Handed -> viewModel.start(door.text, door.subject, numericOrder())
            is Door.Written -> viewModel.write(door.day, numericOrder())
        }
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            // Nothing until the settings are read: over another app, a frame in the wrong theme
            // is worse than a moment with none.
            settings?.let {
                ReaderTheme(it) {
                    FromTextRoute(
                        onOpen = ::open,
                        onBlank = ::blank,
                        onView = ::view,
                        onClose = ::finish,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }

    override fun onStop() {
        // Turned with the sheet up: the sheet that comes back is the same visit, not a return
        // from the calendar app, and the look for the event saved there goes on.
        if (isChangingConfigurations) viewModel.turning()
        super.onStop()
    }

    /**
     * «Open in calendar»: the calendar app's new-event page, where the reader saves the event or
     * does not. An app that was there when the sheet looked and takes nothing now (removed
     * meanwhile, or refusing this event) is said on the sheet, never a touch that does nothing.
     */
    private fun open(event: FilledEvent) {
        runCatching { startActivity(CalendarIntents.insert(event)) }.onFailure { viewModel.notOpened() }
    }

    /**
     * The calendar app's own form, in place of the field: the sheet has nothing to say after it and
     * goes, so back from it is the page the button is on, which brings the event saved into view.
     */
    private fun blank(start: Instant) {
        runCatching { startActivity(CalendarIntents.insert(start)) }
            .onSuccess { finish() }
            .onFailure { viewModel.notOpened() }
    }

    /** «See in calendar»: the event as saved, on its own page. */
    private fun view(event: EventInstance) {
        runCatching { startActivity(CalendarIntents.view(event)) }
    }

    /**
     * How a date of figures alone is read ("3/4"), from how the phone's own language and region
     * write one. The phone's, not the language Tempo was set to speak in the system's per-app
     * picker, which names no region: with Tempo in English on an Italian phone, "3/4" is still
     * the third of April.
     */
    private fun numericOrder(): NumericDateOrder {
        val phone = runCatching { getSystemService(LocaleManager::class.java)?.systemLocales }.getOrNull()
        val locale: Locale = phone?.takeUnless { it.isEmpty }?.get(0) ?: resources.configuration.locales[0]
        return TextEvent.order(DateFormat.getBestDateTimePattern(locale, DAY_AND_MONTH))
    }

    private companion object {
        /** The skeleton of a date in figures with no year: the locale's pattern for it says which comes first. */
        const val DAY_AND_MONTH = "dM"
    }
}
