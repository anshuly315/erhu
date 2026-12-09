@file:Suppress("MagicNumber")

package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.expect.ui.MediaPlayerView
import com.maxrave.simpmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.FastForward
import com.maxrave.simpmusic.ui.icon.FastRewind
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.KeyboardDoubleArrowLeft
import com.maxrave.simpmusic.ui.icon.KeyboardDoubleArrowRight
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SoundCloudPlayerViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.absoluteValue
import kotlin.math.max

/**
 * The Poweramp player, after the layout of Poweramp's own player and widget (Poweramp is closed
 * source: nothing is taken from it but the arrangement). The cover runs edge to edge at the top with
 * repeat and shuffle on its lower corners; below it, on black, a waveform seek bar, the transport with
 * Poweramp's outer "previous / next category" buttons (here: the previous or next album in the queue),
 * the title, "Artist - Album", and a row of shortcuts.
 *
 * Gestures, as in Poweramp: swipe the cover to change track, long-press it for the menu, double-tap
 * its left or right half to jump 10 seconds back or forward.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentPoweramp(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val c = state.controllerState
    val accent = MaterialTheme.colorScheme.primary
    val ink = Color.White
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }

    // The waveform is decoded from the audio the player already holds; nothing extra is downloaded.
    val waveformModel: SoundCloudPlayerViewModel = koinViewModel()
    val videoId = state.videoId.orEmpty()
    LaunchedEffect(videoId) { waveformModel.loadWaveformOnly(videoId) }
    val waveform by waveformModel.waveform.collectAsStateWithLifecycle()
    val bars = waveform?.takeIf { it.videoId == videoId }?.bars

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LeftToRight {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // The cover is square and full width, but never so tall that the controls run off the screen.
                val coverSide = minOf(maxWidth, maxHeight - 330.dp).coerceAtLeast(200.dp)
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().height(coverSide)) {
                        PowerampCover(state = state, actions = actions, side = coverSide)
                        // A shade along the top keeps the status bar and the header readable over bright covers.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PowerampIcon(state.dismissIcon, "Close player", 26.dp, onClick = actions.onDismiss)
                            Text(
                                text =
                                    if (state.artworkQueue.isNotEmpty()) {
                                        "${state.currentOrderIndex + 1} / ${state.artworkQueue.size}"
                                    } else {
                                        ""
                                    },
                                color = ink.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            PowerampIcon(SimpIcons.MoreVert, "More options", 24.dp, onClick = actions.onShowMoreSheet)
                        }
                        // Repeat and shuffle on the cover's lower corners, as on Poweramp's player and widget.
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(72.dp)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))),
                        )
                        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                            PowerampIcon(
                                if (c.repeatState is RepeatState.One) SimpIcons.RepeatOne else SimpIcons.Repeat,
                                when (c.repeatState) {
                                    is RepeatState.One -> "Repeat one"
                                    is RepeatState.None -> "Repeat off"
                                    else -> "Repeat all"
                                },
                                26.dp,
                                tint = if (c.repeatState is RepeatState.None) ink.copy(alpha = 0.5f) else accent,
                                onClick = { actions.onUIEvent(UIEvent.Repeat) },
                            )
                            Spacer(Modifier.weight(1f))
                            PowerampIcon(
                                SimpIcons.Shuffle,
                                if (c.isShuffle) "Shuffle on" else "Shuffle off",
                                26.dp,
                                tint = if (c.isShuffle) accent else ink.copy(alpha = 0.5f),
                                onClick = { actions.onUIEvent(UIEvent.Shuffle) },
                            )
                        }
                    }

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        PowerampSeekBar(
                            state = state,
                            actions = actions,
                            bars = bars,
                            accent = accent,
                            ink = ink,
                        )

                        // ⏮⏮ previous album · ⏪ previous · ▶ · next ⏩ · next album ⏭⏭
                        val queue = state.artworkQueue
                        val index = state.currentOrderIndex
                        val previousAlbum = remember(queue, index) { previousAlbumStart(queue, index) }
                        val nextAlbum = remember(queue, index) { nextAlbumStart(queue, index) }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PowerampIcon(
                                SimpIcons.KeyboardDoubleArrowLeft,
                                "Previous album",
                                30.dp,
                                tint = ink.copy(alpha = if (previousAlbum != null) 0.55f else 0.2f),
                                enabled = previousAlbum != null,
                                onClick = { previousAlbum?.let(actions.onSeekToQueueIndex) },
                            )
                            PowerampIcon(
                                SimpIcons.FastRewind,
                                "Previous track",
                                44.dp,
                                tint = ink.copy(alpha = if (c.isPreviousAvailable) 1f else 0.35f),
                                onClick = { actions.onUIEvent(UIEvent.Previous) },
                            )
                            PowerampIcon(
                                if (c.isPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                                if (c.isPlaying) "Pause" else "Play",
                                64.dp,
                                onClick = { actions.onUIEvent(UIEvent.PlayPause) },
                            )
                            PowerampIcon(
                                SimpIcons.FastForward,
                                "Next track",
                                44.dp,
                                tint = ink.copy(alpha = if (c.isNextAvailable) 1f else 0.35f),
                                onClick = { actions.onUIEvent(UIEvent.Next) },
                            )
                            PowerampIcon(
                                SimpIcons.KeyboardDoubleArrowRight,
                                "Next album",
                                30.dp,
                                tint = ink.copy(alpha = if (nextAlbum != null) 0.55f else 0.2f),
                                enabled = nextAlbum != null,
                                onClick = { nextAlbum?.let(actions.onSeekToQueueIndex) },
                            )
                        }

                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.screenData.nowPlayingTitle,
                                color = ink,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000),
                            )
                            val album = state.artworkQueue.getOrNull(state.currentOrderIndex)?.album?.name
                            Text(
                                text = listOfNotNull(state.screenData.artistName.takeIf { it.isNotBlank() }, album?.takeIf { it.isNotBlank() }).joinToString(" - "),
                                color = ink.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.clickable(onClick = actions.onNavigateToArtist),
                            )
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PowerampIcon(
                                SimpIcons.Lyrics,
                                "Lyrics",
                                24.dp,
                                tint = ink.copy(alpha = if (state.screenData.lyricsData != null) 0.85f else 0.35f),
                                onClick = actions.onShowFullscreenLyrics,
                            )
                            PowerampIcon(
                                if (c.isLiked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
                                if (c.isLiked) "Remove from liked" else "Like",
                                24.dp,
                                tint = if (c.isLiked) accent else ink.copy(alpha = 0.85f),
                                onClick = { actions.onUIEvent(UIEvent.ToggleLike) },
                            )
                            PowerampIcon(
                                SimpIcons.Headphones,
                                "Output",
                                24.dp,
                                tint = if (state.castState.isRemote) accent else ink.copy(alpha = 0.85f),
                                onClick = { showOutputSheet = true },
                            )
                            PowerampIcon(SimpIcons.PlaylistAdd, "Add to playlist", 24.dp, tint = ink.copy(alpha = 0.85f), onClick = actions.onShowAddToPlaylist)
                            PowerampIcon(SimpIcons.QueueMusic, "Queue", 24.dp, tint = ink.copy(alpha = 0.85f), onClick = actions.onShowQueue)
                        }
                    }
                }
            }
        }
    }

    if (showOutputSheet) {
        AudioOutputSheetHost(castState = state.castState, onDismiss = { showOutputSheet = false })
    }
}

@Composable
private fun PowerampIcon(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    tint: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(max(size.value + 20f, 48f).dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
    }
}

/** The cover pager: one full-width square per queue entry, so a swipe changes track. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PowerampCover(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    side: Dp,
) {
    val latest by rememberUpdatedState(state)
    val latestActions by rememberUpdatedState(actions)
    HorizontalPager(
        state = state.artworkPagerState,
        beyondViewportPageCount = 1,
        userScrollEnabled = state.artworkQueue.isNotEmpty(),
        key = { idx -> "poweramp_${state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()}_$idx" },
        modifier = Modifier.fillMaxWidth().height(side),
    ) { page ->
        val isCurrent = page == state.artworkPagerState.currentPage
        val track = state.artworkQueue.getOrNull(page)
        var url by remember(page, state.screenData.thumbnailURL, track?.videoId) {
            mutableStateOf(
                if (isCurrent) state.screenData.thumbnailURL else track?.thumbnails?.maxByOrNull { it.width * it.height }?.url,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (isCurrent) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { latestActions.onShowMoreSheet() },
                                onDoubleTap = { at ->
                                    // Poweramp: double-tap the left or right of the cover to jump back or ahead.
                                    val total = latest.timelineState.total
                                    if (total > 0L && !latest.timelineState.isLive) {
                                        val now = total * latest.sliderValue / 100f
                                        val target = if (at.x < size.width / 2) now - 10_000f else now + 10_000f
                                        latestActions.onSliderChange((target / total * 100f).coerceIn(0f, 100f))
                                        latestActions.onSliderChangeFinished()
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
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
                // The music video or the canvas plays where the cover is; the cover stays under it.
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
            }
        }
    }
}

/**
 * Poweramp's waveform seek bar: the track's loudness as mirrored bars, the played part in the accent.
 * Before the waveform is decoded (or for a live stream) the same bar is a plain line. Tap or drag to seek.
 */
