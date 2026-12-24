package com.callbackdev.tempo.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.callbackdev.tempo.core.designsystem.R
import com.callbackdev.tempo.core.designsystem.icons.TempoIcons

/**
 * The new-event button, at the bottom corner of Today and of the month: a touch is Tempo's own
 * field, where the event is written in words, a long touch ([onLongClick]) the calendar app's new
 * event at once, which the field's sheet offers too (PLANNING.md §15, 24 Dec 2026: the other way
 * round, the field was a gesture nobody would find). In the scheme's second colour.
 *
 * Material's `FloatingActionButton` takes a touch and nothing else, so this is that button drawn
 * again, part for part as Material 3 1.4 draws it (its shape, its 56 dp, its elevation's 6 dp
 * shadow and 8 dp under a pointer's hover, its ripple clipped to the shape, its minimum touch
 * size), with `combinedClickable` where it has `clickable`: the phone's haptic answers the long
 * press, and a screen reader offers it by [R.string.agenda_blank_event]. The pages' screenshots
 * were compared with the Material button's, pixel for pixel, when it came (§15, «Step 12.3 built»).
 * The surface's tonal elevation is left out: it tints only a ground of the scheme's `surface`.
 */
@Composable
fun NewEventFab(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val shadow by animateDpAsState(if (hovered) HOVERED_ELEVATION else RESTING_ELEVATION, label = "shadow")
    val shape = FloatingActionButtonDefaults.shape
    val shadowPx = with(LocalDensity.current) { shadow.toPx() }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .graphicsLayer(shadowElevation = shadowPx, shape = shape, clip = false)
                .background(MaterialTheme.colorScheme.secondaryContainer, shape)
                .clip(shape)
                .combinedClickable(
                    interactionSource = interactions,
                    indication = ripple(),
                    role = Role.Button,
                    onLongClickLabel = stringResource(R.string.agenda_blank_event),
                    onLongClick = onLongClick,
                    onClick = onClick,
                ),
            propagateMinConstraints = true,
        ) {
            Box(Modifier.defaultMinSize(minWidth = SIZE, minHeight = SIZE), contentAlignment = Alignment.Center) {
                Icon(TempoIcons.Plus, contentDescription = contentDescription)
            }
        }
    }
}

/** Material's for this button: its container, and its elevation at rest and under a pointer. */
private val SIZE = 56.dp
private val RESTING_ELEVATION = 6.dp
private val HOVERED_ELEVATION = 8.dp
