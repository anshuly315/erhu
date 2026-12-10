package io.github.anshuly315.gunjan.ui.screen.radio

import androidx.compose.runtime.Composable
import io.github.anshuly315.gunjan.radio.ui.LocalTagEditorDialog

@Composable
actual fun LocalTagEditorHost(trackId: String, onDismiss: () -> Unit) = LocalTagEditorDialog(trackId, onDismiss)
