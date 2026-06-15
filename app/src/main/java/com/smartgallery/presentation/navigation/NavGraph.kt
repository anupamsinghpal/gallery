package com.smartgallery.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartgallery.presentation.albums.AlbumsScreen
import com.smartgallery.presentation.gallery.GalleryScreen
import com.smartgallery.presentation.map.MapScreen
import com.smartgallery.presentation.people.PeopleScreen
import com.smartgallery.presentation.settings.SettingsScreen
import com.smartgallery.presentation.theme.Primary
import com.smartgallery.presentation.viewer.ViewerScreen

/**
 * Navigation routes for the Smart Gallery app.
 */
sealed class Screen(val route: String) {
    data object Main : Screen("main")
    data object Gallery : Screen("gallery")
    data object Albums : Screen("albums")
    data object Map : Screen("map")
    data object People : Screen("people")
    data object Viewer : Screen("viewer/{mediaId}/{initialIndex}?bucketId={bucketId}") {
        fun createRoute(mediaId: Long, initialIndex: Int, bucketId: Long? = null) = 
            "viewer/$mediaId/$initialIndex" + (bucketId?.let { "?bucketId=$it" } ?: "")
    }
    data object Settings : Screen("settings")
}

/**
 * Bottom navigation items.
 */
data class BottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val bottomNavItems = listOf(
    BottomNavItem(
        route = Screen.Gallery.route,
        title = "Gallery",
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
    ),
    BottomNavItem(
        route = Screen.Albums.route,
        title = "Albums",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
    ),
    BottomNavItem(
        route = Screen.Map.route,
        title = "Map",
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
    ),
    BottomNavItem(
        route = Screen.People.route,
        title = "People",
        selectedIcon = Icons.Filled.Face,
        unselectedIcon = Icons.Outlined.Face,
    ),
)

@Composable
fun SmartGalleryNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Main.route,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        // Main screen with bottom navigation
        composable(
            route = Screen.Main.route,
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
        ) {
            MainScreenWithBottomNav(
                onMediaClick = { mediaId, index, bucketId ->
                    navController.navigate(Screen.Viewer.createRoute(mediaId, index, bucketId))
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
            )
        }

        // Media viewer screen (fullscreen, no bottom nav)
        composable(
            route = Screen.Viewer.route,
            arguments = listOf(
                navArgument("mediaId") { type = NavType.LongType },
                navArgument("initialIndex") { type = NavType.IntType },
                navArgument("bucketId") { 
                    type = NavType.LongType
                    defaultValue = -1L
                    nullable = false
                },
            ),
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Up,
                    animationSpec = tween(300),
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Down,
                    animationSpec = tween(300),
                )
            },
        ) {
            ViewerScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // Settings screen (placeholder for Iteration 6)
        composable(
            route = Screen.Settings.route,
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) },
        ) {
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

@Composable
fun MainScreenWithBottomNav(
    onMediaClick: (Long, Int, Long?) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val tabNavController = rememberNavController()
    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { 
                        it.route == item.route 
                    } == true

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            tabNavController.navigate(item.route) {
                                popUpTo(tabNavController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.title,
                            )
                        },
                        label = { Text(item.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Primary,
                            selectedTextColor = Primary,
                            indicatorColor = Primary.copy(alpha = 0.1f),
                        ),
                    )
                }
            }
        },
    ) { paddingValues ->
        NavHost(
            navController = tabNavController,
            startDestination = Screen.Gallery.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            composable(Screen.Gallery.route) {
                GalleryScreen(
                    onMediaClick = { id, idx -> onMediaClick(id, idx, null) },
                    onSettingsClick = onSettingsClick,
                )
            }
            composable(Screen.Albums.route) {
                AlbumsScreen(onMediaClick = onMediaClick)
            }
            composable(Screen.Map.route) {
                MapScreen(onMediaClick = { id, idx -> onMediaClick(id, idx, null) })
            }
            composable(Screen.People.route) {
                PeopleScreen(onMediaClick = { id, idx -> onMediaClick(id, idx, null) })
            }
        }
    }
}
