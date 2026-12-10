// Ported from erhu (github.com/lochanpthakke/erhu, GPL-3.0): HomeHero's smart-playlist banner.
@file:Suppress("MagicNumber")

package io.github.anshuly315.gunjan.radio.ui.mixart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** The banner's corner, as erhu's large cards. */
private val BANNER_RADIUS = 24.dp

/** The text column's share of the banner's width (the art's clear side, a little more). */
private const val TEXT_SHARE = 0.54f

/** A fine light rim and a soft sheen on the upper part: erhu's glass edge. */
private val GLASS_RIM = 1.dp
private const val GLASS_RIM_TOP = 0.34f
private const val GLASS_RIM_BOTTOM = 0.06f
private const val GLASS_SHEEN = 0.08f
private const val GLASS_SHEEN_END = 0.35f

/** The veil holds its strength under the text, eases off beyond it and is gone well before the right edge. */
private const val VEIL_HOLD = 0.5f
private const val VEIL_EASE = 0.64f
private const val VEIL_EASE_SHARE = 0.4f
private const val VEIL_END = 0.82f

/**
 * One smart mix as erhu draws it on its home screen: the mix's own generated art across the whole
 * banner (composed for the banner's shape, its focus to the right), the text light on dark art and
 * dark on light art, a veil of the art's own tone behind the text only as strong as contrast needs,
 * then Play and the song count. [aspect] is the banner's width / height.
 */
@Composable
fun MixBanner(
    key: String,
    title: String,
    songCount: Int,
    aspect: Float,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Banners of one width share an aspect bucket, so their art is laid out once.
    val bucket = (aspect * 10).toInt() / 10f
    val art = remember(key, bucket) { MixArt.banner(key, bucket) }
    val look = remember(art) { BannerLook.of(art.palette) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    BannerSurface(
        modifier =
            modifier
                .scale(if (pressed) 0.98f else 1f)
                .clickable(interactionSource = press, indication = null, onClick = onOpen),
    ) {
        MixArtCanvas(art = art, description = null, modifier = Modifier.fillMaxSize())
        if (look.veilAlpha > 0f) {
            Box(
                modifier =
                    Modifier.fillMaxSize().drawWithCache {
                        val veil = Color(look.veil)
                        val brush =
                            Brush.horizontalGradient(
                                0f to veil.copy(alpha = look.veilAlpha),
                                VEIL_HOLD to veil.copy(alpha = look.veilAlpha),
                                VEIL_EASE to veil.copy(alpha = look.veilAlpha * VEIL_EASE_SHARE),
                                VEIL_END to veil.copy(alpha = 0f),
                            )
                        onDrawBehind { drawRect(brush) }
                    },
            )
        }
        BannerText(title = title, songCount = songCount, look = look, onPlay = onPlay)
    }
}

@Composable
private fun BannerText(
    title: String,
    songCount: Int,
    look: BannerLook,
    onPlay: () -> Unit,
) {
    val text = Color(look.text)
    val quiet = text.copy(alpha = BannerLook.SECONDARY_ALPHA)
    Column(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(TEXT_SHARE).padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = "SMART PLAYLIST", fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold, color = quiet)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayPill(look = look, onClick = onPlay)
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = "$songCount songs", fontSize = 13.sp, color = quiet, maxLines = 1)
        }
    }
}

/** The banner's frame: rounded like erhu's large cards, finished with the glass edge drawn over the art. */
@Composable
private fun BannerSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.clip(RoundedCornerShape(BANNER_RADIUS)).glassEdge(), content = content)
}

private fun Modifier.glassEdge(): Modifier =
    drawWithCache {
        val corner = CornerRadius(BANNER_RADIUS.toPx())
        val stroke = GLASS_RIM.toPx()
        val rim = Brush.verticalGradient(listOf(Color.White.copy(alpha = GLASS_RIM_TOP), Color.White.copy(alpha = GLASS_RIM_BOTTOM)))
        val sheen = Brush.verticalGradient(0f to Color.White.copy(alpha = GLASS_SHEEN), GLASS_SHEEN_END to Color.White.copy(alpha = 0f))
        onDrawWithContent {
            drawContent()
            drawRect(sheen)
            // The stroke is centred on the edge and the banner is clipped: double it.
            drawRoundRect(rim, cornerRadius = corner, style = Stroke(width = stroke * 2))
        }
    }

/** Play: compact and obvious, in the banner's text colour (light on dark art, dark on light). */
@Composable
private fun PlayPill(
    look: BannerLook,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(look.text))
                .clickable(onClick = onClick)
                .padding(start = 14.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "▶", fontSize = 13.sp, color = Color(look.onText))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Play", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(look.onText))
    }
}

/**
 * How a banner's text sits on its art: [text] (light on a dark palette, dark on a light one), the
 * [veil] tone of the palette behind it and how strong it must be ([veilAlpha], 0 = no veil) for
 * the text to keep [TARGET_CONTRAST] against every colour that can appear on the text side: the
 * backdrop colours and the accents' soft glow over them. [onText] is the Play button's content.
 */
@Immutable
internal data class BannerLook(
    val text: Int,
    val onText: Int,
    val veil: Int,
    val veilAlpha: Float,
) {
    companion object {
        /** Above 4.5:1 so the secondary lines (at [SECONDARY_ALPHA]) still read at body-text contrast. */
        const val TARGET_CONTRAST = 6.0
        const val SECONDARY_ALPHA = 0.8f

        /** How strongly an accent's glow can tint the text side, at most. */
        private const val GLOW_SHARE = 0.45f

        /** The veil: the palette's first backdrop colour taken this far towards black (or white). */
        private const val VEIL_DEPTH = 0.62f
        private const val MAX_VEIL = 0.92f
        private const val VEIL_STEP = 0.02f

        private const val LIGHT_TEXT = 0xFFF7F3F2.toInt()
        private const val DARK_TEXT = 0xFF17141A.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val BYTE = 0xFF

        fun of(palette: ArtPalette): BannerLook {
            val lightText = palette.dark
            val text = if (lightText) LIGHT_TEXT else DARK_TEXT
            val veil = mix(if (lightText) BLACK else WHITE, palette.background.first(), VEIL_DEPTH)
            val textSide = palette.background + palette.accents.flatMap { accent -> palette.background.map { mix(accent, it, GLOW_SHARE) } }

            fun readable(alpha: Float) = textSide.all { contrast(text, mix(veil, it, alpha)) >= TARGET_CONTRAST }
            var alpha = 0f
            while (alpha < MAX_VEIL && !readable(alpha)) alpha += VEIL_STEP
            return BannerLook(
                text,
                onText = if (lightText) DARK_TEXT else LIGHT_TEXT,
                veil = veil,
                veilAlpha = alpha.coerceAtMost(MAX_VEIL),
            )
        }

        /** [top] over [bottom] at [share] (opaque result). */
        internal fun mix(
            top: Int,
            bottom: Int,
            share: Float,
        ): Int {
            fun channel(shift: Int) =
                ((((top shr shift) and BYTE) * share + ((bottom shr shift) and BYTE) * (1 - share)).toInt() and BYTE) shl shift
            return BLACK or channel(16) or channel(8) or channel(0)
        }

        /** WCAG contrast ratio of two opaque colours (1..21). */
        private fun contrast(
            a: Int,
            b: Int,
        ): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
        }

        private fun luminance(argb: Int): Double {
            fun channel(shift: Int): Double {
                val c = ((argb shr shift) and BYTE) / 255.0
                return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }
    }
}
