package com.callbackdev.tempo.shell

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.text.SpannableString
import android.text.style.StyleSpan
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.FromTextActivity
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** What each door hands over, and what is no door at all. */
@RunWith(AndroidJUnit4::class)
class DoorTest {
    private val message = "Dentist on Friday at 3pm"

    private fun selected(text: CharSequence?) =
        Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, text)

    private fun shared(text: CharSequence?, subject: String? = null) = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
        .putExtra(Intent.EXTRA_SUBJECT, subject)

    private fun handed(intent: Intent?) = Door.of(intent) as? Door.Handed

    @Test
    fun `Tempo's own action opens the field, with no day yet`() {
        val door = Door.of(Intent(Door.ACTION_WRITE_EVENT))
        assertThat(door).isEqualTo(Door.Written(day = null))
    }

    @Test
    fun `the field's action is no text handed over, whatever extra comes with it`() {
        val door = Door.of(Intent(Door.ACTION_WRITE_EVENT).putExtra(Intent.EXTRA_TEXT, message))
        assertThat(door).isInstanceOf(Door.Written::class.java)
    }

    @Test
    fun `from the month, the field opens with the month's day`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val intent = Door.writing(app, LocalDate.of(2026, 12, 18))
        assertThat(intent.component?.className).isEqualTo(FromTextActivity::class.java.name)
        assertThat(Door.of(intent)).isEqualTo(Door.Written(day = LocalDate.of(2026, 12, 18)))
        assertThat(Door.of(Door.writing(app))).isEqualTo(Door.Written(day = null))
    }

    @Test
    fun `a day that is no date, or of another kind, is no day`() {
        val written = Intent(Door.ACTION_WRITE_EVENT)
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "18/12/2026"))).isEqualTo(Door.Written(day = null))
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "2026-02-30"))).isEqualTo(Door.Written(day = null))
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, 20261218L))).isEqualTo(Door.Written(day = null))
        // Outside the month's pages: the last date there is has no day after it.
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "+999999999-12-31")))
            .isEqualTo(Door.Written(day = null))
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "3000-01-01"))).isEqualTo(Door.Written(day = null))
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "1899-12-31"))).isEqualTo(Door.Written(day = null))
        assertThat(Door.of(Intent(written).putExtra(Door.EXTRA_DAY, "2099-12-31")))
            .isEqualTo(Door.Written(day = LocalDate.of(2099, 12, 31)))
    }

    @Test
    fun `a selection is its text, with no subject`() {
        val handed = handed(selected(message).putExtra(Intent.EXTRA_SUBJECT, "Not an email"))
        assertThat(handed?.text).isEqualTo(message)
        assertThat(handed?.subject).isNull()
    }

    @Test
    fun `a share is its text, and the subject an email app adds`() {
        val handed = handed(shared(message, "Your appointment"))
        assertThat(handed?.text).isEqualTo(message)
        assertThat(handed?.subject).isEqualTo("Your appointment")
    }

    @Test
    fun `a share with no subject, or a blank one, has none`() {
        assertThat(handed(shared(message))?.subject).isNull()
        assertThat(handed(shared(message, "  "))?.subject).isNull()
    }

    @Test
    fun `the text is kept as received, its spaces too`() {
        // What the sheet underlines is underlined at the place it was read.
        assertThat(handed(selected("  $message\n"))?.text).isEqualTo("  $message\n")
    }

    @Test
    fun `a styled text is its words`() {
        val styled = SpannableString(message).apply { setSpan(StyleSpan(1), 0, 7, 0) }
        assertThat(handed(shared(styled))?.text).isEqualTo(message)
        assertThat(handed(selected(styled))?.text).isEqualTo(message)
    }

    @Test
    fun `no text, or a blank one, is no door`() {
        assertThat(Door.of(Intent(Intent.ACTION_SEND).setType("text/plain"))).isNull()
        assertThat(Door.of(selected("  "))).isNull()
        assertThat(handed(null)).isNull()
        assertThat(handed(selected(null))).isNull()
        assertThat(handed(selected(""))).isNull()
        assertThat(handed(shared(" \n "))).isNull()
        assertThat(handed(Intent(Intent.ACTION_SEND).setType("text/plain"))).isNull()
    }

    @Test
    fun `a file shared is no text`() {
        val file = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse("content://org.example/notes.txt"))
        assertThat(handed(file)).isNull()
    }

    @Test
    fun `an extra that is not text is no text, and no crash`() {
        assertThat(handed(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, 42))).isNull()
        assertThat(handed(Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, 4.2))).isNull()
    }

    @Test
    fun `each door reads its own extra, and no other action is a door`() {
        assertThat(handed(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_PROCESS_TEXT, message))).isNull()
        assertThat(handed(Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_TEXT, message))).isNull()
        assertThat(handed(Intent(Intent.ACTION_MAIN).putExtra(Intent.EXTRA_TEXT, message))).isNull()
    }

    @Test
    fun `nothing that names it says the reader's words`() {
        val handed = handed(shared(message, "Your appointment"))
        assertThat(handed.toString()).doesNotContain("Dentist")
        assertThat(handed.toString()).doesNotContain("appointment")
    }
}
