package io.github.anshuly315.gunjan.radio.ui

import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.domain.data.radio.RadioStreams
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.PlayerEvent
import com.maxrave.domain.mediaservice.handler.SimpleMediaState
import io.github.anshuly315.gunjan.radio.data.IcyReader
import io.github.anshuly315.gunjan.radio.data.RadioNow
import io.github.anshuly315.gunjan.radio.data.RadioPlayer
import io.github.anshuly315.gunjan.radio.data.RadioStation
import io.github.anshuly315.gunjan.radio.data.RadioStore
import io.github.anshuly315.gunjan.radio.ui.icons.LocalIcons
import io.github.anshuly315.gunjan.radio.ui.icons.Pause
import io.github.anshuly315.gunjan.radio.ui.icons.PlayArrow
import io.github.anshuly315.gunjan.radio.ui.icons.SkipNext
import io.github.anshuly315.gunjan.radio.ui.icons.SkipPrevious
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LiveRed = Color(0xFFFF4D4D)

/** The station on the speakers: found by the player's own media id, so Next/Previous follow it. */
@Composable
internal fun rememberPlayingStation(handler: MediaPlayerHandler): RadioStation? {
    val nowPlaying by handler.nowPlaying.collectAsState()
    val queue by RadioNow.queue.collectAsState()
    val picked by RadioNow.station.collectAsState()
    val id = nowPlaying?.mediaId
    if (!RadioStreams.isStation(id)) return null
    return queue.firstOrNull { RadioStreams.idFor(it.uuid) == id }
        ?: picked?.takeIf { RadioStreams.idFor(it.uuid) == id }
}

/**
 * What the playing station says is on air, with a live dot, its connection state and the
 * station transport: previous / play-pause / next move through the stations it was queued with.
 */
@Composable
internal fun NowPlayingCard(
    handler: MediaPlayerHandler,
    store: RadioStore,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = rememberPlayingStation(handler) ?: return
    val control by handler.controlState.collectAsState()
    val media by handler.simpleMediaState.collectAsState()
    val connecting = media is SimpleMediaState.Loading || media is SimpleMediaState.Buffering
    var title by remember(s.uuid) { mutableStateOf<String?>(null) }
    LaunchedEffect(s.uuid) {
        while (true) {
            if (store.showNowPlaying && !s.streamUrl.contains(".m3u8", true)) title = IcyReader.nowPlaying(s.streamUrl) ?: title
            delay(20_000)
        }
    }
    val status =
        when {
            connecting -> "CONNECTING"
            control.isPlaying -> "LIVE"
            else -> "PAUSED"
        }
    Column(modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StationArt(s, Modifier.size(52.dp), 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveDot(live = status == "LIVE", connecting = connecting)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "$status · ${s.name}",
                        color = if (status == "LIVE") LiveRed else Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(title ?: "Live radio", color = Ink, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (s.quality.isNotBlank()) Text(s.quality, color = Muted, fontSize = 11.sp, maxLines = 1)
            }
            Text("⇪", color = Ink, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { shareStation(context, s) }.padding(10.dp))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            TransportButton(LocalIcons.SkipPrevious, "Previous station") { scope.launch { handler.onPlayerEvent(PlayerEvent.Previous) } }
            TransportButton(if (control.isPlaying) LocalIcons.Pause else LocalIcons.PlayArrow, if (control.isPlaying) "Pause" else "Play", big = true) {
                scope.launch { handler.onPlayerEvent(PlayerEvent.PlayPause) }
            }
            TransportButton(LocalIcons.SkipNext, "Next station") { scope.launch { handler.onPlayerEvent(PlayerEvent.Next) } }
        }
    }
}

@Composable
private fun LiveDot(
    live: Boolean,
    connecting: Boolean,
) {
    val pulse = rememberInfiniteTransition(label = "live")
    val a by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(if (connecting) 380 else 900), RepeatMode.Reverse),
        label = "liveAlpha",
    )
    Box(
        Modifier
            .size(8.dp)
            .alpha(if (live || connecting) a else 1f)
            .clip(CircleShape)
            .background(if (live) LiveRed else if (connecting) Mint else Muted),
    )
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    label: String,
    big: Boolean = false,
    onClick: () -> Unit,
) {
    val size = if (big) 52.dp else 42.dp
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .then(if (big) Modifier.background(Mint.copy(alpha = 0.22f)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(if (big) 30.dp else 26.dp))
    }
}

/**
 * Eight numbered buttons, like a car radio's. Tap a filled one to play it (the queue is the
 * presets, so Next/Previous step through them); tap an empty one to save the station playing now;
 * long-press any to save the playing station there or empty it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PresetRow(
    store: RadioStore,
    player: RadioPlayer,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val presets by store.presets.collectAsState()
    val playing = rememberPlayingStation(player.handler)
    var editing by remember { mutableStateOf<Int?>(null) }

    fun save(slot: Int) {
        val s = playing
        if (s == null) {
            Toast.makeText(context, "Play a station first, then save it to a preset", Toast.LENGTH_SHORT).show()
        } else {
            store.setPreset(slot, s)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            Toast.makeText(context, "${s.name} saved to preset ${slot + 1}", Toast.LENGTH_SHORT).show()
        }
    }

    Column {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Presets", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Hold to save or clear", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(RadioStore.PRESET_SLOTS) { slot ->
                val station = presets.getOrNull(slot)
                val on = station != null && playing?.uuid == station.uuid
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp)) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (on) 2.dp else 1.dp, if (on) LiveRed else Ink.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {
                                    if (station == null) {
                                        save(slot)
                                    } else {
                                        val filled = presets.filterNotNull()
                                        scope.launch { player.play(filled, filled.indexOfFirst { it.uuid == station.uuid }, "Presets") }
                                    }
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    editing = slot
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (station != null) {
                            StationArt(station, Modifier.size(64.dp), 16.dp)
                            Box(
                                Modifier.align(Alignment.TopStart).padding(4.dp).size(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center,
                            ) { Text("${slot + 1}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        } else {
                            Text("${slot + 1}", color = Muted, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(station?.name ?: "Empty", color = if (station == null) Muted else Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    editing?.let { slot ->
        val current = presets.getOrNull(slot)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Preset ${slot + 1}") },
            text = {
                Text(
                    when {
                        playing != null && current != null -> "Replace ${current.name} with ${playing.name}?"
                        playing != null -> "Save ${playing.name} here?"
                        current != null -> "${current.name} is saved here. Play a station to replace it."
                        else -> "Play a station first, then save it here."
                    },
                )
            },
            confirmButton = {
                if (playing != null) TextButton(onClick = { save(slot); editing = null }) { Text("Save playing station") }
            },
            dismissButton = {
                Row {
                    if (current != null) TextButton(onClick = { store.setPreset(slot, null); editing = null }) { Text("Clear") }
                    TextButton(onClick = { editing = null }) { Text("Cancel") }
                }
            },
        )
    }
}
