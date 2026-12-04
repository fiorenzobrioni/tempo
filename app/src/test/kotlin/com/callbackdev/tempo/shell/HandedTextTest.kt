package com.callbackdev.tempo.shell

import android.content.Intent
import android.net.Uri
import android.text.SpannableString
import android.text.style.StyleSpan
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/** What each of the two doors hands over, and what is no text at all. */
@RunWith(AndroidJUnit4::class)
class HandedTextTest {
    private val message = "Dentist on Friday at 3pm"

    private fun selected(text: CharSequence?) =
        Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, text)

    private fun shared(text: CharSequence?, subject: String? = null) = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
        .putExtra(Intent.EXTRA_SUBJECT, subject)

    @Test
    fun `a selection is its text, with no subject`() {
        val handed = HandedText.of(selected(message).putExtra(Intent.EXTRA_SUBJECT, "Not an email"))
        assertThat(handed?.text).isEqualTo(message)
        assertThat(handed?.subject).isNull()
    }

    @Test
    fun `a share is its text, and the subject an email app adds`() {
        val handed = HandedText.of(shared(message, "Your appointment"))
        assertThat(handed?.text).isEqualTo(message)
        assertThat(handed?.subject).isEqualTo("Your appointment")
    }

    @Test
    fun `a share with no subject, or a blank one, has none`() {
        assertThat(HandedText.of(shared(message))?.subject).isNull()
        assertThat(HandedText.of(shared(message, "  "))?.subject).isNull()
    }

    @Test
    fun `the text is kept as received, its spaces too`() {
        // What the sheet underlines is underlined at the place it was read.
        assertThat(HandedText.of(selected("  $message\n"))?.text).isEqualTo("  $message\n")
    }

    @Test
    fun `a styled text is its words`() {
        val styled = SpannableString(message).apply { setSpan(StyleSpan(1), 0, 7, 0) }
        assertThat(HandedText.of(shared(styled))?.text).isEqualTo(message)
        assertThat(HandedText.of(selected(styled))?.text).isEqualTo(message)
    }

    @Test
    fun `no text, or a blank one, is nothing handed over`() {
        assertThat(HandedText.of(null)).isNull()
        assertThat(HandedText.of(selected(null))).isNull()
        assertThat(HandedText.of(selected(""))).isNull()
        assertThat(HandedText.of(shared(" \n "))).isNull()
        assertThat(HandedText.of(Intent(Intent.ACTION_SEND).setType("text/plain"))).isNull()
    }

    @Test
    fun `a file shared is no text`() {
        val file = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse("content://org.example/notes.txt"))
        assertThat(HandedText.of(file)).isNull()
    }

    @Test
    fun `an extra that is not text is no text, and no crash`() {
        assertThat(HandedText.of(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, 42))).isNull()
        assertThat(HandedText.of(Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, 4.2))).isNull()
    }

    @Test
    fun `each door reads its own extra, and no other action is a door`() {
        assertThat(HandedText.of(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_PROCESS_TEXT, message))).isNull()
        assertThat(HandedText.of(Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_TEXT, message))).isNull()
        assertThat(HandedText.of(Intent(Intent.ACTION_MAIN).putExtra(Intent.EXTRA_TEXT, message))).isNull()
    }

    @Test
    fun `nothing that names it says the reader's words`() {
        val handed = HandedText.of(shared(message, "Your appointment"))
        assertThat(handed.toString()).doesNotContain("Dentist")
        assertThat(handed.toString()).doesNotContain("appointment")
    }
}
