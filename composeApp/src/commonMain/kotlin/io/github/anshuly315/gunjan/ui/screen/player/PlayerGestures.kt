package io.github.anshuly315.gunjan.ui.screen.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.maxrave.domain.manager.DataStoreManager
import io.github.anshuly315.gunjan.ui.component.SettingItem
import io.github.anshuly315.gunjan.ui.icon.FastForward
import io.github.anshuly315.gunjan.ui.icon.FastRewind
import io.github.anshuly315.gunjan.ui.icon.Favorite
import io.github.anshuly315.gunjan.ui.icon.Lyrics
import io.github.anshuly315.gunjan.ui.icon.MoreVert
import io.github.anshuly315.gunjan.ui.icon.PlayArrow
import io.github.anshuly315.gunjan.ui.icon.QueueMusic
import io.github.anshuly315.gunjan.ui.icon.Repeat
import io.github.anshuly315.gunjan.ui.icon.Shuffle
import io.github.anshuly315.gunjan.ui.icon.SimpIcons
import io.github.anshuly315.gunjan.ui.icon.SkipNext
import io.github.anshuly315.gunjan.ui.icon.SkipPrevious
import io.github.anshuly315.gunjan.ui.screen.player.content.NowPlayingContentActions
import io.github.anshuly315.gunjan.ui.theme.typo
import io.github.anshuly315.gunjan.viewModel.UIEvent
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * What a gesture on the open player does, after Poweramp's configurable player gestures. Swipes
 * left and right already change track (the artwork pager) and a swipe down closes the player, so
 * the free gestures are a double tap and a long press on the artwork and page.
 */
enum class PlayerGestureAction(
    val key: String,
    val label: String,
) {
    NONE("none", "Nothing"),
    PLAY_PAUSE("play_pause", "Play / pause"),
    NEXT("next", "Next song"),
    PREVIOUS("previous", "Previous song"),
    FORWARD("forward", "Skip forward"),
    BACKWARD("backward", "Skip back"),
    LIKE("like", "Like / unlike"),
    QUEUE("queue", "Open queue"),
    LYRICS("lyrics", "Full-screen lyrics"),
    SHUFFLE("shuffle", "Shuffle on / off"),
    REPEAT("repeat", "Change repeat"),
    MORE("more", "Song menu"),
    ;

    companion object {
        fun from(key: String?, fallback: PlayerGestureAction) = entries.firstOrNull { it.key == key } ?: fallback
    }
}

enum class PlayerGesture(
    val key: String,
    val title: String,
    val default: PlayerGestureAction,
) {
    DOUBLE_TAP("gesture_double_tap", "Double tap", PlayerGestureAction.PLAY_PAUSE),
    LONG_PRESS("gesture_long_press", "Long press", PlayerGestureAction.NONE),
}

private fun PlayerGestureAction.icon(): ImageVector? =
    when (this) {
        PlayerGestureAction.NONE -> null
        PlayerGestureAction.PLAY_PAUSE -> SimpIcons.PlayArrow
        PlayerGestureAction.NEXT -> SimpIcons.SkipNext
        PlayerGestureAction.PREVIOUS -> SimpIcons.SkipPrevious
        PlayerGestureAction.FORWARD -> SimpIcons.FastForward
        PlayerGestureAction.BACKWARD -> SimpIcons.FastRewind
        PlayerGestureAction.LIKE -> SimpIcons.Favorite
        PlayerGestureAction.QUEUE -> SimpIcons.QueueMusic
        PlayerGestureAction.LYRICS -> SimpIcons.Lyrics
        PlayerGestureAction.SHUFFLE -> SimpIcons.Shuffle
        PlayerGestureAction.REPEAT -> SimpIcons.Repeat
        PlayerGestureAction.MORE -> SimpIcons.MoreVert
    }

/**
 * Wraps the player page. A double tap or long press that no button inside took runs the chosen
 * action and flashes its icon in the middle of the screen, so the user sees what happened.
 * Buttons, sliders and the artwork pager consume their own touches first, so they are unaffected.
 */
