package io.github.anshuly315.gunjan.radio.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.anshuly315.gunjan.radio.data.RadioStation
import io.github.anshuly315.gunjan.radio.data.RadioStore

internal fun shareStation(
    context: Context,
    s: RadioStation,
) {
    val link = s.homepage.ifBlank { s.streamUrl }
    val send =
        Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Listening to ${s.name} on Gunjan\n$link")
    context.startActivity(Intent.createChooser(send, "Share station").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}


internal const val LEVEL_MAX = 5

/** A pinch level of its own for one kind of list, kept across restarts. */
@Composable
internal fun rememberPrefLevel(key: String, default: Int): Pair<androidx.compose.runtime.MutableIntState, (Int) -> Unit> {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("radio_view_levels", Context.MODE_PRIVATE) }
    val state = remember(key) { mutableIntStateOf(prefs.getInt(key, default).coerceIn(0, LEVEL_MAX)) }
    val set: (Int) -> Unit = remember(key) { { l -> state.intValue = l; prefs.edit().putInt(key, l).apply() } }
    return state to set
}

/** Artwork for a genre, language or country list entry: the bundled genre picture, with the country code on it. */
@Composable
internal fun FacetArt(name: String, code: String, kind: String, modifier: Modifier, corner: Dp) {
    val context = LocalContext.current
    val res = remember(name, kind) {
        when (kind) {
            "language" -> io.github.anshuly315.gunjan.radio.data.FallbackArt.resFor(context, name, language = name)
            else -> io.github.anshuly315.gunjan.radio.data.FallbackArt.resFor(context, name, tags = name)
        }
    }
    Box(modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(corner)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF2B2F6E), Color(0xFF6A2C7E)))), contentAlignment = Alignment.Center) {
        if (res != 0) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(res), null, Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
        if (kind == "country") {
            Text(
                code.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                modifier = Modifier.background(Color(0x66000000), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/** Remembers the pinch level across pages and restarts. */
@Composable
internal fun rememberViewMode(store: RadioStore): androidx.compose.runtime.MutableIntState =
    remember { mutableIntStateOf(store.viewMode.coerceIn(0, LEVEL_MAX)) }

/**
 * One collection, six levels of detail, driven by pinching: 0 two text columns, 1 text list,
 * 2 list with small art, 3 list with large art, 4 grid of three, 5 grid of two with big art.
 * Pinch in for denser, out for larger; every step can repeat within one gesture. The listener
 * watches without consuming, so scrolling and taps still work.
 */
/**
 * The pinch gesture on its own, for any scrolling page: pinch in for denser, out for larger, one
 * level per step, every step can repeat within one gesture. It watches without consuming, so
 * scrolling and taps still work. No live scaling: the layout simply switches.
 */
internal fun Modifier.pinchLevel(
    level: androidx.compose.runtime.MutableIntState,
    onLevel: (Int) -> Unit,
): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var zoom = 1f
            do {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                if (ev.changes.size >= 2) {
                    zoom *= ev.calculateZoom()
                    if (zoom < 0.8f && level.intValue > 0) { onLevel(level.intValue - 1); zoom = 1f }
                    else if (zoom > 1.25f && level.intValue < LEVEL_MAX) { onLevel(level.intValue + 1); zoom = 1f }
                }
            } while (ev.changes.any { it.pressed })
        }
    }

/** One entry of a pinch layout: a row (with or without art) or a grid tile. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> PinchCell(
    i: Int,
    t: T,
    l: Int,
    artSize: Dp?,
    corner: Dp,
    sub: Boolean,
    row: Boolean,
    title: (T) -> String,
    subtitle: (T) -> String,
    art: @Composable (T, Modifier, Dp) -> Unit,
    trailing: @Composable (T) -> Unit,
    menu: @Composable (T, Boolean, () -> Unit) -> Unit,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember(t) { mutableStateOf(false) }
    val click = Modifier.combinedClickable(onClick = { onClick(i) }, onLongClick = { open = true })
    Box(modifier) {
        if (row) {
            Row(Modifier.fillMaxWidth().then(click).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (artSize != null) { art(t, Modifier.size(artSize), corner); Spacer(Modifier.width(12.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(title(t), color = Ink, fontSize = if (artSize == null) 13.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (sub) Text(subtitle(t), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                trailing(t)
            }
        } else {
            Column(Modifier.fillMaxWidth().then(click)) {
                art(t, Modifier.fillMaxWidth().aspectRatio(1f), corner)
                Spacer(Modifier.height(6.dp))
                Text(title(t), color = Ink, fontSize = if (l == 4) 12.sp else 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle(t), color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        menu(t, open) { open = false }
    }
}

/**
 * One collection, six levels of detail, driven by pinching: 0 two text columns, 1 text list,
 * 2 list with small art, 3 list with large art, 4 grid of three, 5 grid of two with big art.
 */
@Composable
internal fun <T> PinchCollection(
    items: List<T>,
    level: androidx.compose.runtime.MutableIntState,
    bottomPadding: Dp,
    onLevel: (Int) -> Unit,
    title: (T) -> String,
    subtitle: (T) -> String,
    art: @Composable (T, Modifier, Dp) -> Unit,
    trailing: @Composable (T) -> Unit = {},
    menu: @Composable (T, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    key: ((T) -> Any)? = null,
    onClick: (Int) -> Unit,
) {
    val l = level.intValue.coerceIn(0, LEVEL_MAX)
    val cols = gridColumnScale()
    // Keyed by item, so a long press (and its open sheet) stays with its item if the list changes.
    val itemKey: ((Int, T) -> Any)? = key?.let { k -> { _, t -> k(t) } }
    Box(Modifier.fillMaxSize().pinchLevel(level, onLevel)) {
        @Composable
        fun cell(i: Int, t: T, artSize: Dp?, corner: Dp, sub: Boolean, row: Boolean) =
            PinchCell(i, t, l, artSize, corner, sub, row, title, subtitle, art, trailing, menu, onClick)
        when (l) {
            0 ->
                LazyVerticalGrid(GridCells.Fixed(scaledColumns(2, cols)), contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
                    itemsIndexed(items, key = itemKey) { i, t -> cell(i, t, null, 0.dp, false, true) }
                }
            1 ->
                LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
                    itemsIndexed(items, key = itemKey) { i, t -> cell(i, t, null, 0.dp, true, true) }
                }
            2 ->
                LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
                    itemsIndexed(items, key = itemKey) { i, t -> cell(i, t, 44.dp, 10.dp, true, true) }
                }
            3 ->
                LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
                    itemsIndexed(items, key = itemKey) { i, t -> cell(i, t, 84.dp, 14.dp, true, true) }
                }
            else ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(scaledColumns(if (l == 4) 3 else 2, cols)),
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding, start = 12.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(items, key = itemKey) { i, t -> cell(i, t, null, if (l == 4) 14.dp else 20.dp, true, false) }
                }
        }
    }
}

