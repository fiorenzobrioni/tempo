package com.callbackdev.tempo.feature.fromtext

import androidx.compose.ui.text.TextRange
import com.callbackdev.tempo.core.domain.text.DraftMark
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.model.TextSpan
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Where the field draws what a reading underlined, as the reader goes on writing (PLANNING.md §11 step 12.2). */
class FieldMarksTest {
    private val read = "cena con Marco venerdì alle 20"
    private val title = DraftMark(DraftPart.TITLE, TextSpan(0, 14))
    private val date = DraftMark(DraftPart.DATE, TextSpan(15, 22))
    private val start = DraftMark(DraftPart.START, TextSpan(23, 30))
    private val marks = listOf(title, date, start)

    private fun underlined(text: String, composing: TextRange? = null) =
        FieldMarks.pieces(text, read, marks, composing).filter {
            it.underlined
        }.map { text.substring(it.span.start, it.span.end) }

    @Test
    fun `the text as read has every mark`() {
        assertThat(underlined(read)).containsExactly("cena con Marco", "venerdì", "alle 20").inOrder()
    }

    @Test
    fun `typing on at the end keeps them`() {
        assertThat(underlined("$read da Luca")).containsExactly("cena con Marco", "venerdì", "alle 20").inOrder()
    }

    @Test
    fun `a mark cut short by the text is not drawn`() {
        // "alle 20" become "alle 2" while the reader corrects it: the mark of 20 does not stand on 2.
        assertThat(underlined("cena con Marco venerdì alle 2")).containsExactly("cena con Marco", "venerdì").inOrder()
    }

    @Test
    fun `an edit before a mark hides it, and the marks before the edit stay`() {
        assertThat(underlined("cena con Marco sabato alle 20")).containsExactly("cena con Marco")
        assertThat(underlined("pranzo con Marco venerdì alle 20")).isEmpty()
    }

    @Test
    fun `the word being composed keeps its colour and leaves the line to the keyboard`() {
        // "20" is still being composed: only "alle " is underlined of the time.
        val pieces = FieldMarks.pieces(read, read, marks, TextRange(28, 30))
        assertThat(pieces.filter { it.underlined }.map { read.substring(it.span.start, it.span.end) })
            .containsExactly("cena con Marco", "venerdì", "alle ").inOrder()
        assertThat(pieces.filterNot { it.underlined }.map { read.substring(it.span.start, it.span.end) })
            .containsExactly("20")
    }

    @Test
    fun `a composition in the middle of a mark splits it in three`() {
        val pieces = FieldMarks.pieces(read, read, listOf(title), TextRange(5, 8))
        assertThat(pieces.map { read.substring(it.span.start, it.span.end) to it.underlined })
            .containsExactly("cena " to true, "con" to false, " Marco" to true).inOrder()
    }

    @Test
    fun `a cursor with nothing composed changes nothing`() {
        assertThat(underlined(read, TextRange(30))).containsExactly("cena con Marco", "venerdì", "alle 20").inOrder()
    }

    @Test
    fun `nothing read, nothing drawn`() {
        assertThat(FieldMarks.pieces(read, "", emptyList(), null)).isEmpty()
    }
}
