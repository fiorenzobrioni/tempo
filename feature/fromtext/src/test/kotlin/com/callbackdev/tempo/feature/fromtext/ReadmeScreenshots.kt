package com.callbackdev.tempo.feature.fromtext

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.designsystem.theme.TempoTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The README's picture of the sheet (docs/screenshots), drawn from [FromTextSample]. Run with
 * `./gradlew :feature:fromtext:testDebugUnitTest -PupdateScreenshots`; skipped otherwise.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w393dp-h852dp-xhdpi")
class ReadmeScreenshots {
    @get:Rule val compose = createComposeRule()

    private val output = System.getProperty("tempo.readmeScreenshots")

    @Before
    fun onlyOnRequest() = assumeTrue("Run with -PupdateScreenshots", output != null)

    /**
     * A clinic's reminder, and the sheet over it: the visit read in the message, on a Saturday
     * with a breakfast before it and a lunch after.
     */
    @Test
    fun fromText() {
        val sample = FromTextSample
        val state = sample.state(events = listOf(sample.breakfast, sample.lunch))
        compose.setContent {
            TempoTheme {
                Box(Modifier.fillMaxSize()) {
                    MessagePage(sender = "San Luca Medical Centre", text = sample.BOOKING)
                    // The sheet's scrim, as Material lays it over the page under a sheet.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM)))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) { FromTextContent(state, FromTextActions()) }
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(checkNotNull(output)).apply { mkdirs() }
        File(dir, "from-text.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val SCRIM = 0.32f
    }
}

/**
 * A stand-in for the app the text came from: who wrote, and their message in a bubble. No app's
 * own look: the picture is of the sheet, and of the fact that it stands over something.
 */
@Composable
private fun MessagePage(sender: String, text: String) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(scheme.surface).padding(horizontal = 16.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(scheme.surfaceContainerHighest, CircleShape))
            Text(sender, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .padding(top = 20.dp, end = 48.dp)
                .background(scheme.surfaceContainerHigh, RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}
