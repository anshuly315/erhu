@file:Suppress("MagicNumber")

package com.maxrave.simpmusic.ui.screen.player.content.zenith

// Ported from Zenith's MeshGradient.kt (https://github.com/rezapranata089-bit/Zenith, a fork of
// BitChord), GPL-3.0, like this app. Changes: the swatches come from a small quantiser in common
// code instead of androidx Palette, the artwork arrives as the shell's bitmap instead of being
// loaded again through Coil, and the "reduce animation" setting is a parameter.

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val FallbackColors =
    listOf(
        Color(0xFF3A1C71),
        Color(0xFFD76D77),
        Color(0xFF2B5876),
        Color(0xFFFFAF7B),
    )

/** The four mesh colours, wrapped so the backdrop can skip recomposition. */
@Immutable
internal data class ZenithMeshPalette(
    val colors: List<Color>,
    val light: Boolean = false,
)

/**
 * Zenith's Now Playing backdrop: four luminous colour blobs sampled from the album art, drawn as
 * soft radial gradients and blurred into a mesh. Colours crossfade over ~1.4 s on a skip.
 *
 * The blobs drift when there is a reason to (the player opening, or [trackKey] changing) and then
 * come to rest, instead of orbiting forever: a full-screen blur redrawn at refresh rate is the
 * most expensive thing a player can do, for motion nobody is watching.
 */
@Composable
internal fun ZenithMeshBackground(
    palette: ZenithMeshPalette,
    modifier: Modifier = Modifier,
    trackKey: Any? = null,
    reduceAnimation: Boolean = false,
    driftMillis: Int = 8_000,
    blurRadius: Dp = 64.dp,
    colorFadeMillis: Int = 1400,
) {
    val light = palette.light
    val tuned =
        (palette.colors.ifEmpty { FallbackColors } + FallbackColors)
            .take(4)
            .map { if (light) it.tunedLight() else it.tuned() }

    // The first real palette snaps in; later ones (a skip) crossfade.
    val isFallback = palette.colors.isEmpty() || palette.colors == FallbackColors
    var hasRealPalette by remember { mutableStateOf(!isFallback) }
    LaunchedEffect(isFallback) { if (!isFallback) hasRealPalette = true }
    val colorSpec: AnimationSpec<Color> =
        if (reduceAnimation || !hasRealPalette) snap() else tween(colorFadeMillis)
    val animatedColors =
        tuned.mapIndexed { index, color ->
            animateColorAsState(color, colorSpec, label = "zenithMesh$index").value
        }
    val baseColor by animateColorAsState(
        if (light) tuned.first().dimmedLight() else tuned.first().dimmed(),
        colorSpec,
        label = "zenithMeshBase",
    )

    // Read in the draw lambda: an Animatable read during draw invalidates only the drawing.
    val phase = remember { Animatable(0f) }
    LaunchedEffect(trackKey, reduceAnimation) {
        if (reduceAnimation) {
            phase.snapTo(0f)
        } else {
            phase.animateTo(
                targetValue = phase.value + DRIFT_RADIANS,
                animationSpec = tween(driftMillis, easing = FastOutSlowInEasing),
            )
        }
    }

    // Scaled up so the blur's clamped edges never show, clipped from a layer of its own so the
    // overhang cannot spill over whatever sits beside it, and drawn at a quarter size: the blur
    // destroys the detail anyway, and it touches a sixteenth of the pixels.
    Canvas(
        modifier =
            modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer {
                    scaleX = 1.3f
                    scaleY = 1.3f
                }.background(baseColor)
                .renderedAtLowRes()
                .blur(blurRadius / RENDER_DIVISOR),
    ) {
        // Most populous colours first, so they sit low where the cover meets the backdrop.
        val anchors =
            listOf(
                Offset(0.25f, 0.80f),
                Offset(0.75f, 0.75f),
                Offset(0.80f, 0.20f),
                Offset(0.20f, 0.25f),
            )
        val speeds = listOf(1f, -0.7f, 0.85f, -1.15f)
        val blobRadius = listOf(0.74f, 0.62f, 0.52f, 0.48f)
        val blobAlpha = listOf(1.1f, 0.96f, 0.72f, 0.58f)
        val drift = phase.value

        animatedColors.forEachIndexed { index, color ->
            val anchor = anchors[index]
            val center =
                Offset(
                    x = (anchor.x + 0.12f * cos(drift * speeds[index] + index * 1.7f)) * size.width,
                    y = (anchor.y + 0.12f * sin(drift * speeds[index] * 0.9f + index * 2.3f)) * size.height,
                )
            val radius = size.maxDimension * blobRadius[index]
            drawCircle(
                // Along smootherstep: a straight falloff stops dead at the rim, and that corner
                // shows as a ring where each blob ends, even through the blur.
                brush =
                    Brush.radialGradient(
                        colorStops =
                            Array(FADE_STOPS + 1) { i ->
                                val t = i / FADE_STOPS.toFloat()
                                t to color.copy(alpha = (BLOB_ALPHA * blobAlpha[index]).coerceAtMost(1f) * (1f - smootherStep(t)))
                            },
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
        }

        // A light scrim only: the colours are already deep.
        drawRect(
            brush =
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color.Black.copy(alpha = if (light) 0f else 0.02f),
                            Color.Black.copy(alpha = if (light) 0.06f else 0.14f),
                        ),
                ),
        )
    }
}

