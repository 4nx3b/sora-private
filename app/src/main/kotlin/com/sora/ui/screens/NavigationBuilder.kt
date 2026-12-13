package com.sora.ui.screens

import com.sora.ui.component.haze.hazeSourceCompat
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.sora.db.entities.FormatEntity
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sora.LocalPlayerAwareWindowInsets
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable as navigationComposable
import androidx.navigation.compose.dialog
import com.sora.ui.theme.CircleShape
import com.sora.ui.theme.RoundedCornerShape
import com.sora.ui.utils.motionEnter
import com.sora.ui.utils.motionExit
import androidx.navigation.navArgument
import com.sora.ui.motion.MornyePage
import com.sora.ui.motion.mornyeEnter
import com.sora.ui.motion.mornyeExit
import com.sora.ui.motion.mornyePopEnter
import com.sora.ui.motion.mornyePopExit
import com.sora.R
import com.sora.LocalDatabase
import com.sora.constants.DarkModeKey
import com.sora.ui.theme.ForceDarkTheme
import com.sora.constants.PlaylistSortType
import com.sora.constants.PureBlackKey
import com.sora.db.entities.ArtistEntity
import com.sora.db.entities.SongArtistMap
import com.sora.db.entities.SongEntity
import com.sora.ui.component.ContainerCloseEasing
import com.sora.ui.component.ContainerCloseMillis
import com.sora.ui.component.ContainerOpenDamping
import com.sora.ui.component.ContainerOpenStiffness
import com.sora.ui.component.LocalNavAnimatedContentScope
import com.sora.ui.component.NavigationTitle
import com.sora.ui.component.containerTransformTarget
import com.sora.ui.screens.artist.ArtistAlbumsScreen
import com.sora.ui.screens.artist.ArtistItemsScreen
import com.sora.ui.screens.artist.ArtistScreen
import com.sora.ui.screens.artist.ArtistSongsScreen
import com.sora.ui.screens.playlist.AutoPlaylistScreen
import com.sora.ui.screens.playlist.CachePlaylistScreen
import com.sora.ui.screens.playlist.LocalPlaylistScreen
import com.sora.ui.screens.playlist.OnlinePlaylistScreen
import com.sora.ui.screens.playlist.TopPlaylistScreen
import com.sora.ui.screens.search.GenreScreen
import com.sora.ui.screens.search.OnlineSearchResult
import com.sora.ui.screens.search.SearchScreen
import com.sora.utils.rememberEnumPreference
import com.sora.utils.rememberPreference
import com.sora.ui.screens.settings.ProfileScreen
import com.sora.ui.screens.library.LibraryAlbumsScreen
import com.sora.ui.screens.SectionDetailScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.sora.viewmodels.HomeViewModel
import com.sora.ui.screens.library.LibraryArtistsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID

private val CoverRoutes = listOf("album/", "local_playlist/", "online_playlist/", "auto_playlist/", "module_store/")

private fun String?.opensFromCover(): Boolean = this != null && CoverRoutes.any { startsWith(it) }

// home moves on the card's clocks, the open spring going out and the close ease coming back, the tiny threshold keeps the spring from snapping the last 1% of the scale at the end
private val HomeRecedeSpring = spring(
    dampingRatio = ContainerOpenDamping,
    stiffness = ContainerOpenStiffness,
    visibilityThreshold = 0.001f,
)
private val HomeReturnEase = tween<Float>(ContainerCloseMillis, easing = ContainerCloseEasing)

/** Library screens recede like Home when a cover opens from them, and come back on the same clock. */
private fun libraryExitTo(route: String?): androidx.compose.animation.ExitTransition? =
    if (route.opensFromCover()) {
        scaleOut(HomeRecedeSpring, targetScale = 0.92f) + fadeOut(HomeRecedeSpring, targetAlpha = 0.45f)
    } else {
        null
    }

/** coming back from a cover page: the same clock as Home; anything else keeps the default */
private fun coverReturnFrom(route: String?): androidx.compose.animation.EnterTransition? =
    if (route.opensFromCover()) {
        scaleIn(HomeReturnEase, initialScale = 0.92f) + fadeIn(HomeReturnEase, initialAlpha = 0.45f)
    } else {
        null
    }

// a screen an album or playlist can be opened from, like the library's pages, search, an artist or home's section pages, it hands its transition scope to its covers so the page grows out of the tapped one and sinks back while the page is open like home does
private fun NavGraphBuilder.coverSourceComposable(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
) = composable(
    route = route,
    arguments = arguments,
    exitTransition = { libraryExitTo(targetState.destination.route) },
    popEnterTransition = { coverReturnFrom(initialState.destination.route) },
) { entry ->
    CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
        content(entry)
    }
}

