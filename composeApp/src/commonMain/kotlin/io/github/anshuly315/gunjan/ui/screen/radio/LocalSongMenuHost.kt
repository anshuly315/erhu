package io.github.anshuly315.gunjan.ui.screen.radio

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** A row the player adds to the local song menu. */
class LocalMenuRow(
    val icon: ImageVector,
    val text: String,
    val hint: String? = null,
    val onClick: () -> Unit,
)

/**
 * The Now Playing ⋯ menu for a phone file: the Local tab's long-press sheet plus [playerRows].
 * [onMissing] fires when the file is not on the phone any more, so the caller shows its own menu.
 */
@Composable
expect fun LocalSongMenuHost(
    trackId: String,
    onDismiss: () -> Unit,
    onGoToLocal: () -> Unit,
    onMissing: () -> Unit,
    playerRows: List<LocalMenuRow>,
)