/**
 * The same six levels as [PinchCollection], emitted into a LazyColumn that also holds other
 * content (Local home's Tracks section under its shelves). Grids become rows of cells, since a
 * LazyColumn cannot hold a LazyVerticalGrid. Pair it with [pinchLevel] on that LazyColumn.
 */
internal fun <T> androidx.compose.foundation.lazy.LazyListScope.pinchItems(
    items: List<T>,
    level: Int,
    title: (T) -> String,
    subtitle: (T) -> String,
    art: @Composable (T, Modifier, Dp) -> Unit,
    trailing: @Composable (T) -> Unit = {},
    menu: @Composable (T, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    columnScale: Float = 1f,
    onClick: (Int) -> Unit,
) {
    val l = level.coerceIn(0, LEVEL_MAX)
    when (l) {
        1, 2, 3 ->
            itemsIndexed(items) { i, t ->
                when (l) {
                    1 -> PinchCell(i, t, l, null, 0.dp, true, true, title, subtitle, art, trailing, menu, onClick)
                    2 -> PinchCell(i, t, l, 44.dp, 10.dp, true, true, title, subtitle, art, trailing, menu, onClick)
                    else -> PinchCell(i, t, l, 84.dp, 14.dp, true, true, title, subtitle, art, trailing, menu, onClick)
                }
            }
        else -> {
            val per = scaledColumns(when (l) { 0 -> 2; 4 -> 3; else -> 2 }, columnScale)
            val rows = items.indices.chunked(per)
            itemsIndexed(rows) { _, idx ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = if (l == 0) 0.dp else 12.dp, vertical = if (l == 0) 0.dp else 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (l == 0) 0.dp else 10.dp),
                ) {
                    idx.forEach { i ->
                        if (l == 0) {
                            PinchCell(i, items[i], l, null, 0.dp, false, true, title, subtitle, art, trailing, menu, onClick, Modifier.weight(1f))
                        } else {
                            PinchCell(i, items[i], l, null, if (l == 4) 14.dp else 20.dp, true, false, title, subtitle, art, trailing, menu, onClick, Modifier.weight(1f))
                        }
                    }
                    repeat(per - idx.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Stations in the pinch layout, with the station long-press menu. */
@Composable
internal fun StationCollection(
    stations: List<RadioStation>,
    store: RadioStore,
    modeState: androidx.compose.runtime.MutableIntState,
    bottomPadding: Dp,
    onPlay: (Int) -> Unit,
) {
    val context = LocalContext.current
    val favs by store.favourites.collectAsState()
    PinchCollection(
        items = stations,
        level = modeState,
        bottomPadding = bottomPadding,
        onLevel = { modeState.intValue = it; store.viewMode = it },
        title = { it.name },
        subtitle = { listOf(it.subtitle, it.quality).filter { x -> x.isNotBlank() }.joinToString(" · ") },
        art = { s, m, c -> StationArt(s, m, c) },
        trailing = { s ->
            val fav = favs.any { it.uuid == s.uuid }
            Text(
                if (fav) "♥" else "♡",
                color = if (fav) Color(0xFFFF8FB1) else Muted,
                fontSize = 22.sp,
                modifier = Modifier.clip(CircleShape).combinedClickable(onClick = { store.toggleFavourite(s) }).padding(8.dp),
            )
        },
        menu = { s, open, close ->
            val fav = favs.any { it.uuid == s.uuid }
            DropdownMenu(expanded = open, onDismissRequest = close) {
                DropdownMenuItem(text = { Text(if (fav) "Remove from favourites" else "Add to favourites") }, onClick = { store.toggleFavourite(s); close() })
                DropdownMenuItem(text = { Text("Share") }, onClick = { shareStation(context, s); close() })
                DropdownMenuItem(text = { Text("Hide this station") }, onClick = { store.hide(s.uuid); close() })
            }
        },
        onClick = onPlay,
    )
}


/**
 * How many times wider than a phone held upright the screen is (1 on a phone, about 2 on a phone
 * on its side), so a grid adds columns instead of blowing its tiles up in landscape.
 */
@Composable
internal fun gridColumnScale(): Float =
    (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 400f).coerceAtLeast(1f)

internal fun scaledColumns(base: Int, scale: Float): Int = (base * scale).toInt().coerceAtLeast(base)
