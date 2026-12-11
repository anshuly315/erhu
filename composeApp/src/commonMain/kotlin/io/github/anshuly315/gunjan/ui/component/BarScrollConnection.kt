/*
 * Adapted from FloatingTabBarScrollConnection in FloatingTabBar v1.0.1 by Elyes Mansour
 * (https://github.com/elyesmansour/compose-floating-tab-bar, Apache License 2.0), as carried by
 * Zenith (github.com/rezapranata089-bit/Zenith, GPL-3.0). Changes: one connection for the whole
 * app, the bar opens when a page is pulled past its top, and it can be reset on navigation.
 */
package io.github.anshuly315.gunjan.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Watches every vertical scroll inside the pages, without consuming any of it, and decides whether
 * the phone bottom bar is open or folded into a circle with the mini player beside it.
 *
 * Scrolling down by [collapsePx] folds the bar; scrolling back up by [expandPx], or pulling a page
 * past its top, opens it again. Horizontal scrolls (shelves, chips) are ignored.
 */
class BarScrollConnection(
    private val collapsePx: Float,
    private val expandPx: Float,
) : NestedScrollConnection {
    var isFolded by mutableStateOf(false)
        private set

    private var accumulated = 0f

    fun expand() {
        isFolded = false
        accumulated = 0f
    }

    fun fold() {
        isFolded = true
        accumulated = 0f
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val dy = available.y
        if (dy == 0f) return Offset.Zero
        // A change of direction starts the count again.
        if ((accumulated > 0f && dy < 0f) || (accumulated < 0f && dy > 0f)) accumulated = 0f
        accumulated += dy
        if (!isFolded && accumulated <= -collapsePx) {
            fold()
        } else if (isFolded && accumulated >= expandPx) {
            expand()
        }
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        // Scrolling up with nothing left to scroll: the page is at its top, so the bar opens.
        if (isFolded && available.y > 0f && source == NestedScrollSource.UserInput) expand()
        return Offset.Zero
    }
}

/** Zenith's thresholds: fold after 50dp down, open after 250dp up (or at the top of the page). */
@Composable
fun rememberBarScrollConnection(
    collapse: Dp = 50.dp,
    expand: Dp = 250.dp,
): BarScrollConnection {
    val density = LocalDensity.current
    return remember(density, collapse, expand) {
        with(density) { BarScrollConnection(collapse.toPx(), expand.toPx()) }
    }
}
