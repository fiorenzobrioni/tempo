package com.callbackdev.tempo.feature.fromtext

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons

/**
 * What the clipboard is asked, and when (PLANNING.md §11, Phase 12's rules; ADR 0007, decision 5):
 * whether it holds a text, from its description alone (its kinds, never its content, and no notice
 * of Android's); its content only when the reader touches «Paste», when Android says that Tempo
 * pasted, as it should.
 */
internal object Clips {
    /**
     * A text the reader may be offered to paste: words, plain or styled, and not marked sensitive
     * (a password a password manager copied is never offered). Not any kind of text: a file copied in
     * a file manager is described as `text/uri-list`, and what it holds is an address, or a whole
     * file to be read, not words written.
     */
    fun offers(description: ClipDescription?): Boolean {
        if (description == null || WORDS.none(description::hasMimeType)) return false
        return description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) != true
    }

    /**
     * The clip's text, read now: on the reader's touch, and at no other moment. Its words, or a
     * styled text's words without its styles; never what an address in it points to, which Android
     * would read on the main thread.
     */
    fun text(context: Context, clipboard: ClipboardManager): String? {
        if (!offers(clipboard.primaryClipDescription)) return null
        val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 } ?: return null
        val item = clip.getItemAt(0)
        val words = item.text ?: item.htmlText?.let { item.coerceToText(context) }
        return words?.toString()?.takeIf { it.isNotBlank() }
    }

    /** Words: plain, or styled. */
    private val WORDS = arrayOf(ClipDescription.MIMETYPE_TEXT_PLAIN, ClipDescription.MIMETYPE_TEXT_HTML)
}

/**
 * Whether «Paste» is drawn: while [watching] (the field is empty) and the sheet has the window's
 * focus, which is when Android lets an app ask the clipboard anything. Followed while the sheet is
 * in front: what the reader copies in another app on the way is offered when they come back.
 */
@Composable
internal fun rememberPasteOffered(watching: Boolean): Boolean {
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    val focused = LocalWindowInfo.current.isWindowFocused
    val asking = watching && focused && clipboard != null
    var offered by remember { mutableStateOf(false) }
    LifecycleResumeEffect(asking, clipboard) {
        val listener = clipboard?.takeIf { asking }?.let { board ->
            ClipboardManager.OnPrimaryClipChangedListener { offered = Clips.offers(board.primaryClipDescription) }
                .also(board::addPrimaryClipChangedListener)
        }
        offered = asking && Clips.offers(clipboard?.primaryClipDescription)
        onPauseOrDispose { listener?.let { clipboard?.removePrimaryClipChangedListener(it) } }
    }
    return asking && offered
}

/** «Paste»: the clip's text into the field, read on this touch alone. */
@Composable
internal fun PasteChip(onPaste: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AssistChip(
        onClick = {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.let { Clips.text(context, it) }?.let(onPaste)
        },
        label = { Text(stringResource(R.string.from_text_paste)) },
        leadingIcon = { Icon(TempoIcons.Paste, contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = modifier.testTag(FromTextTags.PASTE),
    )
}
