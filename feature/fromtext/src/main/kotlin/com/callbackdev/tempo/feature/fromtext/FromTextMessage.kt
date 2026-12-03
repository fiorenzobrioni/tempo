package com.callbackdev.tempo.feature.fromtext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import com.callbackdev.tempo.core.designsystem.components.DENSE_TARGETS_TAG
import com.callbackdev.tempo.core.domain.text.DraftMark
import com.callbackdev.tempo.core.domain.text.DraftPart
import com.callbackdev.tempo.core.domain.text.TextEvent
import com.callbackdev.tempo.core.model.TextSpan
import kotlin.math.roundToInt

/**
 * The text the reader handed over, with what was read in it underlined in the scheme's second
 * colour (PLANNING.md §11 step 11.4): the reader sees where each value of the proposal comes from,
 * and a touch on an underlined part opens a small menu, «Change» and «Not this».
 *
 * The parts are words of a text, as near one another as the text writes them: packed targets by
 * nature, each its own labelled node ("Date: 12/12/2026"), and each also a chip or a field above
 * with a finger's room, which is where a correction is first looked for.
 *
 * Only what was read is shown, [TextEvent.MAX_LENGTH] characters: the rest of a long text was not
 * looked at, and a note says so.
 */
@Composable
internal fun MessageText(
    text: String,
    marks: List<DraftMark>,
    words: FromTextWords,
    onChange: (DraftPart) -> Unit,
    onDrop: (DraftPart) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = remember(text) { text.readPart() }
    val within = remember(shown, marks) { marks.filter { it.span.end <= shown.length } }
    val ink = MaterialTheme.colorScheme.secondary
    val underlined = remember(shown, within, ink) {
        buildAnnotatedString {
            append(shown)
            val style =
                SpanStyle(color = ink, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)
            within.forEach { addStyle(style, it.span.start, it.span.end) }
        }
    }
    var layout by remember(shown) { mutableStateOf<TextLayoutResult?>(null) }
    var open by remember { mutableStateOf<DraftPart?>(null) }
    Box(modifier.testTag(DENSE_TARGETS_TAG)) {
        Text(
            text = underlined,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            onTextLayout = { layout = it },
            modifier = Modifier.testTag(FromTextTags.MESSAGE),
        )
        val measured = layout?.takeIf { it.layoutInput.text.length == shown.length } ?: return@Box
        within.forEach { mark ->
            key(mark.part) {
                val label = words.part(mark.part, mark.span.of(shown))
                measured.rects(mark.span).forEachIndexed { line, rect ->
                    // A part that runs over two lines is one thing to say, and to open, once.
                    val first = line == 0
                    PartTarget(
                        rect = rect,
                        label = label.takeIf { first },
                        onClick = { open = mark.part },
                        modifier = if (first) Modifier.testTag(FromTextTags.part(mark.part)) else Modifier,
                    ) {
                        if (first) {
                            DropdownMenu(expanded = open == mark.part, onDismissRequest = { open = null }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.from_text_change)) },
                                    onClick = {
                                        open = null
                                        onChange(mark.part)
                                    },
                                    modifier = Modifier.testTag(FromTextTags.CHANGE),
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.from_text_not_this)) },
                                    onClick = {
                                        open = null
                                        onDrop(mark.part)
                                    },
                                    modifier = Modifier.testTag(FromTextTags.NOT_THIS),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The touch target over one line of an underlined part, where the text's layout put it.
 *
 * @param label what the part is, for a screen reader; null for a line after the first, which is
 *   touched like the first and said with it.
 */
@Composable
private fun PartTarget(
    rect: Rect,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val said = if (label != null) {
        Modifier.semantics { contentDescription = label }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Box(
        modifier
            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
            .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
            .then(said)
            .clickable(role = Role.Button, onClick = onClick),
    ) { menu() }
}

/** Where [span] stands in the laid-out text: one box for each line it runs over. */
private fun TextLayoutResult.rects(span: TextSpan): List<Rect> {
    val length = layoutInput.text.length
    val start = span.start.coerceIn(0, length)
    val end = span.end.coerceIn(start, length)
    if (start == end) return emptyList()
    return (getLineForOffset(start)..getLineForOffset(end - 1)).mapNotNull { line ->
        val from = maxOf(start, getLineStart(line))
        val to = minOf(end, getLineEnd(line, visibleEnd = true))
        if (to <= from) return@mapNotNull null
        val first = getBoundingBox(from)
        val last = getBoundingBox(to - 1)
        Rect(minOf(first.left, last.left), getLineTop(line), maxOf(first.right, last.right), getLineBottom(line))
    }
}

/** What was read of this text: its start, never half of a character of two. */
private fun String.readPart(): String = when {
    length <= TextEvent.MAX_LENGTH -> this
    Character.isHighSurrogate(this[TextEvent.MAX_LENGTH - 1]) -> substring(0, TextEvent.MAX_LENGTH - 1)
    else -> substring(0, TextEvent.MAX_LENGTH)
}