/**
 * The mesh colours for [artwork], worked out off the main thread. Held across a skip, so the mesh
 * fades from one real palette to the next instead of flashing the fallback colours in between.
 */
@Composable
internal fun rememberZenithMeshPalette(artwork: ImageBitmap?): ZenithMeshPalette {
    var palette by remember { mutableStateOf(ZenithMeshPalette(FallbackColors)) }
    LaunchedEffect(artwork) {
        val source = artwork ?: return@LaunchedEffect
        val computed =
            withContext(Dispatchers.Default) {
                runCatching { paletteOf(source) }.getOrNull()
            } ?: return@LaunchedEffect
        palette = computed
    }
    return palette
}

/** How far the blobs travel in one settle: a shade under half a turn. */
private const val DRIFT_RADIANS = (PI * 0.45f).toFloat()

/** A blob's opacity at its centre. */
private const val BLOB_ALPHA = 0.85f

private const val RENDER_DIVISOR = 4

private const val FADE_STOPS = 16

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

/** Measures the child at 1/[RENDER_DIVISOR] size, then scales it back to full size. */
private fun Modifier.renderedAtLowRes(): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val smallWidth = (width / RENDER_DIVISOR).coerceAtLeast(1)
        val smallHeight = (height / RENDER_DIVISOR).coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(smallWidth, smallHeight))
        val sx = width.toFloat() / smallWidth
        val sy = height.toFloat() / smallHeight
        layout(width, height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = sx
                scaleY = sy
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }

// ---- Palette ------------------------------------------------------------------------------

private const val SAMPLE_PX = 64

/** Share of near-white pixels from which a cover counts as a light one. */
private const val LIGHT_COVER_SHARE = 0.55f

/** A swatch below this share of the sleeve is treated as noise. */
private const val MIN_SWATCH_SHARE = 0.03f

/** The share of the sleeve, from its foot, that is counted twice. */
private const val BOTTOM_PALETTE_SHARE = 0.4f

private const val LETTERBOX_MAX_CHANNEL = 14

private fun paletteOf(artwork: ImageBitmap): ZenithMeshPalette? {
    if (artwork.width < 1 || artwork.height < 1) return null
    val w = SAMPLE_PX
    val h = (SAMPLE_PX.toLong() * artwork.height / artwork.width).toInt().coerceIn(8, SAMPLE_PX * 2)
    val raw = IntArray(w * h)
    artwork.toReadableBitmap(w, h).readPixels(raw)
    val light = isLightCover(raw)
    val (pixels, rows) = withoutLetterbox(raw, w, h)
    val weighted = bottomWeighted(pixels, w, rows)

    fun swatchesOf(clearFilters: Boolean): List<Color> {
        val all = swatches(weighted, clearFilters)
        val total = all.sumOf { it.second }.coerceAtLeast(1)
        // Only specks are dropped; ranking is by share weighted by vividness, so a dominant black
        // sleeve does not push the coloured notes out.
        val major = all.filter { it.second >= total * MIN_SWATCH_SHARE }
        return major
            .ifEmpty { all }
            .sortedByDescending { swatchScore(it.first, it.second.toFloat() / total) }
            .map { Color(it.first) }
    }

    val found = swatchesOf(clearFilters = false).ifEmpty { swatchesOf(clearFilters = true) }
    val distinct = found.distinctEnough()
    val colors =
        when {
            distinct.isEmpty() -> FallbackColors
            distinct.size >= 4 -> distinct.take(4)
            else -> distinct.expandedToFour()
        }
    return ZenithMeshPalette(colors, light)
}

/**
 * A small stand-in for androidx Palette's quantiser, in common code: pixels vote into a 4-bit-per-
 * channel grid, and each occupied cell reports the mean of its pixels and how many there were.
 * Near-black and near-white are left out unless [clearFilters], as Palette's default filter does.
 */