@Composable
fun PlayerGestureLayer(
    actions: NowPlayingContentActions,
    dataStore: DataStoreManager = koinInject(),
    content: @Composable () -> Unit,
) {
    val doubleTap by remember(dataStore) {
        dataStore.getString(PlayerGesture.DOUBLE_TAP.key).map { PlayerGestureAction.from(it, PlayerGesture.DOUBLE_TAP.default) }
    }.collectAsState(PlayerGesture.DOUBLE_TAP.default)
    val longPress by remember(dataStore) {
        dataStore.getString(PlayerGesture.LONG_PRESS.key).map { PlayerGestureAction.from(it, PlayerGesture.LONG_PRESS.default) }
    }.collectAsState(PlayerGesture.LONG_PRESS.default)
    val currentActions by rememberUpdatedState(actions)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val flash = remember { Animatable(0f) }
    var flashIcon by remember { mutableStateOf<ImageVector?>(null) }

    fun run(action: PlayerGestureAction) {
        val a = currentActions
        when (action) {
            PlayerGestureAction.NONE -> return
            PlayerGestureAction.PLAY_PAUSE -> a.onUIEvent(UIEvent.PlayPause)
            PlayerGestureAction.NEXT -> a.onUIEvent(UIEvent.Next)
            PlayerGestureAction.PREVIOUS -> a.onUIEvent(UIEvent.SkipToPrevious)
            PlayerGestureAction.FORWARD -> a.onUIEvent(UIEvent.Forward)
            PlayerGestureAction.BACKWARD -> a.onUIEvent(UIEvent.Backward)
            PlayerGestureAction.LIKE -> a.onUIEvent(UIEvent.ToggleLike)
            PlayerGestureAction.QUEUE -> a.onShowQueue()
            PlayerGestureAction.LYRICS -> a.onShowFullscreenLyrics()
            PlayerGestureAction.SHUFFLE -> a.onUIEvent(UIEvent.Shuffle)
            PlayerGestureAction.REPEAT -> a.onUIEvent(UIEvent.Repeat)
            PlayerGestureAction.MORE -> a.onShowMoreSheet()
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        flashIcon = action.icon()
        scope.launch {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(650))
        }
    }

    val gestureModifier =
        if (doubleTap == PlayerGestureAction.NONE && longPress == PlayerGestureAction.NONE) {
            Modifier
        } else {
            Modifier.pointerInput(doubleTap, longPress) {
                detectTapGestures(
                    onDoubleTap = if (doubleTap != PlayerGestureAction.NONE) ({ run(doubleTap) }) else null,
                    onLongPress = if (longPress != PlayerGestureAction.NONE) ({ run(longPress) }) else null,
                )
            }
        }
    Box(modifier = gestureModifier) {
        content()
        val icon = flashIcon
        if (icon != null) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            alpha = flash.value
                            val s = 0.8f + 0.3f * (1f - flash.value)
                            scaleX = s
                            scaleY = s
                        }.size(88.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
            }
        }
    }
}

/** The Settings rows: one per gesture, each opening a pick-one list of actions. */
@Composable
fun PlayerGestureSettings(dataStore: DataStoreManager = koinInject()) {
    val scope = rememberCoroutineScope()
    PlayerGesture.entries.forEach { gesture ->
        val current by remember(dataStore, gesture) {
            dataStore.getString(gesture.key).map { PlayerGestureAction.from(it, gesture.default) }
        }.collectAsState(gesture.default)
        var open by remember { mutableStateOf(false) }
        SettingItem(
            title = "${gesture.title} on the player",
            subtitle = current.label,
            smallSubtitle = true,
            onClick = { open = true },
        )
        if (open) {
            AlertDialog(
                onDismissRequest = { open = false },
                title = { Text("${gesture.title} on the player") },
                text = {
                    Column {
                        PlayerGestureAction.entries.forEach { action ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch { dataStore.putString(gesture.key, action.key) }
                                            open = false
                                        }.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = action == current, onClick = null)
                                Text(
                                    action.label,
                                    style = typo().bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { open = false }) { Text("Close", color = LocalContentColor.current) }
                },
            )
        }
    }
}
