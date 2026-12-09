@file:Suppress("MagicNumber")

package com.maxrave.simpmusic.ui.screen.player.content.zenith

// The controls of Zenith's player (https://github.com/rezapranata089-bit/Zenith, a fork of
// BitChord), GPL-3.0, like this app: ThinSlider.kt, DoubleTapLike.kt and the transport, volume and
// action rows of PlayerControls.kt. Changes: Automix's beat pulse, the version-switch sheen and the
// transition window are left out (this player has no such states), glyphs are SimpIcons, and the
// like is the app's heart rather than Zenith's star.

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.VolumeDown
import com.maxrave.simpmusic.ui.icon.VolumeUp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Zenith's scrubber: a hairline capsule with no thumb knob, which thickens under the finger and
 * settles back when it lets go. Material's Slider always draws a thumb and a tall track, so this
 * is drawn directly. One gesture loop handles taps and drags alike.
 */
@Composable
internal fun ZenithThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    idleHeight: Dp = 7.dp,
    activeHeight: Dp = 12.dp,
    activeColor: Color = Color.White.copy(alpha = 0.92f),
    inactiveColor: Color = Color.White.copy(alpha = 0.26f),
    enabled: Boolean = true,
) {
    var dragging by remember { mutableStateOf(false) }
    val height by animateDpAsState(
        targetValue = if (dragging) activeHeight else idleHeight,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "zenithSliderHeight",
    )
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                // A generous invisible touch target: the visible bar is only ~7dp.
                .height(activeHeight + 22.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        change((down.position.x / size.width).coerceIn(0f, 1f))
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            if (pointer.positionChanged()) {
                                change((pointer.position.x / size.width).coerceIn(0f, 1f))
                                pointer.consume()
                            }
                        }
                        dragging = false
                        finished?.invoke()
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(color = inactiveColor, cornerRadius = radius)
            val filled = size.width * value.coerceIn(0f, 1f)
            if (filled > 0f) {
                drawRoundRect(
                    color = activeColor,
                    size = Size(filled.coerceAtLeast(size.height).coerceAtMost(size.width), size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

/** The volume bar between its two speaker glyphs. */
@Composable
internal fun ZenithVolumeRow(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    tint: Color,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(SimpIcons.VolumeDown, contentDescription = null, tint = tint.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        ZenithThinSlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            idleHeight = 3.dp,
            activeHeight = 6.dp,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Icon(SimpIcons.VolumeUp, contentDescription = null, tint = tint.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
}

/**
 * A transport button: the glyph shrinks under the finger and springs back with an overshoot, a
 * soft disc sits under it while held, a skip glyph is kicked the way it points on tap, and play
 * and pause morph into each other instead of swapping in one frame.
 */
@Composable
internal fun ZenithTransportGlyph(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit,
    touchSize: Dp = size,
    enabled: Boolean = true,
    /** Vertical squash of the glyph alone; its width and touch box are untouched. */
    heightScale: Float = 1f,
    /** -1 kicks the glyph left, 1 kicks it right on tap; 0 means no kick. */
    direction: Int = 0,
    tint: Color = Color.White,
) {
    val haptics = LocalHapticFeedback.current
    val alpha by animateFloatAsState(if (enabled) 1f else 0.3f, label = "zenithTransportAlpha")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale =
        animateFloatAsState(
            targetValue = if (pressed && enabled) 0.72f else 1f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            label = "zenithTransportPress",
        )
    val pressDisc by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.18f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 70 else 260),
        label = "zenithTransportDisc",
    )
    val scope = rememberCoroutineScope()
    val kick = remember { Animatable(0f) }
    Box(
        modifier =
            Modifier
                .size(touchSize)
                .drawBehind {
                    if (pressDisc > 0f) drawCircle(color = tint.copy(alpha = pressDisc), radius = this.size.minDimension / 2f)
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (direction != 0) {
                        scope.launch {
                            kick.snapTo(0f)
                            kick.animateTo(direction.toFloat(), tween(durationMillis = 80, easing = FastOutSlowInEasing))
                            kick.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
                        }
                    }
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (
                    fadeIn(tween(110)) +
                        scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
                ) togetherWith (fadeOut(tween(70)) + scaleOut(targetScale = 0.6f, animationSpec = tween(90)))
            },
            contentAlignment = Alignment.Center,
            label = "zenithTransportGlyph",
        ) { glyph ->
            Icon(
                imageVector = glyph,
                contentDescription = contentDescription,
                tint = tint.copy(alpha = alpha),
                modifier =
                    Modifier
                        .size(size)
                        .graphicsLayer {
                            val k = kick.value
                            translationX = k * 12.dp.toPx()
                            scaleX = pressScale.value * (1f + abs(k) * 0.15f)
                            scaleY = pressScale.value * (1f - abs(k) * 0.06f) * heightScale
                        },
            )
        }
    }
}

/**
 * Play/pause that answers the tap itself rather than waiting for the player's report: the real
 * state takes over as soon as it changes, or after [PLAY_PAUSE_TAP_HOLD_MS] if the tap changed
 * nothing.
 */
@Composable
internal fun rememberShownPlaying(isPlaying: Boolean): Pair<Boolean, (Boolean) -> Unit> {
    var tapped by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isPlaying) { tapped = null }
    LaunchedEffect(tapped) {
        if (tapped != null) {
            delay(PLAY_PAUSE_TAP_HOLD_MS)
            tapped = null
        }
    }
    return (tapped ?: isPlaying) to { value: Boolean -> tapped = value }
}

private const val PLAY_PAUSE_TAP_HOLD_MS = 600L

/**
 * A plain glyph button with no disc. With [popOnActive] it pops and tilts when [active] turns on,
 * with a ring of sparks, the way Zenith's like button does; the first composition only shows the
 * state, without the animation.
 */
@Composable
internal fun ZenithCircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = Color.White,
    size: Dp = 34.dp,
    popOnActive: Boolean = false,
    background: Color = Color.Transparent,
) {
    val haptics = LocalHapticFeedback.current
    val pop = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var armed by remember { mutableStateOf(false) }
    if (popOnActive) {
        LaunchedEffect(active) {
            if (!armed) {
                armed = true
                return@LaunchedEffect
            }
            if (active) {
                coroutineScope {
                    launch {
                        pop.snapTo(0.6f)
                        pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
                    }
                    launch {
                        burst.snapTo(0f)
                        burst.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    }
                }
            } else {
                pop.snapTo(0.85f)
                pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            }
        }
    }
    Box(
        modifier =
            modifier
                .size(size + 10.dp)
                .clip(CircleShape)
                .background(background)
                .drawBehind {
                    val b = burst.value
                    if (b < 1f) {
                        val c = center
                        val r = this.size.minDimension / 2f
                        for (i in 0 until 6) {
                            val angle = (i * (2.0 * PI / 6) - PI / 2).toFloat()
                            val dist = r * (0.45f + 0.55f * b)
                            drawCircle(
                                color = tint.copy(alpha = (1f - b) * 0.9f),
                                radius = 2.5.dp.toPx() * (1f - 0.5f * b),
                                center = Offset(c.x + cos(angle) * dist, c.y + sin(angle) * dist),
                            )
                        }
                    }
                }.clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier =
                Modifier
                    .size(size * 0.7f)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        rotationZ = if (popOnActive) -12f * (1f - pop.value) else 0f
                    },
        )
    }
}

