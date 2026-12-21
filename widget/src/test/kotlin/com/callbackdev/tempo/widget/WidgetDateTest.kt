package com.callbackdev.tempo.widget

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.model.DateStyle
import com.callbackdev.tempo.widget.agenda.AgendaWidgetContent
import com.callbackdev.tempo.widget.words.WordsWidgetContent
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The date on a placed card: Tempo's own words, capital first as on Today, beside the system's clock. */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
class WidgetDateTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Every text a live card draws, the clocks' left out: they show the moment the test runs. */
    private fun texts(size: DpSize, content: @Composable () -> Unit): List<String> {
        val views = runBlocking { GlanceRemoteViews().compose(context, size) { content() }.remoteViews }
        fun walk(view: View): List<TextView> = when (view) {
            is TextClock -> emptyList()
            is TextView -> listOf(view)
            is ViewGroup -> (0 until view.childCount).flatMap { walk(view.getChildAt(it)) }
            else -> emptyList()
        }
        return walk(views.apply(context, FrameLayout(context))).map { it.text.toString().replace('\n', ' ') }
    }

    private fun live(look: WidgetLook = WidgetLook()) = WidgetSamples.model(look = look).copy(frozenClock = false)

    @Test
    fun `the weekday begins with a capital on both cards`() {
        assertThat(texts(Grants.FourByTwo) { AgendaWidgetContent(live()) }).contains("Mercoledì 7 ottobre")
        assertThat(texts(Grants.FourByTwo) { WordsWidgetContent(live()) }).contains("Mercoledì 7 ottobre")
        val short = live(WidgetLook(dateStyle = DateStyle.MEDIUM))
        assertThat(texts(Grants.FourByTwo) { AgendaWidgetContent(short) }).contains("Mer 7 ott")
        assertThat(texts(Grants.FourByOne) { WordsWidgetContent(short) }).contains("Mer 7 ott")
    }

    @Test
    fun `a card that cannot read the calendar has its date all the same`() {
        val model = live().copy(content = WidgetContent.NoPermission)
        assertThat(texts(Grants.FourByTwo) { AgendaWidgetContent(model) }).contains("Mercoledì 7 ottobre")
    }
}