private fun resolvedSettingsGridRoute(entry: androidx.navigation.NavBackStackEntry): String? {
    val route = entry.destination.route ?: return null
    if (route == com.sora.ui.screens.settings.modules.ModulePageRoutePattern) {
        val id = entry.arguments?.getString("id") ?: return null
        val page = entry.arguments?.getString("page") ?: return null
        return com.sora.ui.screens.settings.modules.modulePageRoute(id, page)
    }
    return route
}

// a settings page that expands out of its grid card when opened from the Settings grid redesign, while keeping normal transitions from list view, search, recommendations, or nested links
private fun NavGraphBuilder.settingsGridComposable(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    exitTransition: NavExit? = null,
    popEnterTransition: NavEnter? = null,
    content: @Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
) = composable(
    route = route,
    arguments = arguments,
    enterTransition = {
        val fromGrid = initialState.destination.route == com.sora.ui.screens.settings.SettingsListRoute &&
            com.sora.ui.screens.settings.SettingsGridTransition.claimForEntry(
                targetState,
                resolvedSettingsGridRoute(targetState),
            )
        if (fromGrid) fadeIn(tween(260)) else null
    },
    exitTransition = exitTransition,
    popEnterTransition = popEnterTransition,
    popExitTransition = {
        val toSettingsGrid = targetState.destination.route == com.sora.ui.screens.settings.SettingsListRoute &&
            com.sora.ui.screens.settings.SettingsGridTransition.keyForEntry(initialState.id) != null
        if (toSettingsGrid) {
            scaleOut(
                animationSpec = tween(260),
                targetScale = 0.82f,
                transformOrigin = TransformOrigin(0.5f, 0.22f),
            ) + fadeOut(tween(180))
        } else {
            null
        }
    },
) { entry ->
    val resolved = resolvedSettingsGridRoute(entry)
    val gridTransformKey = remember(entry.id, resolved) {
        com.sora.ui.screens.settings.SettingsGridTransition.claimForEntry(entry, resolved)
        com.sora.ui.screens.settings.SettingsGridTransition.keyForEntry(entry.id)
    }
    val customBg = com.sora.modules.skin.ActiveSkin.appBackground?.let { bg ->
        bg.background.screens.isEmpty() || route in bg.background.screens || "settings" in bg.background.screens
    } == true
    CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
        if (gridTransformKey != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .containerTransformTarget(
                        key = gridTransformKey,
                        sourceCornerRadius = com.sora.ui.screens.settings.SettingsGridCardCornerRadius,
                        requireSource = true,
                    )
                    .background(if (customBg) androidx.compose.ui.graphics.Color.Transparent else androidx.compose.ui.graphics.Color.Black),
            ) {
                content(entry)
            }
        } else {
            content(entry)
        }
    }
}

private fun libraryReturnFrom(route: String?): androidx.compose.animation.EnterTransition =
    if (route.opensFromCover()) {
        scaleIn(HomeReturnEase, initialScale = 0.92f) + fadeIn(HomeReturnEase, initialAlpha = 0.45f)
    } else {
        fadeIn(tween(150))
    }

private typealias NavEnter =
    androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.EnterTransition?
private typealias NavExit =
    androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>.() -> androidx.compose.animation.ExitTransition?