private fun swatches(
    pixels: IntArray,
    clearFilters: Boolean,
): List<Pair<Int, Int>> {
    val bins = 4096
    val r = LongArray(bins)
    val g = LongArray(bins)
    val b = LongArray(bins)
    val n = IntArray(bins)
    for (p in pixels) {
        if ((p ushr 24) < 128) continue
        val pr = (p shr 16) and 0xFF
        val pg = (p shr 8) and 0xFF
        val pb = p and 0xFF
        if (!clearFilters) {
            val hi = max(pr, max(pg, pb))
            val lo = min(pr, min(pg, pb))
            if (hi < 13) continue
            if (lo > 242) continue
        }
        val bin = ((pr shr 4) shl 8) or ((pg shr 4) shl 4) or (pb shr 4)
        r[bin] += pr.toLong()
        g[bin] += pg.toLong()
        b[bin] += pb.toLong()
        n[bin]++
    }
    return (0 until bins)
        .filter { n[it] > 0 }
        .map { bin ->
            val c = n[bin]
            argb((r[bin] / c).toInt(), (g[bin] / c).toInt(), (b[bin] / c).toInt()) to c
        }.sortedByDescending { it.second }
        .take(24)
}

private fun swatchScore(
    rgb: Int,
    share: Float,
): Float {
    val hsl = colorToHsl(rgb)
    val vividness = hsl[1] * (1f - abs(2f * hsl[2] - 1f))
    return share.pow(0.6f) * (0.3f + vividness)
}

private fun isLightCover(pixels: IntArray): Boolean {
    if (pixels.isEmpty()) return false
    var pale = 0
    for (p in pixels) {
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val hi = max(r, max(g, b))
        val lo = min(r, min(g, b))
        if (lo >= 205 && hi - lo <= 40) pale++
    }
    return pale >= pixels.size * LIGHT_COVER_SHARE
}

/**
 * YouTube's 4:3 thumbnails carry black bars above and below the real 16:9 picture. Colours must
 * come from what is shown, so the bars are trimmed when there is one on both sides.
 */
private fun withoutLetterbox(
    pixels: IntArray,
    w: Int,
    h: Int,
): Pair<IntArray, Int> {
    fun rowIsBar(y: Int): Boolean {
        var dark = 0
        val base = y * w
        for (x in 0 until w) {
            val p = pixels[base + x]
            if (max((p shr 16) and 0xFF, max((p shr 8) and 0xFF, p and 0xFF)) <= LETTERBOX_MAX_CHANNEL) dark++
        }
        return dark >= w * 98 / 100
    }
    var top = 0
    while (top < h / 3 && rowIsBar(top)) top++
    var bottom = 0
    while (bottom < h / 3 && rowIsBar(h - 1 - bottom)) bottom++
    val minBar = (h * 4 / 100).coerceAtLeast(2)
    if (top < minBar || bottom < minBar) return pixels to h
    val from = top + 1
    val until = h - bottom - 1
    if (until - from < 8) return pixels to h
    return pixels.copyOfRange(from * w, until * w) to (until - from)
}

/** The picture with its bottom rows counted twice: the backdrop meets the cover at its foot. */
private fun bottomWeighted(
    pixels: IntArray,
    w: Int,
    h: Int,
): IntArray {
    if (h < 8) return pixels
    val rows = (h * BOTTOM_PALETTE_SHARE).toInt().coerceIn(1, h)
    return pixels + pixels.copyOfRange((h - rows) * w, pixels.size)
}

/** Drop near-duplicates, so the four blobs don't collapse into one wash. */
private fun List<Color>.distinctEnough(): List<Color> {
    val kept = mutableListOf<Color>()
    forEach { color -> if (kept.none { it.isCloseTo(color) }) kept += color }
    return kept
}

private fun Color.isCloseTo(other: Color): Boolean {
    val a = hsl()
    val b = other.hsl()
    val hueGap = abs(a[0] - b[0]).let { min(it, 360f - it) }
    return hueGap < 15f && abs(a[2] - b[2]) < 0.12f
}

/** Fill the empty slots off the art itself, fanning hue and lightness out. */
private fun List<Color>.expandedToFour(): List<Color> {
    val out = toMutableList()
    var step = 1
    while (out.size < 4) {
        out += this[(out.size - size) % size].shifted(12f * step, 0.08f * step)
        step++
    }
    return out
}

private fun Color.shifted(
    hue: Float,
    lightness: Float,
): Color {
    val hsl = hsl()
    hsl[0] = (hsl[0] + hue) % 360f
    hsl[2] = (hsl[2] + lightness).coerceIn(0.2f, 0.7f)
    return Color(hslToColor(hsl))
}

