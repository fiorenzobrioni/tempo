package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.domain.agenda.Rome
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate

/** The corpus, a test for each message: a failure names the message it is about. */
@RunWith(Parameterized::class)
class TextCorpusTest(private val case: TextCase) {
    @Test
    fun `the message reads as the corpus says`() {
        val text = case.text
        val draft = TextEvent.read(text, null, LocalDate.parse(case.today), Rome, case.order).drafts.single()

        assertWithMessage("date").that(draft.date?.said(text)).isEqualTo(case.date)
        assertWithMessage("start").that(draft.start?.said(text)).isEqualTo(case.start)
        assertWithMessage("end").that(draft.end?.said(text)).isEqualTo(case.end)
        assertWithMessage("length").that(draft.length?.said(text)).isEqualTo(case.length)
        assertWithMessage("alternatives").that(draft.dateAlternatives.map { it.value.toString() })
            .containsExactlyElementsIn(case.alternatives).inOrder()
        assertWithMessage("notes").that(draft.notes.map { it::class.simpleName }).containsExactlyElementsIn(case.notes)
        assertWithMessage("title").that(draft.title?.said(text)).isEqualTo(case.title)
        assertWithMessage("place").that(draft.place?.value).isEqualTo(case.place)
        assertWithMessage("place, where it was read").that(draft.place?.span?.of(text)).isEqualTo(case.place)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases(): List<TextCase> = TextCorpus

        init {
            assertThat(TextCorpus.map { it.name }).containsNoDuplicates()
        }
    }
}
