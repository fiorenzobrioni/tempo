package com.callbackdev.tempo.feature.fromtext

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import com.callbackdev.tempo.core.domain.text.DraftMark
import com.callbackdev.tempo.core.model.TextSpan

/**
 * The sheet's own field (PLANNING.md §11 step 12.2; ADR 0007): the reader writes the event in it,
 * and what was read is underlined in place, as in a message handed over.
 *
 * The field's text is the field's own ([field]): what the view model reads is never written back
 * into it, so the cursor and the keyboard's composition are never disturbed. Its changes reach the
 * view model through the sheet ([FromTextContent]).
 *
 * @param read the text the marks were read in: they are drawn only where the field still says it.
 * @param marks what the draft still says of that text.
 * @param focusAtOnce focused as it comes up, with the keyboard, where the field is empty: the
 *   reader opened the sheet to write.
 */
@Composable
internal fun EventField(
    field: TextFieldState,
    read: String,
    marks: List<DraftMark>,
    focusAtOnce: Boolean,
    modifier: Modifier = Modifier,
) {
    val ink = MaterialTheme.colorScheme.secondary
    val shown = rememberUpdatedState(ReadMarks(read, marks))
    // One transformation for the field's life: it reads the marks from state, so a reading that
    // changes them under a text that did not change draws them again (the pause ends after the
    // last keystroke). Pinned by `FromTextScreenTest`.
    val underlines = remember(field, ink) { FieldMarks(shown, { field.composition }, ink) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val requester = remember { FocusRequester() }
    val longest = remember { InputTransformation.maxLengthTrim(FIELD_LENGTH) }
    // Read as a yes or no, so a keystroke does not draw the field again.
    val empty by remember(field) { derivedStateOf { field.text.isEmpty() } }
    OutlinedTextField(
        state = field,
        label = { Text(stringResource(R.string.from_text_field)) },
        placeholder = { Text(stringResource(R.string.from_text_example)) },
        supportingText = if (empty) {
            { Text(stringResource(R.string.from_text_promise)) }
        } else {
            null
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        inputTransformation = longest,
        outputTransformation = underlines,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        // The keyboard's «Done» puts the keyboard away, so the proposal shows whole: it never hands
        // the event over, where a key pressed by mistake would open the calendar app.
        onKeyboardAction = KeyboardActionHandler { focus.clearFocus() },
        // A sentence takes one or two lines; the room under it is the proposal's.
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = FIELD_LINES, maxHeightInLines = FIELD_MOST_LINES),
        modifier = modifier.focusRequester(requester).testTag(FromTextTags.FIELD),
    )
    LaunchedEffect(requester) {
        if (focusAtOnce && empty) {
            requester.requestFocus()
            keyboard?.show()
        }
    }
}

/**
 * The longest text the field holds, and what the view model keeps in the saved state too. A change that
 * would make it longer (a keyboard's paste of a whole page) is cut to what fits, its beginning kept, as
 * «Paste» puts in the clip's beginning ([FromTextContent]): until 11 Dec 2026 the keyboard's was refused
 * whole, and nothing said so. Android carries the field's saved text with everything
 * else the sheet saves as it goes behind the calendar app, in a transaction of a bounded size.
 */
internal const val FIELD_LENGTH = 50_000

/**
 * The field's text and cursor, kept across a rotation and the process put away; not its history of
 * changes, which `rememberTextFieldState` keeps too, each paste a whole text again in the saved
 * state.
 */
internal val FieldSaver = listSaver<TextFieldState, Any>(
    save = { listOf(it.text.toString(), it.selection.start, it.selection.end) },
    restore = { (text, start, end) -> TextFieldState(text as String, TextRange(start as Int, end as Int)) },
)

/** What a reading underlined, and the text it was read in. */
internal data class ReadMarks(val text: String, val marks: List<DraftMark>)

/**
 * The underlines in the field: the scheme's second colour, as in a message handed over. Styles only,
 * never a character changed, so the field's text and what it shows are one.
 *
 * @param composing the word the keyboard is still composing, which it underlines itself.
 */
internal class FieldMarks(private val shown: State<ReadMarks>, private val composing: () -> TextRange?, ink: Color) :
    OutputTransformation {
    private val read = SpanStyle(color = ink, fontWeight = FontWeight.Medium)
    private val underlined = read.copy(textDecoration = TextDecoration.Underline)

    override fun TextFieldBuffer.transformOutput() {
        val marks = shown.value
        for (piece in pieces(asCharSequence(), marks.text, marks.marks, composing())) {
            addStyle(if (piece.underlined) underlined else read, piece.span.start, piece.span.end)
        }
    }

    /** A stretch of the field's text drawn as read, underlined or not. */
    data class Piece(val span: TextSpan, val underlined: Boolean)

    companion object {
        /**
         * Where [marks], read in [read], are drawn in the field's [text]: only where the text, up
         * to a mark's end, is still the text it was read in (typing at the end keeps the earlier
         * marks; an edit before one hides it until the next reading). Over the word the keyboard
         * is [composing] a mark keeps its colour and leaves the line to the keyboard: two lines on
         * one word read as a fault.
         */
        fun pieces(text: CharSequence, read: String, marks: List<DraftMark>, composing: TextRange?): List<Piece> {
            val word = composing?.takeUnless { it.collapsed }
            return marks
                .map { it.span }
                .filter { it.end <= text.length && it.end <= read.length && text.startsWith(read, it.end) }
                .flatMap { span -> split(span, word) }
        }

        private fun CharSequence.startsWith(read: String, length: Int): Boolean {
            for (i in 0 until length) if (this[i] != read[i]) return false
            return true
        }

        private fun split(span: TextSpan, word: TextRange?): List<Piece> {
            if (word == null || word.min >= span.end || word.max <= span.start) return listOf(Piece(span, true))
            val from = maxOf(span.start, word.min)
            val to = minOf(span.end, word.max)
            return listOfNotNull(
                Piece(TextSpan(span.start, from), true).takeIf { from > span.start },
                Piece(TextSpan(from, to), false),
                Piece(TextSpan(to, span.end), true).takeIf { span.end > to },
            )
        }
    }
}

/** The field's height: two lines to start, five at most, then it scrolls inside itself. */
private const val FIELD_LINES = 2
private const val FIELD_MOST_LINES = 5
