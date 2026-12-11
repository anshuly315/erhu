package io.github.anshuly315.gunjan.ui.screen.radio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Desktop has no Local tab: the generic menu shows instead. */
@Composable
actual fun LocalSongMenuHost(
    trackId: String,
    onDismiss: () -> Unit,
    onGoToLocal: () -> Unit,
    onMissing: () -> Unit,
    playerRows: List<LocalMenuRow>,
) {
    LaunchedEffect(trackId) { onMissing() }
}