@Composable
private fun PowerampSeekBar(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    bars: FloatArray?,
    accent: Color,
    ink: Color,
) {
    val timeline = state.timelineState
    val progress = (state.sliderValue / 100f).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragProgress else progress
    val live = timeline.isLive
    val seek by rememberUpdatedState(actions)
    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .pointerInput(live) {
                    if (live) return@pointerInput
                    detectTapGestures { at ->
                        val p = (at.x / size.width).coerceIn(0f, 1f)
                        seek.onSliderChange(p * 100f)
                        seek.onSliderChangeFinished()
                    }
                }.pointerInput(live) {
                    if (live) return@pointerInput
                    detectDragGestures(
                        onDragStart = { at ->
                            dragging = true
                            dragProgress = (at.x / size.width).coerceIn(0f, 1f)
                            seek.onSliderChange(dragProgress * 100f)
                        },
                        onDragEnd = {
                            dragging = false
                            seek.onSliderChangeFinished()
                        },
                        onDragCancel = {
                            dragging = false
                            seek.onSliderChangeFinished()
                        },
                    ) { change, _ ->
                        dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                        seek.onSliderChange(dragProgress * 100f)
                    }
                },
        ) {
            val mid = size.height / 2
            val playedX = size.width * (if (live) 1f else shown)
            val levels = bars?.takeIf { it.isNotEmpty() && !live }
            if (levels == null) {
                val h = 3.dp.toPx()
                drawRoundRect(ink.copy(alpha = 0.25f), Offset(0f, mid - h / 2), Size(size.width, h), CornerRadius(h / 2))
                drawRoundRect(accent, Offset(0f, mid - h / 2), Size(playedX, h), CornerRadius(h / 2))
            } else {
                val step = 4.dp.toPx()
                val barWidth = 2.5.dp.toPx()
                val columns = max(1, (size.width / step).toInt())
                for (i in 0 until columns) {
                    // Each column takes the loudest bar it covers, so short peaks stay visible.
                    val from = i * levels.size / columns
                    val to = max(from + 1, (i + 1) * levels.size / columns).coerceAtMost(levels.size)
                    var level = 0f
                    for (j in from until to) level = maxOf(level, levels[j])
                    val half = (0.08f + 0.92f * level.coerceIn(0f, 1f)) * (mid - 1f)
                    val x = i * step
                    drawRoundRect(
                        color = if (x + barWidth / 2 <= playedX) accent else ink.copy(alpha = 0.3f),
                        topLeft = Offset(x, mid - half),
                        size = Size(barWidth, half * 2),
                        cornerRadius = CornerRadius(barWidth / 2),
                    )
                }
            }
            if (!live) {
                // The playhead.
                val w = 2.dp.toPx()
                drawRect(ink, Offset(playedX - w / 2, 0f), Size(w, size.height))
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Text(
                text = timeline.elapsedLabel(shown),
                style = MaterialTheme.typography.labelMedium,
                color = ink.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.CenterStart),
            )
            state.audioQualityLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Text(
                text =
                    if (live || timeline.total <= 0L) {
                        timeline.lengthLabel()
                    } else {
                        "-" + formatDuration(timeline.total - (timeline.total * shown).toLong())
                    },
                style = MaterialTheme.typography.labelMedium,
                color = ink.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

private fun Track.albumKey(): String = album?.id?.ifBlank { null } ?: album?.name.orEmpty()

/** Poweramp's "next category": the first queue entry after [index] from a different album, if any. */
internal fun nextAlbumStart(
    queue: List<Track>,
    index: Int,
): Int? {
    val current = queue.getOrNull(index) ?: return null
    val key = current.albumKey()
    for (i in index + 1 until queue.size) {
        if (queue[i].albumKey() != key) return i
    }
    return null
}

/**
 * Poweramp's "previous category": the start of the album run before the current one, if any. Inside
 * the first album of the queue there is nothing before it.
 */
internal fun previousAlbumStart(
    queue: List<Track>,
    index: Int,
): Int? {
    val current = queue.getOrNull(index) ?: return null
    val key = current.albumKey()
    var i = index - 1
    while (i >= 0 && queue[i].albumKey() == key) i--
    if (i < 0) return null
    val previousKey = queue[i].albumKey()
    while (i > 0 && queue[i - 1].albumKey() == previousKey) i--
    return i
}