// every page of this graph goes through here instead of straight to the composable so its own transitions answer settings appearance animation, off means the page swaps in place, with the same defaults as navigation's
private fun NavGraphBuilder.composable(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    enterTransition: NavEnter? = null,
    exitTransition: NavExit? = null,
    popEnterTransition: NavEnter? = enterTransition,
    popExitTransition: NavExit? = exitTransition,
    content: @Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
): Unit {
    val settings = com.sora.ui.motion.isSettingsRoute(route)
    val tabs = com.sora.ui.screens.Screens.MainScreens.map { it.route }.toSet() + "library"
    navigationComposable(
        route = route,
        arguments = arguments,
        enterTransition = { motionEnter { enterTransition?.invoke(this) ?: if (com.sora.ui.motion.isTabSwitch(initialState.destination.route, targetState.destination.route, tabs)) com.sora.ui.motion.tabFadeIn() else if (settings) mornyeEnter() else null } },
        exitTransition = { motionExit { exitTransition?.invoke(this) ?: if (com.sora.ui.motion.isTabSwitch(initialState.destination.route, targetState.destination.route, tabs)) com.sora.ui.motion.tabFadeOut() else if (settings && com.sora.ui.motion.isSettingsRoute(targetState.destination.route)) mornyeExit() else null } },
        popEnterTransition = { motionEnter { popEnterTransition?.invoke(this) ?: if (settings && com.sora.ui.motion.isSettingsRoute(initialState.destination.route)) mornyePopEnter() else null } },
        popExitTransition = { motionExit { popExitTransition?.invoke(this) ?: if (settings) mornyePopExit() else null } },
        content = { entry ->
            val scope = this
            com.sora.ui.theme.DetailAccentHost(entry, scope) {
                if (settings && com.sora.ui.utils.AppMotion.enabled) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.foundation.LocalOverscrollFactory provides com.sora.ui.component.rememberIosOverscrollFactory(),
                    ) {
                        scope.MornyePage {
                            com.sora.ui.screens.settings.modules.ModuleTakeover(route, entry) { scope.content(entry) }
                        }
                    }
                } else {
                    com.sora.ui.screens.settings.modules.ModuleTakeover(route, entry) { scope.content(entry) }
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState
) {
    composable(
        route = Screens.Home.route,
        // opening a cover, home sinks back and dims while the card grows toward you then comes forward again on the way back in step with the card so a back swipe scrubs both
        exitTransition = {
            if (targetState.destination.route.opensFromCover()) {
                scaleOut(HomeRecedeSpring, targetScale = 0.92f) + fadeOut(HomeRecedeSpring, targetAlpha = 0.45f)
            } else {
                null
            }
        },
        popEnterTransition = {
            if (initialState.destination.route.opensFromCover()) {
                scaleIn(HomeReturnEase, initialScale = 0.92f) + fadeIn(HomeReturnEase, initialAlpha = 0.45f)
            } else {
                fadeIn(tween(150))
            }
        },
    ) {

        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            HomeScreen(navController = navController, snackbarHostState = snackbarHostState)
        }
    }

    coverSourceComposable(
        route = "section_detail/{sectionId}",
        arguments = listOf(
            navArgument("sectionId") {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val sectionId = backStackEntry.arguments?.getString("sectionId") ?: return@coverSourceComposable

        val homeViewModel: HomeViewModel = hiltViewModel(navController.getBackStackEntry(Screens.Home.route))
        SectionDetailScreen(
            navController = navController,
            sectionId = sectionId,
            homeViewModel = homeViewModel
        )
    }

    coverSourceComposable("history") {
        HistoryScreen(navController = navController)
    }

    composable(
        route = "coming_soon/{sectionTitle}",
        arguments = listOf(
            navArgument("sectionTitle") {
                type = NavType.StringType
            },
        ),
    ) { backStackEntry ->
        val sectionTitle = backStackEntry.arguments?.getString("sectionTitle") ?: return@composable
        ComingSoonScreen(navController = navController, sectionTitle = sectionTitle)
    }

    coverSourceComposable(Screens.Search.route) {
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val useDarkTheme = ForceDarkTheme
        val pureBlack = remember(pureBlackEnabled, useDarkTheme) {
            pureBlackEnabled && useDarkTheme
        }
        SearchScreen(
            navController = navController,
            pureBlack = pureBlack
        )
    }

    composable(
        route = "library",
        // a playlist opening from its cover: the Library sinks back while it grows, as Home does
        exitTransition = { libraryExitTo(targetState.destination.route) },
        popEnterTransition = { libraryReturnFrom(initialState.destination.route) },
    ) {
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val useDarkTheme = ForceDarkTheme
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            // the Library's top-fade haze lives in LibraryScaffold: only its list is the source, the fade sits under the header
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxSize()
            ) {
                com.sora.ui.screens.library.LibraryHomeScreen(
                    navController = navController,
                    pureBlack = remember(pureBlackEnabled, useDarkTheme) { pureBlackEnabled && useDarkTheme },
                )
            }
        }
    }

    coverSourceComposable("library/songs") {
        com.sora.ui.screens.library.LibrarySongsScreen(navController = navController)
    }

    composable(
        route = "library/playlists",
        exitTransition = { libraryExitTo(targetState.destination.route) },
        popEnterTransition = { libraryReturnFrom(initialState.destination.route) },
    ) {
        // the scope a playlist's cover needs to grow into its page, as on Home
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            com.sora.ui.screens.library.LibraryPlaylistsScreen(navController = navController)
        }
    }

    coverSourceComposable("library/added") {
        com.sora.ui.screens.library.LibraryRecentlyAddedScreen(navController = navController)
    }

    // one genre from the Library's Genres tab: the songs on the phone tagged with it
    coverSourceComposable(
        route = "local_genre/{name}",
        arguments = listOf(navArgument("name") { type = NavType.StringType }),
    ) {
        com.sora.ui.screens.library.LibraryGenreScreen(navController = navController)
    }

    // the library's local and cached tabs open these, the same pages again counting only that tab's songs
    com.sora.viewmodels.LibraryShelfKind.entries.forEach { shelf ->
        coverSourceComposable("library/${shelf.key}/added") {
            com.sora.ui.screens.library.LibraryRecentlyAddedScreen(navController = navController, shelf = shelf)
        }

        coverSourceComposable("library/${shelf.key}/albums") {
            com.sora.ui.screens.library.LibraryAlbumsScreen(navController = navController, shelf = shelf)
        }

        coverSourceComposable("library/${shelf.key}/artists") {
            com.sora.ui.screens.library.LibraryArtistsScreen(navController = navController, shelf = shelf)
        }

        composable(
            route = "library/${shelf.key}/playlists",
            exitTransition = { libraryExitTo(targetState.destination.route) },
            popEnterTransition = { libraryReturnFrom(initialState.destination.route) },
        ) {
            CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
                com.sora.ui.screens.library.LibraryPlaylistsScreen(navController = navController, shelf = shelf)
            }
        }
    }

    // one folder of the local tab, the path rides as a query so the folder of files with no known place opens too
    coverSourceComposable(
        route = com.sora.ui.screens.library.LocalFolderRoutePattern,
        arguments = listOf(
            navArgument("path") {
                type = NavType.StringType
                defaultValue = ""
            },
        ),
    ) {
        com.sora.ui.screens.library.LocalFolderScreen(navController = navController)
    }

    // manage folders on the local tab, built from the settings rows
    settingsGridComposable(com.sora.ui.screens.library.MusicFoldersRoute) {
        com.sora.ui.screens.library.MusicFoldersScreen(navController = navController)
    }

    // Everything one service brought in, whatever playlist it went into: Imported from Spotify.
    coverSourceComposable(
        route = "library/imported/{source}",
        arguments = listOf(navArgument("source") { type = NavType.StringType }),
    ) {
        com.sora.ui.screens.library.LibraryImportedScreen(navController = navController)
    }

    // The Imported tab's Playlists cards: the playlists one service brought in.
    composable(
        route = "library/imported/{source}/playlists",
        arguments = listOf(navArgument("source") { type = NavType.StringType }),
        exitTransition = { libraryExitTo(targetState.destination.route) },
        popEnterTransition = { libraryReturnFrom(initialState.destination.route) },
    ) { entry ->
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            com.sora.ui.screens.library.LibraryPlaylistsScreen(
                navController = navController,
                source = com.sora.importer.ImportSource.fromKey(entry.arguments?.getString("source")),
            )
        }
    }

    // the Imported tab's Albums cards: the albums one service's songs come from
    coverSourceComposable(
        route = "library/imported/{source}/albums",
        arguments = listOf(navArgument("source") { type = NavType.StringType }),
    ) {
        com.sora.ui.screens.library.LibraryAlbumsScreen(
            navController = navController,
            source = com.sora.importer.ImportSource.fromKey(it.arguments?.getString("source")),
        )
    }

    composable(Screens.Settings.route) {
        ProfileScreen(navController = navController)
    }

    composable("stats") {
        com.sora.ui.screens.recap.StatsScreen(navController = navController)
    }

    composable("cipher_settings") {
        com.sora.ui.screens.settings.CipherSettingsScreen(navController = navController)
    }

    composable("playback_diagnostics") {
        com.sora.ui.screens.settings.PlaybackDiagnosticsScreen(navController = navController)
    }

    composable(
        route = com.sora.ui.screens.settings.SettingsListRoute,
        // in Grid view, opening a category card sinks settings back and dims it just like Home when opening an album/playlist; list view keeps normal navigation
        exitTransition = {
            if (com.sora.ui.screens.settings.SettingsGridTransition.claimForEntry(targetState, resolvedSettingsGridRoute(targetState))) {
                scaleOut(HomeRecedeSpring, targetScale = 0.92f) + fadeOut(HomeRecedeSpring, targetAlpha = 0.45f)
            } else {
                null
            }
        },
        popEnterTransition = {
            if (com.sora.ui.screens.settings.SettingsGridTransition.keyForEntry(initialState.id) != null) {
                scaleIn(HomeReturnEase, initialScale = 0.92f) + fadeIn(HomeReturnEase, initialAlpha = 0.45f)
            } else {
                null
            }
        },
    ) {
        // on a wide screen the list itself stays at the left (MainActivity), so this side waits for a pick
        if (com.sora.ui.utils.isWideLayout()) {
            com.sora.ui.screens.settings.SettingsPanePlaceholder()
        } else {
            CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
                com.sora.ui.screens.settings.MochySettingsScreen(navController = navController)
            }
        }
    }

    composable(com.sora.ui.screens.settings.DebugLogsRoute) {
        com.sora.ui.screens.settings.DebugLogsScreen(navController = navController)
    }

    // app behaviour kept general's route, so old links and search results still land on it
    settingsGridComposable("general_settings") {
        com.sora.ui.screens.settings.AppBehaviourSettingsScreen(navController = navController)
    }

    settingsGridComposable(com.sora.ui.screens.settings.SecuritySettingsRoute) {
        com.sora.ui.screens.settings.SecuritySettingsScreen(navController = navController)
    }

    settingsGridComposable(com.sora.ui.screens.settings.PlaybackSettingsRoute) {
        com.sora.ui.screens.settings.PlaybackSettingsScreen(navController = navController)
    }

    settingsGridComposable(com.sora.ui.screens.settings.NowPlayingSettingsRoute) {
        com.sora.ui.screens.settings.NowPlayingSettingsScreen(navController = navController)
    }

    composable(
        route = com.sora.ui.screens.devices.SteeredSettingsRoute,
        arguments = listOf(navArgument("section") { type = NavType.StringType }),
    ) { entry ->
        val section = entry.arguments?.getString("section").orEmpty()
        com.sora.ui.screens.devices.SteeredSettingsCategoryScreen(
            navController = navController,
            sectionId = section,
        )
    }

    settingsGridComposable(com.sora.ui.screens.settings.integrations.IntegrationsRoute) {
        com.sora.ui.screens.settings.integrations.IntegrationsScreen(navController = navController)
    }


    composable(com.sora.ui.screens.settings.integrations.spotify.SpotifyRoute) {
        com.sora.ui.screens.settings.integrations.spotify.SpotifyScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.integrations.ListenBrainzRoute) {
        com.sora.ui.screens.settings.integrations.ListenBrainzScreen(navController = navController)
    }


    // one service's manage page, for every integration module
    composable(
        route = com.sora.ui.screens.settings.integrations.IntegrationManageRoutePattern,
        arguments = listOf(navArgument("id") { type = NavType.StringType }),
    ) { entry ->
        com.sora.ui.screens.settings.integrations.IntegrationManageScreen(
            navController = navController,
            serviceId = entry.arguments?.getString("id").orEmpty(),
        )
    }

    composable(com.sora.ui.screens.settings.integrations.navidrome.NavidromeIntegrationRoute) {
        com.sora.ui.screens.settings.integrations.navidrome.NavidromeScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.integrations.discord.DiscordRoute) {
        com.sora.ui.screens.settings.integrations.discord.DiscordScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.integrations.backup.BackupRoute) {
        com.sora.ui.screens.settings.integrations.backup.BackupScreen(navController = navController)
    }

    composable(
        route = com.sora.ui.screens.settings.integrations.ScrobbleServiceRoute,
        arguments = listOf(navArgument("site") { type = NavType.StringType }),
    ) { entry ->
        val site = com.sora.scrobble.ScrobbleSite.entries
            .find { it.name == entry.arguments?.getString("site") }
            ?: com.sora.scrobble.ScrobbleSite.LASTFM
        com.sora.ui.screens.settings.integrations.ScrobbleServiceScreen(navController = navController, site = site)
    }

    composable(com.sora.ui.screens.settings.InternetSettingsRoute) {
        com.sora.ui.screens.settings.InternetSettingsScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.ProxySettingsRoute) {
        com.sora.ui.screens.settings.ProxySettingsScreen(navController = navController)
    }

    // the Listen Together port's pages: the room, its settings and its chat,
    // in Neiro's shape (the screens carry their own imePadding; the system
    // bars arrive through the padding they are handed here)
    composable("listen_together") {
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ported.together.ui.SoraTogetherTheme {
                com.sora.ported.together.ui.ListenTogetherScreen(
                    onOpenChat = { navController.navigate("listen_together_chat") { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate("listen_together_settings") { launchSingleTop = true } },
                    contentPadding = soraTogetherPadding(),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
    composable("listen_together_settings") {
        com.sora.ported.together.ui.SoraTogetherTheme {
            com.sora.ported.together.ui.ListenTogetherSettingsScreen(
                onBack = { navController.popBackStack() },
                contentPadding = soraTogetherPadding(horizontal = 0.dp),
            )
        }
    }
    composable("listen_together_chat") {
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ported.together.ui.SoraTogetherTheme {
                com.sora.ported.together.ui.ListenTogetherChatScreen(
                    onBack = { navController.popBackStack() },
                    modifier = androidx.compose.ui.Modifier.fillMaxSize().windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.systemBars),
                )
            }
        }
    }

    composable("crossmix_settings") {
        com.sora.ui.screens.settings.CrossmixSettingsScreen(navController = navController)
    }

    composable(
        route = "developer_space?person={person}",
        arguments = listOf(navArgument("person") { type = NavType.IntType; defaultValue = 0 }),
    ) { entry ->
        val person = entry.arguments?.getInt("person") ?: 0
        com.sora.ui.screens.settings.devspace.DeveloperSpaceScreen(
            navController = navController,
            initialPage = person,
        )
    }

    composable(com.sora.ui.screens.settings.devspace.DevPlaygroundRoute) {
        com.sora.ui.screens.settings.devspace.DevPlaygroundScreen(navController = navController)
    }

    settingsGridComposable(com.sora.ui.screens.settings.storage.StorageRoute) {
        com.sora.ui.screens.settings.storage.StorageScreen(navController = navController)
    }

    composable("experimental_settings") {
        com.sora.ui.screens.settings.ExperimentalSettingsScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.importsync.ImportSyncRoute) {
        com.sora.ui.screens.settings.importsync.ImportSyncScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.importsync.ImportProvidersRoute) {
        com.sora.ui.screens.settings.importsync.ImportProvidersScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.importsync.ImportTuneMyMusicRoute) {
        com.sora.ui.screens.settings.importsync.TuneMyMusicImportScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.importsync.ImportProgressRoute) {
        com.sora.ui.screens.settings.importsync.ImportProgressScreen(navController = navController)
    }

    composable(com.sora.ui.screens.settings.importsync.YouTubeSyncRoute) {
        com.sora.ui.screens.settings.importsync.YouTubeSyncScreen(navController = navController)
    }

    composable(com.sora.ui.screens.muzo.MuzoFriendsRoute) {
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ui.screens.muzo.MuzoFriendsScreen(navController)
        }
    }

    composable(
        route = com.sora.ui.screens.muzo.MuzoProfileRoute,
        arguments = listOf(navArgument("username") { type = NavType.StringType }),
    ) { entry ->
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ui.screens.muzo.MuzoProfileScreen(navController, entry.arguments?.getString("username").orEmpty())
        }
    }

    // Threads-style Edit profile, opened from your own Muzo profile
    composable(com.sora.ui.screens.muzo.MuzoEditProfileRoute) {
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ui.screens.muzo.MuzoEditProfileScreen(navController)
        }
    }

    // a Muzo playlist opened from a profile: its song list (playback starts only on a song, Play or Shuffle)
    composable(
        route = com.sora.ui.screens.muzo.MuzoPlaylistRoute,
        arguments = listOf(
            navArgument("kind") { type = NavType.StringType },
            navArgument("key") { type = NavType.StringType },
            navArgument("name") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ui.screens.muzo.MuzoPlaylistScreen(
                navController,
                entry.arguments?.getString("kind"),
                entry.arguments?.getString("key"),
                entry.arguments?.getString("name").orEmpty(),
            )
        }
    }

    composable(
        route = com.sora.ui.screens.muzo.MuzoChatRoute,
        arguments = listOf(
            navArgument("userId") { type = NavType.StringType },
            navArgument("name") { type = NavType.StringType; defaultValue = "" },
            navArgument("username") { type = NavType.StringType; defaultValue = "" },
            navArgument("avatar") { type = NavType.StringType; defaultValue = "" },
        ),
    ) { entry ->
        val args = entry.arguments
        com.sora.ui.screens.muzo.MuzoGate(navController) {
            com.sora.ui.screens.muzo.MuzoChatScreen(
                navController = navController,
                userId = args?.getString("userId").orEmpty(),
                name = args?.getString("name").orEmpty(),
                username = args?.getString("username").orEmpty(),
                avatar = args?.getString("avatar")?.takeIf { it.isNotBlank() },
            )
        }
    }

    composable(
        route = com.sora.ui.screens.settings.importsync.AccountImportRoutePattern,
        arguments = listOf(
            navArgument("service") { type = NavType.StringType },
            // what a Re-sync opened the page for, and the services Re-sync all goes on to
            navArgument("resync") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("then") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) {
        com.sora.ui.screens.settings.importsync.AccountImportScreen(navController = navController)
    }


    composable("equalizer") {
        com.sora.ui.screens.equalizer.EqualizerScreen(navController = navController)
    }

    composable("gesture_settings") {
        com.sora.ui.screens.gesture.GestureScreen(navController = navController)
    }

    settingsGridComposable("customisation_settings") {
        com.sora.ui.screens.gesture.CustomisationScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.GlassSettingsRoute) {
        com.sora.ui.screens.settings.GlassSettingsScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.FontSettingsRoute) {
        com.sora.ui.screens.settings.FontSettingsScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.FontCatalogRoute) {
        com.sora.ui.screens.settings.FontCatalogScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.AodSettingsRoute) {
        com.sora.ui.screens.settings.AodSettingsScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.NavigationBarSettingsRoute) {
        com.sora.ui.screens.settings.NavigationBarSettingsScreen(navController = navController)
    }

    settingsGridComposable("audio_lab") {
        com.sora.ui.screens.audiolab.AudioLabScreen(navController = navController)
    }

    composable("audio_fx") {
        com.sora.ui.screens.audiolab.AudioFxScreen(navController = navController)
    }

    composable("audio_stage") {
        com.sora.ui.screens.audiolab.stage.StageScreen(navController = navController)
    }

    composable("audio_mixer") {
        com.sora.ui.screens.audiolab.mixer.MixerScreen(navController = navController)
    }

    composable("audio_mixer_bus/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
        com.sora.ui.screens.audiolab.mixer.BusScreen(navController = navController, busId = entry.arguments?.getInt("id") ?: 0)
    }

    composable("audio_liveprog/{uid}", arguments = listOf(navArgument("uid") { type = NavType.LongType })) { entry ->
        com.sora.ui.screens.audiolab.mixer.LiveprogEditorScreen(navController = navController, uid = entry.arguments?.getLong("uid") ?: 0L)
    }

    composable("audio_quality") {
        com.sora.ui.screens.audiolab.AudioQualityScreen(navController = navController)
    }

    composable("audio_pass") {
        com.sora.ui.screens.audiolab.AudioPassScreen(navController = navController)
    }

    settingsGridComposable(com.sora.ui.screens.settings.modules.ModulesRoute) {
        com.sora.ui.screens.settings.modules.ModulesScreen(navController = navController)
    }
    composable(com.sora.ui.screens.settings.telegram.TelegramSettingsRoute) {
        com.sora.ui.screens.settings.telegram.TelegramSettingsScreen(navController = navController)
    }
    composable(
        route = com.sora.ui.screens.settings.telegram.TelegramChatRoutePattern,
        arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
    ) { entry ->
        com.sora.ui.screens.settings.telegram.TelegramChatScreen(
            navController = navController,
            chatId = entry.arguments?.getLong("chatId") ?: 0L,
        )
    }
    // one shelf of the module manager
    composable(
        route = com.sora.ui.screens.settings.modules.ModuleCategoryRoutePattern,
        arguments = listOf(navArgument("id") { type = NavType.StringType }),
    ) { entry ->
        com.sora.ui.screens.settings.modules.ModuleCategoryScreen(
            navController = navController,
            category = com.sora.modules.ModuleCategory.fromWire(entry.arguments?.getString("id")) ?: com.sora.modules.ModuleCategory.Sources,
        )
    }
    // the node editor, opened on one slot's node when a setting sent us here
    settingsGridComposable(
        route = com.sora.ui.screens.settings.appmanager.AppManagerRoutePattern,
        arguments = listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null }),
    ) { entry ->
        com.sora.ui.screens.settings.appmanager.AppManagerScreen(
            navController = navController,
            focus = com.sora.modules.graph.Slot.fromWire(entry.arguments?.getString("focus")),
        )
    }
    // expands from the Module store card in Settings grid, and also acts as a cover source when a module opens its store page
    settingsGridComposable(
        route = com.sora.ui.screens.settings.modules.ModuleBrowserRoute,
        exitTransition = { libraryExitTo(targetState.destination.route) },
        popEnterTransition = { coverReturnFrom(initialState.destination.route) },
    ) {
        com.sora.ui.screens.settings.modules.ModuleBrowserScreen(navController = navController)
    }
    // one of the store's charts on its own page, on the store's own list so it never asks the feed again
    coverSourceComposable(
        route = com.sora.ui.screens.settings.modules.ModuleChartRoutePattern,
        arguments = listOf(navArgument("chart") { type = NavType.StringType }),
    ) { entry ->
        val browser = remember(entry) { navController.getBackStackEntry(com.sora.ui.screens.settings.modules.ModuleBrowserRoute) }
        com.sora.ui.screens.settings.modules.ModuleChartScreen(
            navController = navController,
            chart = com.sora.modules.browser.StoreChart.fromWire(entry.arguments?.getString("chart"))
                ?: com.sora.modules.browser.StoreChart.Popular,
            viewModel = hiltViewModel(browser),
        )
    }
    composable(
        route = com.sora.ui.screens.settings.modules.ModuleStoreRoutePattern,
        arguments = listOf(navArgument("post") { type = NavType.StringType }),
        enterTransition = { fadeIn(tween(300)) },
        popExitTransition = {
            scaleOut(animationSpec = tween(260), targetScale = 0.82f, transformOrigin = TransformOrigin(0.5f, 0.22f)) + fadeOut(tween(180))
        },
    ) { entry ->
        // the store page borrows the browser's list, so opening a module never waits on the feed again
        val browser = remember(entry) { navController.getBackStackEntry(com.sora.ui.screens.settings.modules.ModuleBrowserRoute) }
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            com.sora.ui.screens.settings.modules.ModuleStoreScreen(
                navController = navController,
                post = entry.arguments?.getString("post").orEmpty(),
                viewModel = hiltViewModel(browser),
            )
        }
    }

    composable(
        route = com.sora.ui.screens.settings.modules.ModuleRoutePattern,
        arguments = listOf(navArgument("id") { type = NavType.StringType }),
    ) { entry ->
        com.sora.ui.screens.settings.modules.ModuleScreen(
            navController = navController,
            id = entry.arguments?.getString("id").orEmpty(),
        )
    }

    settingsGridComposable(
        route = com.sora.ui.screens.settings.modules.ModulePageRoutePattern,
        arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("page") { type = NavType.StringType }),
    ) { entry ->
        com.sora.ui.screens.settings.modules.ModulePageScreen(
            navController = navController,
            id = entry.arguments?.getString("id").orEmpty(),
            pageId = entry.arguments?.getString("page").orEmpty(),
        )
    }

    composable(
        route = "browse/{browseId}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            }
        )
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId")
        )
    }

    composable(
        route = "search/{query}",
        arguments = listOf(
            navArgument("query") {
                type = NavType.StringType
            },
        ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            when {
                targetState.destination.route.opensFromCover() -> libraryExitTo(targetState.destination.route)
                targetState.destination.route?.startsWith("search/") == true -> fadeOut(tween(200))
                else -> fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            when {
                initialState.destination.route.opensFromCover() -> coverReturnFrom(initialState.destination.route)
                initialState.destination.route?.startsWith("search/") == true -> fadeIn(tween(250))
                else -> fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            fadeOut(tween(200))
        },
    ) {
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            OnlineSearchResult(navController)
        }
    }

    composable(
        route = "album/{albumId}",
        arguments = listOf(
            navArgument("albumId") {
                type = NavType.StringType
            },
        ),

        enterTransition = { fadeIn(tween(300)) },
        exitTransition = { libraryExitTo(targetState.destination.route) ?: fadeOut(tween(200)) },
        popEnterTransition = { coverReturnFrom(initialState.destination.route) ?: fadeIn(tween(300)) },

        popExitTransition = {
            scaleOut(
                animationSpec = tween(260),
                targetScale = 0.82f,
                transformOrigin = TransformOrigin(0.5f, 0.22f),
            ) + fadeOut(tween(180))
        },
    ) {
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            AlbumScreen(navController, scrollBehavior)
        }
    }

    coverSourceComposable(
        route = "artist/{artistId}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }

    coverSourceComposable(
        route = "artist/{artistId}/songs",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }

    coverSourceComposable(
        route = "artist/{artistId}/albums",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            }
        )
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }

    // "similar to <artist>": the artists, playlists and songs around one artist, from its page
    coverSourceComposable(
        route = "artist/{artistId}/similar",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        com.sora.ui.screens.artist.ArtistSimilarScreen(navController)
    }

    coverSourceComposable(
        route = "artist/{artistId}/items?browseId={browseId}?params={params}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }

    composable(
        route = "online_playlist/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
        enterTransition = { fadeIn(tween(300)) },
        exitTransition = { libraryExitTo(targetState.destination.route) ?: fadeOut(tween(200)) },
        popEnterTransition = { coverReturnFrom(initialState.destination.route) ?: fadeIn(tween(300)) },

        popExitTransition = {
            scaleOut(
                animationSpec = tween(260),
                targetScale = 0.82f,
                transformOrigin = TransformOrigin(0.5f, 0.22f),
            ) + fadeOut(tween(180))
        },
    ) {
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            OnlinePlaylistScreen(navController, scrollBehavior)
        }
    }

    composable(
        route = "local_playlist/{playlistId}?mixIt={mixIt}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
            navArgument("mixIt") {
                type = NavType.BoolType
                defaultValue = false
            },
        ),
        enterTransition = { fadeIn(tween(300)) },
        exitTransition = { libraryExitTo(targetState.destination.route) ?: fadeOut(tween(200)) },
        popEnterTransition = { coverReturnFrom(initialState.destination.route) ?: fadeIn(tween(300)) },

        popExitTransition = {
            scaleOut(
                animationSpec = tween(260),
                targetScale = 0.82f,
                transformOrigin = TransformOrigin(0.5f, 0.22f),
            ) + fadeOut(tween(180))
        },
    ) {
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            LocalPlaylistScreen(navController, scrollBehavior)
        }
    }

    composable(
        route = "auto_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
        enterTransition = { fadeIn(tween(300)) },
        exitTransition = { libraryExitTo(targetState.destination.route) ?: fadeOut(tween(200)) },
        popEnterTransition = { coverReturnFrom(initialState.destination.route) ?: fadeIn(tween(300)) },

        popExitTransition = {
            scaleOut(
                animationSpec = tween(260),
                targetScale = 0.82f,
                transformOrigin = TransformOrigin(0.5f, 0.22f),
            ) + fadeOut(tween(180))
        },
    ) {
        CompositionLocalProvider(LocalNavAnimatedContentScope provides this) {
            AutoPlaylistScreen(navController, scrollBehavior)
        }
    }

    composable(
        route = "cache_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "top_playlist/{top}",
        arguments = listOf(
            navArgument("top") {
                type = NavType.StringType
            },
        ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }

    coverSourceComposable(
        route = "genre/{browseId}?params={params}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
        val useDarkTheme = ForceDarkTheme
        GenreScreen(
            navController = navController,
            pureBlack = remember(pureBlackEnabled, useDarkTheme) {
                pureBlackEnabled && useDarkTheme
            },
        )
    }

    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        YouTubeBrowseScreen(navController)
    }

    coverSourceComposable("library/albums") {
        com.sora.ui.screens.library.LibraryAlbumsScreen(navController = navController)
    }

    coverSourceComposable("library/artists") {
        com.sora.ui.screens.library.LibraryArtistsScreen(navController = navController)
    }
}

@Composable
private fun soraTogetherPadding(horizontal: androidx.compose.ui.unit.Dp = 16.dp): androidx.compose.foundation.layout.PaddingValues {
    val bars = androidx.compose.foundation.layout.WindowInsets.systemBars.asPaddingValues()
    return androidx.compose.foundation.layout.PaddingValues(
        start = horizontal,
        end = horizontal,
        top = bars.calculateTopPadding() + 8.dp,
        bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 16.dp,
    )
}
