package com.callbackdev.tempo.shell

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import com.callbackdev.tempo.core.model.ThemeMode
import com.callbackdev.tempo.core.model.UserSettings

/** Whether the reader's choice of theme is the dark one now; the phone's own while none is read yet. */
@Composable
internal fun ThemeMode?.isDark(): Boolean = when (this) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
}

/**
 * The reader's appearance over [content]: their theme, their dress, their typeface, the wallpaper's
 * colours if they asked for them. One place, so Tempo's pages and the sheet it draws over another
 * app are never dressed in two ways.
 */
@Composable
internal fun ReaderTheme(settings: UserSettings, content: @Composable () -> Unit) {
    TempoTheme(
        darkTheme = settings.theme.isDark(),
        dynamicColor = settings.dynamicColor,
        palette = settings.palette,
        font = settings.font,
        content = content,
    )
}