/** Where and when the last double-tap landed; [burst] counts them so each one replays the effect. */
@Stable
internal class ZenithDoubleTapLikeState {
    var burst by mutableIntStateOf(0)
        private set
    var origin by mutableStateOf(Offset.Unspecified)
        private set

    fun play(at: Offset) {
        origin = at
        burst++
    }
}

@Composable
internal fun rememberZenithDoubleTapLikeState(): ZenithDoubleTapLikeState = remember { ZenithDoubleTapLikeState() }

/** Double-tap on the artwork. Single taps and drags are left to everything else (the pager). */
@Composable
internal fun Modifier.zenithDoubleTapToLike(
    state: ZenithDoubleTapLikeState,
    enabled: Boolean,
    onDoubleTap: () -> Unit,
): Modifier {
    val current by rememberUpdatedState(onDoubleTap)
    return pointerInput(state, enabled) {
        if (!enabled) return@pointerInput
        detectTapGestures(
            onDoubleTap = { position ->
                state.play(position)
                current()
            },
        )
    }
}

/**
 * A heart that grows with a bounce at the tap, then rises and fades, with a glow and a ring of
 * sparks around it. "Reduce animation" leaves a heart that appears and fades briefly.
 */
@Composable
internal fun ZenithDoubleTapLikeBurst(
    state: ZenithDoubleTapLikeState,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val pop = remember { Animatable(0f) }
    val spark = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val burst = state.burst
    val density = LocalDensity.current
    val heartSize = 92.dp
    val heartPx = with(density) { heartSize.toPx() }

    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        pop.snapTo(0f)
        spark.snapTo(0f)
        fade.snapTo(0f)
        coroutineScope {
            launch { pop.animateTo(1f, if (reduceMotion) tween(120) else spring(dampingRatio = 0.42f, stiffness = 520f)) }
            launch { spark.animateTo(1f, tween(if (reduceMotion) 120 else 560, easing = FastOutSlowInEasing)) }
            launch {
                delay(if (reduceMotion) 300L else 420L)
                fade.animateTo(1f, tween(if (reduceMotion) 160 else 340, easing = FastOutSlowInEasing))
            }
        }
    }

    if (burst == 0 || !state.origin.isSpecified) return

    Box(
        modifier.drawBehind {
            val o = state.origin
            if (!o.isSpecified || reduceMotion) return@drawBehind
            val s = spark.value
            val visible = 1f - fade.value
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.30f * (1f - s) * visible), Color.Transparent),
                        center = o,
                        radius = heartPx * 0.95f,
                    ),
                radius = heartPx * 0.95f,
                center = o,
            )
            val turn = (burst % 3) * 0.26f
            for (i in 0 until 8) {
                val angle = (i * (2.0 * PI / 8)).toFloat() + turn
                val dist = heartPx * (0.55f + 0.95f * s)
                drawCircle(
                    color = Color.White.copy(alpha = (1f - s) * visible * 0.9f),
                    radius = 4.dp.toPx() * (1f - 0.6f * s),
                    center = Offset(o.x + cos(angle) * dist, o.y + sin(angle) * dist),
                )
            }
        },
    ) {
        Icon(
            imageVector = SimpIcons.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier =
                Modifier
                    .offset {
                        val o = state.origin
                        IntOffset((o.x - heartPx / 2f).roundToInt(), (o.y - heartPx / 2f).roundToInt())
                    }.size(heartSize)
                    .graphicsLayer {
                        val p = pop.value
                        val out = fade.value
                        val grow = p * (1f + 0.25f * out)
                        scaleX = grow
                        scaleY = grow
                        alpha = 1f - out
                        translationY = -48.dp.toPx() * out
                        rotationZ = if (reduceMotion) 0f else -14f * (1f - p)
                    },
        )
    }
}
