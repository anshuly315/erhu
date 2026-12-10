package io.github.anshuly315.gunjan.ui.navigation.graph

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.anshuly315.gunjan.ui.navigation.destination.home.AppLogDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.CreditDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.ListenTogetherDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.ListenTogetherSettingsDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.MoodDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.NotificationDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.home.SettingsDestination
import io.github.anshuly315.gunjan.ui.screen.home.ListenTogetherScreen
import io.github.anshuly315.gunjan.ui.screen.home.ListenTogetherSettingsScreen
import io.github.anshuly315.gunjan.ui.screen.home.MoodScreen
import io.github.anshuly315.gunjan.ui.screen.home.NotificationScreen
import io.github.anshuly315.gunjan.ui.screen.home.SettingScreen
import io.github.anshuly315.gunjan.ui.screen.other.AppLogScreen
import io.github.anshuly315.gunjan.ui.screen.other.CreditScreen

fun NavGraphBuilder.homeScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    composable<CreditDestination> {
        CreditScreen(
            paddingValues = innerPadding,
            navController = navController,
        )
    }
    composable<AppLogDestination> {
        AppLogScreen(
            paddingValues = innerPadding,
            navController = navController,
        )
    }
    composable<MoodDestination> { entry ->
        val params = entry.toRoute<MoodDestination>().params
        MoodScreen(
            navController = navController,
            params = params,
        )
    }
    composable<ListenTogetherDestination> {
        ListenTogetherScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
    composable<ListenTogetherSettingsDestination> {
        ListenTogetherSettingsScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
    composable<NotificationDestination> {
        NotificationScreen(
            navController = navController,
        )
    }
    composable<SettingsDestination> {
        SettingScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
}