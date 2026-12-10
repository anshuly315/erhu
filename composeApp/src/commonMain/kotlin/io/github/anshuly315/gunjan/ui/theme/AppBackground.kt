package io.github.anshuly315.gunjan.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * What the main pages sit on, chosen in Settings → User interface → Background, separately from the
 * theme colour and the app look:
 * - [PLAIN]: the scheme's own page colour.
 * - [SONG_GRADIENT]: erhu's Gradient UI: a vertical gradient from the playing song's colour into the page colour.
 * - [ACCENT_GRADIENT]: the same gradient, from the theme's accent instead, so it stays put between songs.
 * - [AMOLED]: pure black pages, sheets, bars and tabs in the dark theme (the light theme is unchanged).
 *
 * Gradients are painted once behind the phone's navigation host (see App.kt); Desktop keeps its panels.
 * Stored as [key] under [STORE_KEY].
 */
enum class AppBackground(
    val key: String,
) {
    PLAIN("PLAIN"),
    SONG_GRADIENT("SONG_GRADIENT"),
    ACCENT_GRADIENT("ACCENT_GRADIENT"),
    AMOLED("AMOLED"),
    ;

    companion object {
        const val STORE_KEY = "app_background"

        fun fromKey(key: String?): AppBackground = entries.firstOrNull { it.key == key } ?: PLAIN
    }
}

/** A song-coloured page gradient: [tone] at the top fading into [page]. */
internal fun songPageGradient(
    page: Color,
    tone: Color,
): List<Color> =
    listOf(
        lerp(page, tone, 0.42f),
        lerp(page, tone, 0.18f),
        page,
    )

/**
 * Pure black for the dark theme: the page and every surface tier are pulled to black, keeping just
 * enough steps between the container tiers that cards, sheets and the tab bar still read as raised.
 */
internal fun ColorScheme.withAmoledSurfaces(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceBright = Color(0xFF1E1E1E),
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF070707),
        surfaceContainer = Color(0xFF0C0C0C),
        surfaceContainerHigh = Color(0xFF141414),
        surfaceContainerHighest = Color(0xFF1C1C1C),
        surfaceVariant = Color(0xFF1C1C1C),
        inverseOnSurface = Color.Black,
    )
