package com.callbackdev.tempo.core.domain.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** When a text written in the field is a message, which may go into the event's notes (PLANNING.md §11 step 12.1). */
class WrittenTextTest {
    @Test
    fun `a sentence typed is no message`() {
        assertThat(WrittenText.isMessage("cena con Marco venerdì alle 20", pasted = false)).isFalse()
        assertThat(WrittenText.isMessage("", pasted = false)).isFalse()
    }

    @Test
    fun `a text over a hundred characters is a message, one of a hundred is not`() {
        assertThat(WrittenText.isMessage("a".repeat(100), pasted = false)).isFalse()
        assertThat(WrittenText.isMessage("a".repeat(101), pasted = false)).isTrue()
    }

    @Test
    fun `a text on more than one line is a message`() {
        assertThat(WrittenText.isMessage("Cena venerdì\nalle 20", pasted = false)).isTrue()
        assertThat(WrittenText.isMessage("Cena venerdì\r\nalle 20", pasted = false)).isTrue()
    }

    @Test
    fun `a text that came by paste is a message, however short`() {
        assertThat(WrittenText.isMessage("cena alle 20", pasted = true)).isTrue()
    }
}
