package com.callbackdev.tempo.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.model.UserSettings
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A card's inks through one Glance session, which outlives a change of the phone's theme. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-xhdpi")
class CardPaletteTest {
    @get:Rule val compose = createComposeRule()

    /** The phone in one theme or the other, as a card's context says it. */
    private fun phone(night: Int): Context {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(app.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        return app.createConfigurationContext(configuration)
    }

    @Test
    fun `a card redrawn after the phone turns dark takes the dark ground's inks`() {
        val look = WidgetLook(background = WidgetBackground.SYSTEM)
        val dark = phone(Configuration.UI_MODE_NIGHT_YES)
        val dress = widgetDressFor(dark, UserSettings())
        var context by mutableStateOf(phone(Configuration.UI_MODE_NIGHT_NO))
        lateinit var palette: WidgetPalette
        compose.setContent {
            palette = rememberCardPalette(context, look, dress, ground = null, night = isNight(context))
        }
        compose.runOnIdle { assertThat(palette.darkGround).isFalse() }
        compose.runOnIdle { context = dark }
        compose.runOnIdle { assertThat(palette).isEqualTo(widgetPalette(dark, look, dress)) }
        assertThat(palette.darkGround).isTrue()
    }
}
