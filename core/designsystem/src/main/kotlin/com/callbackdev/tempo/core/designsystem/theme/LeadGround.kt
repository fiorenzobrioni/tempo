package com.callbackdev.tempo.core.designsystem.theme

import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/**
 * The ground of what a page opens with, over the day it lists: Today's clock (PLANNING.md §15, 26 Nov
 * 2026) and the month's grid (24 Dec 2026). A tone of the page, the one a top bar takes when a page
 * scrolls under it. Flat; and on a large screen the whole leading pane.
 */
val leadGround: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceContainer

/** That ground in a page's one column: square at the screen's top, round where the day begins. */
val leadGroundShape: Shape
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.shapes.extraLarge.copy(topStart = ZeroCornerSize, topEnd = ZeroCornerSize)
