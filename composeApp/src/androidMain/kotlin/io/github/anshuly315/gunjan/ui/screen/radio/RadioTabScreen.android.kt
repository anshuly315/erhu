package io.github.anshuly315.gunjan.ui.screen.radio

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import org.koin.compose.koinInject
import io.github.anshuly315.gunjan.radio.data.RadioBrowserApi
import io.github.anshuly315.gunjan.radio.data.RadioPlayer
import io.github.anshuly315.gunjan.radio.data.RadioStore
import io.github.anshuly315.gunjan.radio.ui.RadioScreen

@Composable
actual fun RadioTabScreen(innerPadding: PaddingValues) {
    val context = LocalContext.current
    val handler: MediaPlayerHandler = koinInject()
    val api = remember { RadioBrowserApi() }
    val store = remember { RadioStore(context) }
    val player = remember(handler) { RadioPlayer(context, handler, api, store).also { it.restoreRegistry() } }
    val localPlayer = remember(handler) { io.github.anshuly315.gunjan.radio.local.LocalPlayer(context, handler) }
    ProvideRadioTheme {
    RadioScreen(
        localPlayer = localPlayer,
        api = api,
        store = store,
        player = player,
        modifier = Modifier,
        bottomPadding = innerPadding.calculateBottomPadding() + 120.dp,
    )
    }
}

@Composable
actual fun LocalTabScreen(innerPadding: PaddingValues) {
    val context = LocalContext.current
    val handler: MediaPlayerHandler = koinInject()
    val localPlayer = remember(handler) { io.github.anshuly315.gunjan.radio.local.LocalPlayer(context, handler) }
    ProvideRadioTheme {
        io.github.anshuly315.gunjan.radio.ui.LocalMusicScreen(
            player = localPlayer,
            bottomPadding = innerPadding.calculateBottomPadding() + 120.dp,
        )
    }
}

/** Radio and Local draw in the app's own colours and follow the Liquid glass setting. */
@Composable
internal fun ProvideRadioTheme(content: @Composable () -> Unit) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val dark = io.github.anshuly315.gunjan.ui.theme.LocalIsDarkTheme.current
    val glass = io.github.anshuly315.gunjan.ui.theme.LocalLiquidGlassEnabled.current
    val strength = io.github.anshuly315.gunjan.ui.component.GlassTuning.radioStrength
    val gradient = io.github.anshuly315.gunjan.ui.theme.LocalPageGradient.current != null
    val theme =
        remember(scheme, dark, glass, strength, gradient) {
            io.github.anshuly315.gunjan.radio.ui.RadioTheme(
                // Gradient UI: the app's gradient shows through; the glows still give the glass something to frost.
                bg = if (gradient) androidx.compose.ui.graphics.Color.Transparent else scheme.background,
                surface = scheme.surfaceContainerHigh,
                accent = scheme.primary,
                onAccent = scheme.onPrimary,
                muted = scheme.onSurfaceVariant,
                ink = scheme.onBackground,
                dark = dark,
                glass = glass,
                glassStrength = strength,
            )
        }
    androidx.compose.runtime.CompositionLocalProvider(io.github.anshuly315.gunjan.radio.ui.LocalRadioTheme provides theme, content = content)
}
