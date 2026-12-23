package com.callbackdev.tempo.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.widget.agenda.AgendaWidgetContent
import com.callbackdev.tempo.widget.words.WordsWidgetContent
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The one-cell cards of a dense grid or a large display size, down to the 40 dp the providers
 * allow (`minResizeWidth`), narrower than every reference grant: each is composed, inflated and
 * drawn, whatever the reader shows on it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xhdpi")
class WidgetNarrowTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val sizes = listOf(40, 57, 71).flatMap { width ->
        listOf(40, 85, 189, 293).map { height -> DpSize(width.dp, height.dp) }
    }

    @Test
    fun `every card is drawn at every width a launcher may grant`() {
        val models = listOf(
            WidgetSamples.model(),
            WidgetSamples.model(look = WidgetLook(showClock = false)),
            WidgetSamples.model(look = WidgetLook(showClock = false, showDate = false)),
            WidgetSamples.model(content = WidgetContent.NoPermission),
            WidgetSamples.model(look = WidgetLook(showClock = false), content = WidgetContent.NoPermission),
        )
        for (model in models) {
            for (size in sizes) {
                renderCard(context, size) { AgendaWidgetContent(model) }
                renderCard(context, size) { WordsWidgetContent(model) }
            }
        }
    }

    @Test
    fun `the narrowest card keeps its clock`() {
        val narrowest = DpSize(40.dp, 40.dp)
        val model = WidgetSamples.model()
        assertThat(shownTexts(context, narrowest) { AgendaWidgetContent(model) }).isNotEmpty()
        assertThat(describedViews(context, narrowest) { WordsWidgetContent(model) }).isNotEmpty()
    }
}
