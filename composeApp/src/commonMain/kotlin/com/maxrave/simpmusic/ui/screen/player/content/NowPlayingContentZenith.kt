@file:Suppress("MagicNumber")

package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.MediaPlayerView
import com.maxrave.simpmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.expect.ui.rememberDeviceVolumeController
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.liquidGlass
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Groups
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.MoreHoriz
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.icon.SkipPrevious
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithCircleGlyph
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithDoubleTapLikeBurst
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithMeshBackground
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithThinSlider
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithTransportGlyph
import com.maxrave.simpmusic.ui.screen.player.content.zenith.ZenithVolumeRow
import com.maxrave.simpmusic.ui.screen.player.content.zenith.rememberShownPlaying
import com.maxrave.simpmusic.ui.screen.player.content.zenith.rememberZenithDoubleTapLikeState
import com.maxrave.simpmusic.ui.screen.player.content.zenith.rememberZenithMeshPalette
import com.maxrave.simpmusic.ui.screen.player.content.zenith.zenithDoubleTapToLike
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlin.math.abs
import kotlin.math.absoluteValue

/**
 * The Zenith player, after Zenith (https://github.com/rezapranata089-bit/Zenith, a fork of
 * BitChord, GPL-3.0): a drifting mesh of the cover's own colours behind everything, the cover as a
 * floating square that shrinks back when paused, title and artist with the like and the menu
 * beside them, a hairline scrubber that thickens under the finger, transport glyphs that squash
 * and kick, a volume hairline and a bottom row of lyrics, output and queue.
 *
 * Gestures: swipe the cover to skip (the shell's artwork pager), double-tap it to like with a
 * heart burst, tap the grabber to close.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentZenith(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val c = state.controllerState
    val palette = rememberZenithMeshPalette(state.screenData.bitmap)
    val tint = Color.White
    val glassEnabled = LocalLiquidGlassEnabled.current
    val backdrop = rememberBackdrop(Color.Black)
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }
    val deviceVolume = rememberDeviceVolumeController()
    val isDesktop = getPlatform() == Platform.Desktop

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.matchParentSize().layerBackdrop(backdrop)) {
            ZenithMeshBackground(palette = palette, trackKey = state.videoId)
        }
        LeftToRight {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp),
            ) {
                // Grabber: a tap closes the player. On Desktop the page is a side panel that slides
                // nowhere, so it draws the dismiss glyph instead.
                Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                    if (isDesktop) {
                        ZenithCircleGlyph(
                            icon = state.dismissIcon,
                            contentDescription = "Close player",
                            onClick = actions.onDismiss,
                            tint = tint,
                            size = 22.dp,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                    } else {
                        Box(
                            Modifier
                                .size(width = 64.dp, height = 28.dp)
                                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { actions.onDismiss() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(width = 36.dp, height = 5.dp).clip(RoundedCornerShape(50)).background(tint.copy(alpha = 0.35f)))
                        }
                    }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ZenithArtwork(state = state, actions = actions)
                }

                // Title and artist, with the like and the menu beside them.
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.screenData.nowPlayingTitle,
                            color = tint,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000),
                        )
                        Text(
                            text = state.screenData.artistName,
                            color = tint.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = actions.onNavigateToArtist),
                        )
                    }
                    ZenithCircleGlyph(
                        icon = if (c.isLiked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
                        contentDescription = if (c.isLiked) "Remove from liked" else "Like",
                        onClick = { actions.onUIEvent(UIEvent.ToggleLike) },
                        active = c.isLiked,
                        popOnActive = true,
                        tint = tint,
                    )
                    Spacer(Modifier.width(6.dp))
                    ZenithCircleGlyph(
                        icon = SimpIcons.MoreHoriz,
                        contentDescription = "More options",
                        onClick = actions.onShowMoreSheet,
                        tint = tint,
                        size = 26.dp,
                        background = tint.copy(alpha = 0.14f),
                    )
                }

                Spacer(Modifier.height(10.dp))
                ZenithScrubber(state = state, actions = actions, tint = tint)

                // Shuffle · previous · play/pause · next · repeat. Shuffle and repeat sit at the
                // ends, small and faded while off, so the three big glyphs keep Zenith's spacing.
                val (shownPlaying, setTapped) = rememberShownPlaying(c.isPlaying)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ZenithCircleGlyph(
                        icon = SimpIcons.Shuffle,
                        contentDescription = if (c.isShuffle) "Shuffle on" else "Shuffle off",
                        onClick = { actions.onUIEvent(UIEvent.Shuffle) },
                        tint = tint.copy(alpha = if (c.isShuffle) 1f else 0.45f),
                        size = 24.dp,
                        background = if (c.isShuffle) tint.copy(alpha = 0.16f) else Color.Transparent,
                    )
                    ZenithTransportGlyph(
                        icon = SimpIcons.SkipPrevious,
                        contentDescription = "Previous track",
                        size = 48.dp,
                        touchSize = 56.dp,
                        heightScale = 0.85f,
                        direction = -1,
                        enabled = c.isPreviousAvailable,
                        onClick = { actions.onUIEvent(UIEvent.Previous) },
                        tint = tint,
                    )
                    ZenithTransportGlyph(
                        icon = if (shownPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                        contentDescription = if (shownPlaying) "Pause" else "Play",
                        size = 68.dp,
                        touchSize = 80.dp,
                        onClick = {
                            setTapped(!shownPlaying)
                            actions.onUIEvent(UIEvent.PlayPause)
                        },
                        tint = tint,
                    )
                    ZenithTransportGlyph(
                        icon = SimpIcons.SkipNext,
                        contentDescription = "Next track",
                        size = 48.dp,
                        touchSize = 56.dp,
                        heightScale = 0.85f,
                        direction = 1,
                        enabled = c.isNextAvailable,
                        onClick = { actions.onUIEvent(UIEvent.Next) },
                        tint = tint,
                    )
                    ZenithCircleGlyph(
                        icon = if (c.repeatState is RepeatState.One) SimpIcons.RepeatOne else SimpIcons.Repeat,
                        contentDescription =
                            when (c.repeatState) {
                                is RepeatState.One -> "Repeat one"
                                is RepeatState.None -> "Repeat off"
                                else -> "Repeat all"
                            },
                        onClick = { actions.onUIEvent(UIEvent.Repeat) },
                        tint = tint.copy(alpha = if (c.repeatState !is RepeatState.None) 1f else 0.45f),
                        size = 24.dp,
                        background = if (c.repeatState !is RepeatState.None) tint.copy(alpha = 0.16f) else Color.Transparent,
                    )
                }

                // The phone's own media volume on Android, the player's level on Desktop.
                if (deviceVolume == null) {
                    var playerVolume by remember { mutableFloatStateOf(c.volume) }
                    var dragging by remember { mutableStateOf(false) }
                    ZenithVolumeRow(
                        value = if (dragging) playerVolume else c.volume,
                        onValueChange = {
                            if (!dragging) playerVolume = c.volume
                            dragging = true
                            // Every step is written to settings, so small ones are skipped.
                            if (abs(it - playerVolume) >= 0.02f || it == 0f || it == 1f) {
                                playerVolume = it
                                actions.onUIEvent(UIEvent.UpdateVolume(it))
                            }
                        },
                        onValueChangeFinished = { dragging = false },
                        tint = tint,
                    )
                } else {
                    ZenithVolumeRow(
                        value = deviceVolume.volumeFraction,
                        onValueChange = { deviceVolume.setVolumeFraction(it) },
                        onValueChangeFinished = {},
                        tint = tint,
                    )
                }

                Spacer(Modifier.height(10.dp))
                // Lyrics · [output | listen together] · queue.
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                    ZenithCircleGlyph(
                        icon = SimpIcons.Lyrics,
                        contentDescription = "Lyrics",
                        onClick = actions.onShowFullscreenLyrics,
                        tint = tint.copy(alpha = if (state.screenData.lyricsData != null) 0.85f else 0.35f),
                        size = 26.dp,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    val pillShape = RoundedCornerShape(50)
                    Row(
                        Modifier
                            .height(40.dp)
                            .then(
                                if (glassEnabled) {
                                    Modifier.liquidGlass(backdrop, pillShape, interactive = false)
                                } else {
                                    Modifier.clip(pillShape).background(tint.copy(alpha = 0.12f))
                                },
                            ).clip(pillShape),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillSegment(onClick = { showOutputSheet = true }) {
                            Icon(
                                SimpIcons.Headphones,
                                contentDescription = "Output",
                                tint = if (state.castState.isRemote) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(Modifier.width(1.dp).height(20.dp).background(tint.copy(alpha = 0.22f)))
                        PillSegment(onClick = actions.onOpenListenTogether) {
                            Icon(SimpIcons.Groups, contentDescription = "Listen Together", tint = tint.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                        }
                    }
                    ZenithCircleGlyph(
                        icon = SimpIcons.QueueMusic,
                        contentDescription = "Queue",
                        onClick = actions.onShowQueue,
                        tint = tint.copy(alpha = 0.85f),
                        size = 26.dp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
    }

    if (showOutputSheet) {
        AudioOutputSheetHost(castState = state.castState, onDismiss = { showOutputSheet = false })
    }
}

@Composable
private fun PillSegment(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier.width(64.dp).height(40.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Zenith's scrubber with the elapsed time, the stream's quality in the middle, and the time left. */
@Composable
private fun ZenithScrubber(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    tint: Color,
) {
    val timeline = state.timelineState
    val progress = (state.sliderValue / 100f).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth()) {
        ZenithThinSlider(
            value = if (timeline.isLive) 1f else progress,
            enabled = !timeline.isLive,
            onValueChange = { actions.onSliderChange(it * 100f) },
            onValueChangeFinished = actions.onSliderChangeFinished,
        )
        Box(Modifier.fillMaxWidth().offset(y = (-2).dp)) {
            Text(
                text = timeline.elapsedLabel(progress),
                style = MaterialTheme.typography.labelMedium,
                color = tint.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.CenterStart),
            )
            state.audioQualityLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Text(
                text =
                    if (timeline.isLive || timeline.total <= 0L) {
                        timeline.lengthLabel()
                    } else {
                        "-" + formatDuration(timeline.total - (timeline.total * progress).toLong())
                    },
                style = MaterialTheme.typography.labelMedium,
                color = tint.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/** How small the cover sits while paused, Zenith's ARTWORK_PAUSE_SHRINK_SCALE. */
private const val PAUSED_SCALE = 0.88f

/**
 * The cover: one square per queue entry on the shell's pager, so a swipe skips. Neighbours shrink
 * and fade as they leave the middle; the current one shrinks back while paused and takes a
 * double-tap to like. The music video or the track's canvas plays in place of the cover.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ZenithArtwork(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val playingScale by animateFloatAsState(
        targetValue = if (state.controllerState.isPlaying) 1f else PAUSED_SCALE,
        animationSpec = tween(durationMillis = 420),
        label = "zenithArtworkScale",
    )
    val doubleTap = rememberZenithDoubleTapLikeState()
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side: Dp = minOf(maxWidth, maxHeight - 16.dp).coerceAtLeast(120.dp)
        val sidePad = ((maxWidth - side) / 2).coerceAtLeast(0.dp)
        val shape = RoundedCornerShape(12.dp)
        HorizontalPager(
            state = state.artworkPagerState,
            contentPadding = PaddingValues(horizontal = sidePad),
            pageSpacing = 24.dp,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.CenterVertically,
            userScrollEnabled = state.artworkQueue.isNotEmpty(),
            key = { idx -> "zenith_${state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()}_$idx" },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val distance =
                ((page - state.artworkPagerState.currentPage) - state.artworkPagerState.currentPageOffsetFraction)
                    .absoluteValue
                    .coerceIn(0f, 1f)
            val isCurrent = page == state.artworkPagerState.currentPage
            val track = state.artworkQueue.getOrNull(page)
            var url by remember(page, state.screenData.thumbnailURL, track?.videoId) {
                mutableStateOf(
                    if (isCurrent) state.screenData.thumbnailURL else track?.thumbnails?.maxByOrNull { it.width * it.height }?.url,
                )
            }
            Box(
                Modifier
                    .size(side)
                    .graphicsLayer {
                        val scale = lerp(playingScale, PAUSED_SCALE * 0.92f, distance)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.5f, distance)
                    }.shadow(elevation = 24.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(Color.Black.copy(alpha = 0.3f))
                    .then(
                        if (isCurrent) {
                            Modifier.zenithDoubleTapToLike(doubleTap, enabled = true) {
                                if (!state.controllerState.isLiked) actions.onUIEvent(UIEvent.ToggleLike)
                            }
                        } else {
                            Modifier.clickable { actions.onSeekToQueueIndex(page) }
                        },
                    ),
            ) {
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(url)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(300)
                            .build(),
                    contentDescription = track?.title,
                    contentScale = ContentScale.Crop,
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    onSuccess = { if (isCurrent) actions.onArtworkBitmap(it.result.image.toImageBitmap()) },
                    onError = {
                        val fallback = url?.replace("maxresdefault", "hqdefault")
                        if (fallback != null && fallback != url) url = fallback
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCurrent) {
                    // What the other styles play in place of the cover. The cover stays under it,
                    // because its bitmap is what colours the mesh.
                    val canvasVideo = state.screenData.canvasData?.takeIf { it.isVideo }?.url
                    val showVideo = state.screenData.isVideo && state.shouldShowVideo
                    if (showVideo || canvasVideo != null) {
                        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                            if (showVideo) {
                                MediaPlayerViewWithSubtitle(
                                    playerName = MAIN_PLAYER,
                                    modifier = Modifier.align(Alignment.Center),
                                    shouldShowSubtitle = true,
                                    shouldPip = false,
                                    shouldScaleDownSubtitle = true,
                                    timelineState = state.timelineState,
                                    lyricsData = state.screenData.lyricsData?.lyrics,
                                    translatedLyricsData = state.screenData.lyricsData?.translatedLyrics?.first,
                                    isInPipMode = state.isInPipMode,
                                    mainTextStyle = typo().bodyLarge,
                                    translatedTextStyle = typo().bodyMedium,
                                )
                            } else if (canvasVideo != null) {
                                MediaPlayerView(url = canvasVideo, modifier = Modifier.fillMaxSize(), cropToBounds = true)
                            }
                        }
                    }
                    ZenithDoubleTapLikeBurst(state = doubleTap, modifier = Modifier.matchParentSize())
                }
            }
        }
    }
}
