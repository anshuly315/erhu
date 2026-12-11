package io.github.anshuly315.gunjan.ui.navigation.graph

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.anshuly315.gunjan.ui.navigation.destination.list.AlbumDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.ArtistDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.BrowseDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.LocalPlaylistDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.MoreAlbumsDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.PlaylistDestination
import io.github.anshuly315.gunjan.ui.navigation.destination.list.PodcastDestination
import io.github.anshuly315.gunjan.ui.screen.library.LocalPlaylistScreen
import io.github.anshuly315.gunjan.ui.screen.other.AlbumScreen
import io.github.anshuly315.gunjan.ui.screen.other.ArtistScreen
import io.github.anshuly315.gunjan.ui.screen.other.BrowseScreen
import io.github.anshuly315.gunjan.ui.screen.other.MoreAlbumsScreen
import io.github.anshuly315.gunjan.ui.screen.other.PlaylistScreen
import io.github.anshuly315.gunjan.ui.screen.other.PodcastScreen
import io.github.anshuly315.gunjan.ui.theme.ForceDarkContent

@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun NavGraphBuilder.listScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    composable<AlbumDestination> { entry ->
        val data = entry.toRoute<AlbumDestination>()
        ForceDarkContent {
            AlbumScreen(
                browseId = data.browseId,
                navController = navController,
            )
        }
    }
    composable<ArtistDestination> { entry ->
        val data = entry.toRoute<ArtistDestination>()
        ForceDarkContent {
            ArtistScreen(
                channelId = data.channelId,
                navController = navController,
            )
        }
    }
    composable<LocalPlaylistDestination> { entry ->
        val data = entry.toRoute<LocalPlaylistDestination>()
        ForceDarkContent {
            LocalPlaylistScreen(
                id = data.id,
                navController = navController,
            )
        }
    }
    composable<MoreAlbumsDestination> { entry ->
        val data = entry.toRoute<MoreAlbumsDestination>()
        MoreAlbumsScreen(
            innerPadding = innerPadding,
            navController = navController,
            type = data.type,
            id = data.id,
        )
    }
    composable<BrowseDestination> { entry ->
        val data = entry.toRoute<BrowseDestination>()
        BrowseScreen(
            innerPadding = innerPadding,
            navController = navController,
            browseId = data.browseId,
            params = data.params,
            title = data.title,
        )
    }
    composable<PlaylistDestination> { entry ->
        val data = entry.toRoute<PlaylistDestination>()
        ForceDarkContent {
            PlaylistScreen(
                playlistId = data.playlistId,
                isYourYouTubePlaylist = data.isYourYouTubePlaylist,
                navController = navController,
            )
        }
    }
    composable<PodcastDestination> { entry ->
        val data = entry.toRoute<PodcastDestination>()
        ForceDarkContent {
            PodcastScreen(
                podcastId = data.podcastId,
                navController = navController,
            )
        }
    }
}