/**
 * The cover's own hues, taken down to a deep, moderately saturated band. Lightness keeps the
 * source's ordering inside 0.16..0.32, and neutral swatches stay neutral.
 */
private fun Color.tuned(): Color {
    val hsl = hsl()
    hsl[1] = if (hsl[1] < 0.12f) hsl[1] else (hsl[1] * 1.15f).coerceIn(0.48f, 0.80f)
    val source = hsl[2].coerceIn(0f, 1f)
    hsl[2] =
        if (hsl[1] < 0.12f && source < 0.15f) {
            0.04f + 0.184f * (source / 0.15f)
        } else {
            0.20f + 0.16f * source
        }
    return Color(hslToColor(hsl))
}

private fun Color.dimmed(): Color {
    val hsl = hsl()
    hsl[2] = if (hsl[1] < 0.12f && hsl[2] < 0.12f) 0.05f else 0.14f
    return Color(hslToColor(hsl))
}

/** Muted, mid-light version of a swatch for a pale cover: keeps the hue, drops most saturation. */
private fun Color.tunedLight(): Color {
    val hsl = hsl()
    hsl[1] = (hsl[1] * 0.45f).coerceIn(0.08f, 0.26f)
    hsl[2] = 0.44f + 0.12f * hsl[2].coerceIn(0f, 1f)
    return Color(hslToColor(hsl))
}

private fun Color.dimmedLight(): Color {
    val hsl = hsl()
    hsl[2] = 0.38f
    return Color(hslToColor(hsl))
}

private fun Color.hsl(): FloatArray = colorToHsl(toArgb())

private fun argb(
    red: Int,
    green: Int,
    blue: Int,
): Int = (0xFF shl 24) or (red.coerceIn(0, 255) shl 16) or (green.coerceIn(0, 255) shl 8) or blue.coerceIn(0, 255)

/** The same conversion as androidx ColorUtils.colorToHSL: hue 0..360, saturation and lightness 0..1. */
private fun colorToHsl(color: Int): FloatArray {
    val rf = ((color shr 16) and 0xFF) / 255f
    val gf = ((color shr 8) and 0xFF) / 255f
    val bf = (color and 0xFF) / 255f
    val maxC = max(rf, max(gf, bf))
    val minC = min(rf, min(gf, bf))
    val deltaMaxMin = maxC - minC
    var h: Float
    val s: Float
    val l = (maxC + minC) / 2f
    if (maxC == minC) {
        h = 0f
        s = 0f
    } else {
        h =
            when (maxC) {
                rf -> ((gf - bf) / deltaMaxMin) % 6f
                gf -> ((bf - rf) / deltaMaxMin) + 2f
                else -> ((rf - gf) / deltaMaxMin) + 4f
            }
        s = deltaMaxMin / (1f - abs(2f * l - 1f))
    }
    h = (h * 60f) % 360f
    if (h < 0) h += 360f
    return floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

/** The same conversion as androidx ColorUtils.HSLToColor. */
private fun hslToColor(hsl: FloatArray): Int {
    val h = hsl[0]
    val s = hsl[1]
    val l = hsl[2]
    val c = (1f - abs(2 * l - 1f)) * s
    val m = l - 0.5f * c
    val x = c * (1f - abs((h / 60f % 2f) - 1f))
    val hueSegment = h.toInt() / 60
    var r = 0
    var g = 0
    var b = 0
    when (hueSegment) {
        0 -> {
            r = (255 * (c + m)).roundToInt()
            g = (255 * (x + m)).roundToInt()
            b = (255 * m).roundToInt()
        }
        1 -> {
            r = (255 * (x + m)).roundToInt()
            g = (255 * (c + m)).roundToInt()
            b = (255 * m).roundToInt()
        }
        2 -> {
            r = (255 * m).roundToInt()
            g = (255 * (c + m)).roundToInt()
            b = (255 * (x + m)).roundToInt()
        }
        3 -> {
            r = (255 * m).roundToInt()
            g = (255 * (x + m)).roundToInt()
            b = (255 * (c + m)).roundToInt()
        }
        4 -> {
            r = (255 * (x + m)).roundToInt()
            g = (255 * m).roundToInt()
            b = (255 * (c + m)).roundToInt()
        }
        else -> {
            r = (255 * (c + m)).roundToInt()
            g = (255 * m).roundToInt()
            b = (255 * (x + m)).roundToInt()
        }
    }
    return argb(r, g, b)
}
