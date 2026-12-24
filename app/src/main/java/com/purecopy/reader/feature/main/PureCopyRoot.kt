package com.purecopy.reader.feature.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Person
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
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.feature.bookshelf.BookshelfScreen
import com.purecopy.reader.feature.category.CategoryScreen
import com.purecopy.reader.feature.detail.DetailScreen
import com.purecopy.reader.feature.download.DownloadScreen
import com.purecopy.reader.feature.home.HomeScreen
import com.purecopy.reader.feature.home.HomeSectionMoreScreen
import com.purecopy.reader.feature.profile.BackupWebDavScreen
import com.purecopy.reader.feature.profile.NetworkToolboxScreen
import com.purecopy.reader.feature.profile.ProfileScreen
import com.purecopy.reader.feature.rank.RankScreen
import com.purecopy.reader.feature.reader.manga.MangaReaderScreen
import com.purecopy.reader.feature.reader.novel.NovelReaderScreen
import com.purecopy.reader.feature.search.SearchScreen
import kotlinx.serialization.Serializable

// Type-safe routes
@Serializable data object HomeRoute
@Serializable data object CategoryRoute
@Serializable data object RankRoute
@Serializable data object BookshelfRoute
@Serializable data object ProfileRoute

@Serializable data class SearchRoute(val initialType: String)
@Serializable data class HomeSectionMoreRoute(val sectionKey: String, val sectionTitle: String)
@Serializable data class DetailRoute(val contentType: String, val pathWord: String)
@Serializable data class MangaReaderRoute(
    val pathWord: String,
    val chapterId: String,
    val workTitle: String,
    val workCover: String,
)
@Serializable data class NovelReaderRoute(
    val pathWord: String,
    val volumeId: String,
    val workTitle: String,
    val workCover: String,
)
@Serializable data object DownloadsRoute
@Serializable data object NetworkToolboxRoute
@Serializable data object BackupWebDavRoute

private data class BottomTab(
    val route: Any,
    val label: String,
    val icon: ImageVector,
)

private val TopLevelTabs = listOf(
    BottomTab(HomeRoute, "首頁", Icons.Rounded.Home),
    BottomTab(CategoryRoute, "分類", Icons.Rounded.Category),
    BottomTab(RankRoute, "排行", Icons.Rounded.Leaderboard),
    BottomTab(BookshelfRoute, "書架", Icons.Rounded.AutoStories),
    BottomTab(ProfileRoute, "我的", Icons.Rounded.Person),
)

@Composable
fun PureCopyRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = TopLevelTabs.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }

    fun openTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDetail(type: ContentType, pathWord: String) {
        navController.navigate(DetailRoute(type.name, pathWord))
    }

    fun openReader(type: ContentType, pathWord: String, chapterId: String, title: String, cover: String) {
        when (type) {
            ContentType.MANGA -> navController.navigate(MangaReaderRoute(pathWord, chapterId, title, cover))
            ContentType.NOVEL -> navController.navigate(NovelReaderRoute(pathWord, chapterId, title, cover))
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else androidx.compose.ui.unit.Dp(0f)),
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                // 預設的 0.7 秒淡入太拖，換頁改快
                enterTransition = { fadeIn(tween(160)) },
                exitTransition = { fadeOut(tween(120)) },
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        onOpenSearch = { type -> navController.navigate(SearchRoute(type.name)) },
                        onOpenDetail = ::openDetail,
                        onOpenSectionMore = { key, title -> navController.navigate(HomeSectionMoreRoute(key, title)) },
                    )
                }
                composable<HomeSectionMoreRoute> { entry ->
                    val args = entry.toRoute<HomeSectionMoreRoute>()
                    HomeSectionMoreScreen(
                        sectionKey = args.sectionKey,
                        sectionTitle = args.sectionTitle,
                        onBack = { navController.popBackStack() },
                        onOpenDetail = ::openDetail,
                    )
                }
                composable<CategoryRoute> {
                    CategoryScreen(onOpenDetail = ::openDetail)
                }
                composable<RankRoute> {
                    RankScreen(onOpenDetail = ::openDetail)
                }
                composable<BookshelfRoute> {
                    BookshelfScreen(
                        onOpenDetail = ::openDetail,
                        onOpenReader = ::openReader,
                        onFindBooks = { openTab(HomeRoute) },
                    )
                }
                composable<ProfileRoute> {
                    ProfileScreen(
                        onOpenDownloads = { navController.navigate(DownloadsRoute) },
                        onOpenNetworkToolbox = { navController.navigate(NetworkToolboxRoute) },
                        onOpenBackup = { navController.navigate(BackupWebDavRoute) },
                        onOpenDetail = ::openDetail,
                    )
                }
                composable<SearchRoute> { entry ->
                    val args = entry.toRoute<SearchRoute>()
                    val type = runCatching { ContentType.valueOf(args.initialType) }.getOrDefault(ContentType.MANGA)
                    SearchScreen(
                        initialType = type,
                        onBack = { navController.popBackStack() },
                        onOpenDetail = ::openDetail,
                    )
                }
                composable<DetailRoute> { entry ->
                    val args = entry.toRoute<DetailRoute>()
                    val type = runCatching { ContentType.valueOf(args.contentType) }.getOrDefault(ContentType.MANGA)
                    DetailScreen(
                        contentType = type,
                        pathWord = args.pathWord,
                        onBack = { navController.popBackStack() },
                        onOpenReader = ::openReader,
                    )
                }
                composable<MangaReaderRoute> { entry ->
                    val args = entry.toRoute<MangaReaderRoute>()
                    MangaReaderScreen(
                        pathWord = args.pathWord,
                        chapterId = args.chapterId,
                        workTitle = args.workTitle,
                        workCover = args.workCover,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<NovelReaderRoute> { entry ->
                    val args = entry.toRoute<NovelReaderRoute>()
                    NovelReaderScreen(
                        pathWord = args.pathWord,
                        volumeId = args.volumeId,
                        workTitle = args.workTitle,
                        workCover = args.workCover,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<DownloadsRoute> {
                    DownloadScreen(
                        onBack = { navController.popBackStack() },
                        onOpenReader = ::openReader,
                    )
                }
                composable<NetworkToolboxRoute> {
                    NetworkToolboxScreen(onBack = { navController.popBackStack() })
                }
                composable<BackupWebDavRoute> {
                    BackupWebDavScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
