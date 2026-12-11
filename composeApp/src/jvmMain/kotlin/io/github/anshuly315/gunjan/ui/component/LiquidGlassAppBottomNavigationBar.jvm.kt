package io.github.anshuly315.gunjan.ui.component

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import io.github.anshuly315.gunjan.expect.ui.PlatformBackdrop
import io.github.anshuly315.gunjan.viewModel.SharedViewModel
import kotlin.reflect.KClass

@Composable
actual fun LiquidGlassAppBottomNavigationBar(
    startDestination: Any,
    navController: NavController,
    backdrop: PlatformBackdrop,
    viewModel: SharedViewModel,
    isScrolledToTop: Boolean,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    onOpenNowPlaying: () -> Unit,
    liquidGlass: Boolean,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit
) {
}